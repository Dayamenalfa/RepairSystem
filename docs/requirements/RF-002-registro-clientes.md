# RF-002 — Registro de Clientes

| Campo | Detalle |
|---|---|
| **ID** | RF-002 |
| **Módulo** | Registro de usuarios |
| **Prioridad** | Alta |
| **Fase** | 1 |
| **Estado** | Backend implementado y probado. El frontend usa datos de prueba (mocks) hasta la integración |
| **Depende de** | RF-020 (consentimiento de datos) |
| **Relacionado con** | RF-001, RF-005 |
| **Pantallas del frontend** | `/registro` |

---

## 1. Descripción

Una persona puede crear su propia cuenta de **cliente** con sus datos personales. La cuenta queda activa de inmediato (no necesita verificación), de modo que el cliente puede iniciar sesión y registrar sus dispositivos. El registro exige aceptar el tratamiento de datos personales.

---

## 2. Actores

| Actor | Rol |
|---|---|
| Persona sin cuenta | Se registra como cliente |
| Sistema (RepairSystem) | Valida los datos, evita duplicados y crea la cuenta |

---

## 3. Criterios de Aceptación

### CA-002-1: Datos obligatorios
1. El formulario debe pedir nombres, apellidos, documento, correo, teléfono y contraseña; dirección y ciudad son opcionales.

### CA-002-2: Validación de formato
2. Nombres y apellidos: de 2 a 100 caracteres.
3. Documento: de 6 a 12 dígitos. Teléfono: de 7 a 15 dígitos. Correo con formato válido (máx. 150).
4. Contraseña: de 8 a 64 caracteres, con al menos una mayúscula y un número.

### CA-002-3: Duplicados
5. Si el correo ya tiene cuenta, el sistema debe responder `409` («Ya existe una cuenta con ese correo»).
6. Si el documento ya está registrado como cliente, el sistema debe responder `409`.

### CA-002-4: Consentimiento
7. Si `aceptaTratamientoDatos` no es `true`, el sistema debe responder `400` y no crear la cuenta.

### CA-002-5: Cuenta creada
8. El sistema debe crear el usuario con rol `CLIENTE` y estado `ACTIVO`, y guardar la contraseña cifrada.
9. La respuesta debe ser `201` con los datos del usuario, sin la contraseña.

---

## 4. Flujo del proceso

```
[Persona]  Llena el formulario y acepta el tratamiento de datos
           │
           ▼
[Sistema]  Valida formato de cada campo ── error → 400 con la lista de problemas
           │
           ▼
[Sistema]  ¿Correo o documento ya existen? ── sí → 409
           │ no
           ▼
[Sistema]  Crea Usuario (CLIENTE, ACTIVO) + Cliente en una sola transacción
           │
           ▼
[Frontend] Muestra éxito y lleva a /login
```

---

## 5. Reglas de negocio

- El correo se normaliza (minúsculas, sin espacios) antes de comprobar duplicados.
- La contraseña se cifra con BCrypt.
- Se guarda la fecha en que se aceptó el tratamiento de datos (RF-020).
- `POST /api/auth/**` admite 30 peticiones por minuto por IP (D-42).

---

## 6. Modelo de datos

```
Usuario  (ver RF-001)
Cliente
├── id           Long          PK
├── usuario      FK Usuario    NOT NULL · único
├── documento    VARCHAR       NOT NULL · único
├── telefono     VARCHAR       NOT NULL
├── direccion    VARCHAR(200)  nullable
└── ciudad       VARCHAR(80)   nullable
```

---

## 7. Endpoints API REST

| Método | Ruta | Descripción | Código | Autenticación |
|---|---|---|---|---|
| `POST` | `/api/auth/registro-cliente` | Registra un cliente | 201 | No requerida |

Cuerpos y respuestas detallados: [contrato de la API](../architecture/contrato-api.md).

---

## 8. Clases del backend

El backend usa capas simples (D-15), sin CQRS: el controlador recibe la petición, el servicio aplica las reglas y el repositorio guarda.

| Capa | Clases |
|---|---|
| Presentación | `AuthController`, `AuthDtos.RegistroClienteRequest` |
| Servicio | `AuthService.registrarCliente` |
| Repositorio | `UsuarioRepository`, `ClienteRepository` |
| Dominio | `Usuario`, `Cliente` |
