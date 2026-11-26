# RF-004 — Recuperación de Contraseña

| Campo | Detalle |
|---|---|
| **ID** | RF-004 |
| **Módulo** | Recuperación de contraseña |
| **Prioridad** | Media |
| **Fase** | 3 |
| **Estado** | Backend implementado y probado. El frontend usa datos de prueba (mocks) hasta la integración |
| **Depende de** | RF-001, RF-002 |
| **Relacionado con** | RF-020 |
| **Pantallas del frontend** | `/recuperar-password` |

---

## 1. Descripción

Cualquier usuario que olvidó su contraseña puede recuperarla en **tres pasos**: pide un código con su correo, lo verifica y fija una contraseña nueva. El código de 6 dígitos llega por correo, vence a los 15 minutos y sirve una sola vez. Ninguna respuesta revela si un correo tiene cuenta.

---

## 2. Actores

| Actor | Rol |
|---|---|
| Usuario registrado | Pide el código, lo ingresa y fija la contraseña nueva |
| Sistema (RepairSystem) | Genera y envía el código, lo valida y entrega un permiso temporal |

---

## 3. Criterios de Aceptación

### CA-004-1: Opción visible
1. La pantalla de inicio de sesión debe ofrecer «Olvidé mi contraseña».

### CA-004-2: Solicitud del código
2. `recuperar-password` debe responder siempre `200` con el mismo mensaje, exista o no el correo.
3. Si la cuenta existe y está activa, el sistema debe enviar un correo con un código de 6 dígitos.
4. No debe salir más de un código por minuto para el mismo correo.

### CA-004-3: Vigencia y un solo uso
5. El código debe vencer a los 15 minutos y guardarse cifrado.
6. Pedir un código nuevo debe anular el anterior.

### CA-004-4: Verificación
7. `verificar-codigo` debe aceptar el código solo si coincide, está vigente y no se usó; entonces devuelve un `tokenTemporal`.
8. Tras 5 códigos incorrectos seguidos, el código debe dejar de servir.
9. Todos los errores de código deben decir lo mismo (`400`).

### CA-004-5: Contraseña nueva
10. `restablecer-password` debe exigir el `tokenTemporal` y una contraseña con las reglas del registro (8 a 64 caracteres, mayúscula y número); responde `204`.
11. El permiso temporal debe durar 10 minutos, servir una sola vez y no poder usarse como sesión.
12. Al cambiar la contraseña, el sistema debe desbloquear la cuenta si estaba bloqueada y avisar por correo del cambio.

### CA-004-6: Cuentas no activas
13. Las cuentas pendientes, rechazadas o bloqueadas no deben recibir código.

---

## 4. Flujo del proceso

```
[Usuario]  Pulsa "Olvidé mi contraseña" y escribe su correo
           │
[Sistema]  200 siempre. Si existe y está activa: código de 6 dígitos (15 min), correo
           │
[Usuario]  Escribe el código recibido
           │
[Sistema]  ¿Coincide + vigente + sin usar?  ── no → 400 (a los 5 fallos el código muere)
           │ sí → tokenTemporal (10 min, un solo uso)
           ▼
[Usuario]  Escribe la contraseña nueva
           │
[Sistema]  Valida reglas · guarda hash BCrypt · marca el código USADO · desbloquea · correo de aviso
           │  204
           ▼
[Frontend] Lleva a /login con aviso de éxito
```

---

## 5. Reglas de negocio

- Código de 6 dígitos generado con `SecureRandom`; solo se guarda su hash BCrypt (D-38).
- No se envía más de un código por minuto: si se pide antes, la respuesta es igual pero no sale otro correo (D-39).
- Correos por la API HTTP de Brevo; sin llave, el correo solo se escribe en la consola (D-40).
- Limitación aceptada (D-46): los tokens de sesión ya emitidos siguen valiendo hasta 8 horas tras el cambio.
- El límite de peticiones por IP (30 por minuto en `/api/auth/**`) también aplica aquí.

---

## 6. Modelo de datos

```
CodigoRecuperacion
├── id             Long        PK
├── usuario        FK Usuario  NOT NULL
├── codigoHash     VARCHAR     NOT NULL  (BCrypt del código)
├── estado         ENUM        PENDIENTE, USADO, EXPIRADO
├── intentos       INT         default 0  (máx. 5)
├── fechaExpiracion TIMESTAMPTZ NOT NULL
├── fechaUso       TIMESTAMPTZ nullable
└── fechaCreacion  TIMESTAMPTZ NOT NULL
```

---

## 7. Endpoints API REST

| Método | Ruta | Descripción | Código | Autenticación |
|---|---|---|---|---|
| `POST` | `/api/auth/recuperar-password` | `{ email }` → `{ mensaje }` | 200 | No requerida |
| `POST` | `/api/auth/verificar-codigo` | `{ email, codigo }` → `{ tokenTemporal }` | 200 | No requerida |
| `POST` | `/api/auth/restablecer-password` | `{ tokenTemporal, nuevaPassword }` | 204 | No requerida (token temporal) |

Cuerpos y respuestas detallados: [contrato de la API](../architecture/contrato-api.md).

---

## 8. Clases del backend

El backend usa capas simples (D-15), sin CQRS: el controlador recibe la petición, el servicio aplica las reglas y el repositorio guarda.

| Capa | Clases |
|---|---|
| Presentación | `AuthController`, `AuthDtos` |
| Servicio | `RecuperacionService` |
| Correo | `CorreoSender` (`ConsolaCorreoSender`, `BrevoCorreoSender`), `CorreoConfig` |
| Seguridad | `TokenRestablecimiento` (implementado por `JwtService`) |
| Repositorio | `CodigoRecuperacionRepository`, `UsuarioRepository` |
| Dominio | `CodigoRecuperacion`, `EstadoCodigo` |

---

## 9. Notas

- A diferencia del documento de ejemplo de iQFleet, aquí solo se usa correo (no SMS, por costo; D-08).
