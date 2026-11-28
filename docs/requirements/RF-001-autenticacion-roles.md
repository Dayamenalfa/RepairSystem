# RF-001 — Autenticación y Roles

| Campo | Detalle |
|---|---|
| **ID** | RF-001 |
| **Módulo** | Autenticación |
| **Prioridad** | Alta |
| **Fase** | 1 |
| **Estado** | Backend implementado y probado. El frontend usa datos de prueba (mocks) hasta la integración |
| **Depende de** | RF-002 (registro de clientes), RF-003 (registro de técnicos) |
| **Relacionado con** | RF-004, RF-020 |
| **Pantallas del frontend** | `/login` |

---

## 1. Descripción

El sistema ofrece **un solo formulario de inicio de sesión** (correo y contraseña) para los tres roles: cliente, técnico y administrador. Al entrar, devuelve un token JWT con el rol y los datos del usuario, y el frontend redirige a la pantalla que corresponde. Las cuentas que aún no están activas (técnico pendiente de verificación, rechazado, bloqueado) no pueden entrar.

---

## 2. Actores

| Actor | Rol |
|---|---|
| Usuario (cliente, técnico o administrador) | Inicia y cierra sesión |
| Sistema (RepairSystem) | Valida credenciales, controla intentos fallidos y emite el token |

---

## 3. Criterios de Aceptación

### CA-001-1: Formulario único
1. El sistema debe tener un único formulario de inicio de sesión con correo y contraseña para todos los roles.

### CA-001-2: Credenciales válidas
2. Con credenciales correctas y cuenta activa, el sistema debe responder con un token, su duración en segundos y los datos del usuario (`id`, nombres, apellidos, correo, rol, estado).
3. El token debe incluir el rol y vencer a las 8 horas (configurable con `JWT_EXPIRATION_MINUTES`).

### CA-001-3: Redirección por rol
4. El frontend debe llevar a `CLIENTE` a `/cliente/inicio`, a `TECNICO` a `/taller/inicio` y a `ADMIN` a `/admin/tecnicos`.

### CA-001-4: Credenciales inválidas
5. Si el correo no existe o la contraseña es incorrecta, el sistema debe responder `401` con el mismo mensaje en ambos casos («Correo o contraseña incorrectos»).
6. El inicio de sesión debe tardar lo mismo exista o no el correo.

### CA-001-5: Bloqueo por intentos
7. Tras 5 contraseñas incorrectas seguidas, el sistema debe bloquear la cuenta durante 30 minutos y responder `403` mientras dure el bloqueo.
8. Un inicio de sesión correcto debe reiniciar el contador de intentos.

### CA-001-6: Cuentas no activas
9. Un técnico `PENDIENTE` debe recibir `403` con el mensaje de que su cuenta está pendiente de verificación.
10. Un usuario `RECHAZADO`, `INACTIVO` o `BLOQUEADO` debe recibir `403` con el mensaje correspondiente.

### CA-001-7: Protección de rutas
11. Toda ruta, salvo las públicas, debe exigir `Authorization: Bearer <token>` (`401` sin él) y comprobar el rol (`403` si no corresponde).
12. En cada petición el sistema debe comprobar que la cuenta sigue activa: desactivar a un usuario tiene efecto inmediato.

### CA-001-8: Perfil y cierre de sesión
13. `GET /api/auth/me` debe devolver el perfil del usuario autenticado.
14. `POST /api/auth/logout` debe responder `204`; el frontend descarta el token (la sesión no tiene estado en el servidor).

---

## 4. Flujo del proceso

```
[Usuario]  Escribe correo y contraseña
           │
           ▼
[Sistema]  ¿Existe el correo?  ── no → compara con un hash de relleno → 401 genérico
           │ sí
           ▼
[Sistema]  ¿Cuenta bloqueada temporalmente?  ── sí → 403 "Cuenta bloqueada…"
           │ no
           ▼
[Sistema]  ¿Contraseña correcta?  ── no → suma intento (5 → bloquea 30 min) → 401 genérico
           │ sí
           ▼
[Sistema]  ¿Estado ACTIVO?  ── PENDIENTE/RECHAZADO/INACTIVO/BLOQUEADO → 403 con motivo
           │ sí
           ▼
[Sistema]  Reinicia intentos, guarda último acceso, genera JWT (8 h)
           │
           ▼
[Frontend] Guarda el token y redirige según el rol
```

---

## 5. Reglas de negocio

- Los correos se guardan en minúsculas y sin espacios; el inicio de sesión no distingue mayúsculas.
- La contraseña se guarda con BCrypt; nunca se devuelve en ninguna respuesta.
- El token es JWT firmado con HS256 (`JWT_SECRET`, mínimo 32 caracteres). No lleva datos sensibles.
- `POST /api/auth/**` admite 30 peticiones por minuto por IP (D-42); al pasarse responde `429`.
- Sesión sin estado (D-16): no se puede anular un token ya emitido, solo desactivar la cuenta (D-46).

---

## 6. Modelo de datos

```
Usuario
├── id                  Long           PK
├── nombres, apellidos  VARCHAR(100)   NOT NULL
├── email               VARCHAR(150)   NOT NULL · único
├── passwordHash        VARCHAR(255)   NOT NULL  (BCrypt)
├── rol                 ENUM           CLIENTE, TECNICO, ADMIN
├── estado              ENUM           ACTIVO, PENDIENTE, RECHAZADO, INACTIVO, BLOQUEADO
├── intentosFallidos    INT            default 0
├── bloqueadoHasta      TIMESTAMPTZ    nullable
├── ultimoAcceso        TIMESTAMPTZ    nullable
└── fechaCreacion       TIMESTAMPTZ
```

---

## 7. Endpoints API REST

| Método | Ruta | Descripción | Código | Autenticación |
|---|---|---|---|---|
| `POST` | `/api/auth/login` | Inicia sesión: `{ email, password }` → `{ token, expiresIn, usuario }` | 200 | No requerida |
| `GET` | `/api/auth/me` | Perfil del usuario autenticado | 200 | Todos los roles |
| `POST` | `/api/auth/logout` | Cierra la sesión (el frontend borra el token) | 204 | Todos los roles |

Cuerpos y respuestas detallados: [contrato de la API](../architecture/contrato-api.md).

---

## 8. Clases del backend

El backend usa capas simples (D-15), sin CQRS: el controlador recibe la petición, el servicio aplica las reglas y el repositorio guarda.

| Capa | Clases |
|---|---|
| Presentación | `AuthController`, `AuthDtos` |
| Servicio | `AuthService` |
| Seguridad | `JwtService`, `JwtAuthenticationFilter`, `SecurityConfig`, `LimitePeticionesFilter` |
| Repositorio | `UsuarioRepository` |
| Dominio | `Usuario`, `Rol`, `EstadoUsuario` |
