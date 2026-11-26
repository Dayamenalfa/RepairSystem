# RF-005 — Dispositivos del Cliente

| Campo | Detalle |
|---|---|
| **ID** | RF-005 |
| **Módulo** | Dispositivos |
| **Prioridad** | Alta |
| **Fase** | 1 |
| **Estado** | Backend implementado y probado. El frontend usa datos de prueba (mocks) hasta la integración |
| **Depende de** | RF-001, RF-002 |
| **Relacionado con** | RF-006, RF-009 |
| **Pantallas del frontend** | `/cliente/dispositivos` |

---

## 1. Descripción

Cada cliente puede registrar **varios dispositivos** (celular, portátil, tablet, consola, televisor, control u otro) con su marca, modelo y serial. Esos dispositivos se usan para pedir cotizaciones y para que el técnico registre la recepción de una reparación. El técnico puede consultar los dispositivos de un cliente al registrar una recepción.

---

## 2. Actores

| Actor | Rol |
|---|---|
| Cliente | Crea, consulta, edita y elimina sus dispositivos |
| Técnico | Consulta los dispositivos de un cliente para registrar una recepción |
| Sistema (RepairSystem) | Valida datos y protege los dispositivos con reparaciones |

---

## 3. Criterios de Aceptación

### CA-005-1: Registro
1. El cliente debe poder registrar un dispositivo con tipo (obligatorio), marca, modelo, serial y descripción.
2. Límites: marca 50, modelo 80, serial 80 y descripción 300 caracteres.

### CA-005-2: Varios por cliente
3. Un cliente debe poder tener varios dispositivos; la lista devuelve un arreglo (sin paginar).

### CA-005-3: Serial único
4. Si el serial ya existe en otro dispositivo, el sistema debe responder `409`.

### CA-005-4: Privacidad
5. Un cliente solo debe ver y modificar sus propios dispositivos (`404` en los ajenos).
6. El técnico debe indicar `?clienteId=` para listar los dispositivos de un cliente (`400` si falta).

### CA-005-5: Edición
7. El cliente debe poder actualizar los datos de un dispositivo suyo.

### CA-005-6: Eliminación
8. El cliente debe poder eliminar un dispositivo; si tiene reparaciones el sistema debe responder `409` y conservarlo.

---

## 4. Flujo del proceso

```
[Cliente]  Abre "Mis dispositivos" → pulsa "Agregar"
           │
[Sistema]  Valida (tipo obligatorio, serial único) ── error → 400 / 409
           │ ok → 201 Dispositivo
           ▼
[Cliente]  Puede editar (PUT) o eliminar (DELETE)
           │
[Sistema]  DELETE con reparaciones → 409 "No se puede eliminar un dispositivo que tiene reparaciones"
[Técnico]  Al registrar una recepción, busca al cliente y lista sus dispositivos (GET ?clienteId=)
```

---

## 5. Reglas de negocio

- Tipos: `CELULAR`, `PORTATIL`, `TABLET`, `CONSOLA`, `TELEVISOR`, `CONTROL`, `OTRO`.
- El técnico busca clientes con `GET /api/clientes?q=` (nombre, documento o correo), paginado.
- Un dispositivo usado en una cotización aprobada queda ligado a su orden.

---

## 6. Modelo de datos

```
Dispositivo
├── id           Long         PK
├── cliente      FK Cliente   NOT NULL
├── tipo         ENUM         NOT NULL
├── marca        VARCHAR(50)  nullable
├── modelo       VARCHAR(80)  nullable
├── serial       VARCHAR(80)  nullable · único si existe
├── descripcion  VARCHAR(300) nullable
└── activo       BOOLEAN
```

---

## 7. Endpoints API REST

| Método | Ruta | Descripción | Código | Autenticación |
|---|---|---|---|---|
| `GET` | `/api/dispositivos` | Lista (cliente: los suyos; técnico: `?clienteId=`) | 200 | `CLIENTE`, `TECNICO` |
| `POST` | `/api/dispositivos` | Crea un dispositivo | 201 | `CLIENTE` |
| `GET` | `/api/dispositivos/{id}` | Detalle | 200 | `CLIENTE`, `TECNICO` |
| `PUT` | `/api/dispositivos/{id}` | Actualiza | 200 | `CLIENTE` |
| `DELETE` | `/api/dispositivos/{id}` | Elimina (`409` si tiene órdenes) | 204 | `CLIENTE` |
| `GET` | `/api/clientes` | Busca clientes (`q`) | 200 | `TECNICO` |

Cuerpos y respuestas detallados: [contrato de la API](../architecture/contrato-api.md).

---

## 8. Clases del backend

El backend usa capas simples (D-15), sin CQRS: el controlador recibe la petición, el servicio aplica las reglas y el repositorio guarda.

| Capa | Clases |
|---|---|
| Presentación | `DispositivoController`, `ClienteController`, `DispositivoDtos` |
| Servicio | `DispositivoService`, `ClienteService` |
| Repositorio | `DispositivoRepository`, `ClienteRepository` |
| Dominio | `Dispositivo`, `TipoDispositivo` |
