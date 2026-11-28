# RF-003 — Registro de Técnicos y Verificación de Certificado

| Campo | Detalle |
|---|---|
| **ID** | RF-003 |
| **Módulo** | Registro de usuarios |
| **Prioridad** | Alta |
| **Fase** | 1 |
| **Estado** | Backend implementado y probado. El frontend usa datos de prueba (mocks) hasta la integración |
| **Depende de** | RF-001, RF-020 |
| **Relacionado con** | RF-002, RF-008 |
| **Pantallas del frontend** | `/registro-tecnico`, `/admin/tecnicos` |

---

## 1. Descripción

Un técnico se registra con sus datos, los de su taller y un **certificado** (PDF, JPG o PNG). Su cuenta queda `PENDIENTE`: no puede entrar al panel hasta que un administrador revise el certificado y lo **apruebe** o **rechace** (con motivo). Solo los técnicos aprobados operan el taller.

---

## 2. Actores

| Actor | Rol |
|---|---|
| Técnico | Se registra y adjunta su certificado |
| Administrador | Revisa el certificado y aprueba o rechaza |
| Sistema (RepairSystem) | Valida el archivo, guarda la solicitud y cambia el estado de la cuenta |

---

## 3. Criterios de Aceptación

### CA-003-1: Datos del técnico
1. El formulario debe pedir nombres, apellidos, documento, correo, teléfono, nombre del taller y contraseña; dirección del taller y especialidad son opcionales.
2. Las validaciones de formato son las del registro de clientes (RF-002).

### CA-003-2: Certificado
3. El sistema debe exigir un archivo `certificado` en formato PDF, JPG o PNG de máximo 5 MB.
4. El sistema debe comprobar el contenido real del archivo (no solo la extensión) y responder `400` si no coincide o supera el tamaño.

### CA-003-3: Estado inicial
5. El registro debe crear la cuenta en estado `PENDIENTE` y la verificación en `PENDIENTE`; la respuesta es `201`.
6. Mientras esté pendiente, el inicio de sesión debe responder `403`.

### CA-003-4: Listado para el administrador
7. El administrador debe poder listar técnicos, filtrando por `verificacion` (`PENDIENTE`, `APROBADO`, `RECHAZADO`), con paginación.
8. El administrador debe poder descargar el certificado de cada técnico.

### CA-003-5: Decisión
9. El administrador debe poder aprobar (la cuenta pasa a `ACTIVO`) o rechazar (la cuenta pasa a `RECHAZADO`).
10. Para rechazar el sistema debe exigir un motivo (`400` si falta).
11. La decisión debe registrar quién la tomó y cuándo.

### CA-003-6: Duplicados
12. Un correo o documento ya registrado debe responder `409`.

---

## 4. Flujo del proceso

```
[Técnico]  Llena el formulario y adjunta el certificado
           │
           ▼
[Sistema]  Valida datos y archivo (tipo real, ≤ 5 MB) ── error → 400
           │
           ▼
[Sistema]  Guarda el certificado; crea Usuario(PENDIENTE) + Tecnico(PENDIENTE)
           │
           ▼
[Admin]    Abre /admin/tecnicos, filtra PENDIENTE, descarga el certificado
           │
           ├── Aprueba  → Tecnico APROBADO · Usuario ACTIVO
           └── Rechaza  → exige motivo · Tecnico RECHAZADO · Usuario RECHAZADO
           │
           ▼
[Técnico]  Si fue aprobado, ya puede iniciar sesión
```

---

## 5. Reglas de negocio

- Certificados: PDF, JPG o PNG, máx. 5 MB. En desarrollo se guardan en disco y en producción en la base de datos (D-43).
- Un solo taller (D-02): el "taller" del sistema es el técnico aprobado más antiguo (D-23).
- El administrador de producción se crea con `ADMIN_EMAIL` y `ADMIN_PASSWORD` (D-47).

---

## 6. Modelo de datos

```
Tecnico
├── id, usuario (FK único), documento (único), telefono
├── especialidad, nombreTaller, direccionTaller
├── verificacion       ENUM  PENDIENTE, APROBADO, RECHAZADO
├── motivoRechazo, verificadoPor (FK Usuario), fechaVerificacion
CertificadoTecnico
├── id, tecnico (FK)
├── nombreArchivo, tipoArchivo (PDF/JPG/PNG), ruta
└── fechaCarga
```

---

## 7. Endpoints API REST

| Método | Ruta | Descripción | Código | Autenticación |
|---|---|---|---|---|
| `POST` | `/api/auth/registro-tecnico` | Registra al técnico (`multipart`: datos + `certificado`) | 201 | No requerida |
| `GET` | `/api/admin/tecnicos` | Lista técnicos (filtro `verificacion`) | 200 | `ADMIN` |
| `PATCH` | `/api/admin/tecnicos/{id}/verificacion` | `{ decision, motivo? }` | 200 | `ADMIN` |
| `GET` | `/api/admin/tecnicos/{id}/certificado` | Descarga el certificado | 200 | `ADMIN` |

Cuerpos y respuestas detallados: [contrato de la API](../architecture/contrato-api.md).

---

## 8. Clases del backend

El backend usa capas simples (D-15), sin CQRS: el controlador recibe la petición, el servicio aplica las reglas y el repositorio guarda.

| Capa | Clases |
|---|---|
| Presentación | `AuthController`, `AdminTecnicoController`, `AdminDtos` |
| Servicio | `AuthService.registrarTecnico`, `TecnicoAdminService`, `FileStorageService` |
| Almacenamiento | `AlmacenArchivos` (`AlmacenDisco`, `AlmacenBaseDeDatos`) |
| Repositorio | `TecnicoRepository`, `CertificadoTecnicoRepository` |
| Dominio | `Tecnico`, `CertificadoTecnico`, `Verificacion` |
