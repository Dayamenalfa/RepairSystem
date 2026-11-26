# RF-010 — Servicio a Domicilio (Recogida y Entrega)

| Campo | Detalle |
|---|---|
| **ID** | RF-010 |
| **Módulo** | Domicilios |
| **Prioridad** | Media |
| **Fase** | 2 |
| **Estado** | Backend implementado y probado. El frontend usa datos de prueba (mocks) hasta la integración |
| **Depende de** | RF-006, RF-008 |
| **Relacionado con** | RF-019 |
| **Pantallas del frontend** | `/cliente/domicilio`, `/taller/domicilios` |

---

## 1. Descripción

El cliente puede solicitar que su equipo sea **recogido** en su casa o **entregado** en ella. El sistema guarda la solicitud con su estado y genera un enlace `wa.me` con todos los datos ya escritos, para enviarlos por WhatsApp a la mensajería local configurada. El cliente puede cancelar mientras la solicitud no se haya completado; el técnico la hace avanzar.

---

## 2. Actores

| Actor | Rol |
|---|---|
| Cliente | Solicita y cancela domicilios |
| Técnico | Confirma y marca recogida o entrega |
| Mensajería local | Recibe el mensaje por WhatsApp (fuera del sistema) |
| Sistema (RepairSystem) | Valida, guarda y genera el enlace de WhatsApp |

---

## 3. Criterios de Aceptación

### CA-010-1: Solicitud
1. El cliente debe indicar tipo (`RECOGIDA` o `ENTREGA`), dirección, y opcionalmente barrio, referencias, ventana horaria, fecha preferida y orden.
2. La fecha preferida no puede ser anterior a hoy (`400`).
3. La solicitud debe nacer `PENDIENTE` y devolver `201`.

### CA-010-2: Reglas por tipo
4. Una **entrega** debe exigir una orden (`400`) que esté `REPARADO` (`409`).
5. Una **recogida** con orden solo debe permitirse si la orden está `RECIBIDO`; sin orden también se permite.
6. La orden debe ser del cliente (`404` si no).
7. No puede haber dos solicitudes activas (`PENDIENTE` o `CONFIRMADA`) del mismo tipo para la misma orden (`409`).

### CA-010-3: Enlace de WhatsApp
8. La respuesta debe incluir `whatsappUrl` (`https://wa.me/<número>?text=<mensaje>`) con cliente, teléfono, tipo, equipo, código de la orden, dirección, referencias, fecha, horario y número de solicitud.
9. El número debe ser el de la mensajería configurada y, si no hay, el WhatsApp del taller; sin ninguno, `409`.

### CA-010-4: Cancelación del cliente
10. El cliente solo debe poder pasar su solicitud a `CANCELADA`, con motivo obligatorio (`400`), mientras esté `PENDIENTE` o `CONFIRMADA` (`409`).
11. Cualquier otro cambio de estado del cliente debe responder `403`.

### CA-010-5: Avance del técnico
12. El técnico debe poder pasar `PENDIENTE → CONFIRMADA` y luego `CONFIRMADA → RECOGIDA` (recogidas) o `CONFIRMADA → ENTREGADA` (entregas).
13. Cualquier otro cambio del técnico, incluido cancelar, debe responder `409`.

### CA-010-6: Consulta y avisos
14. El cliente debe ver solo sus solicitudes y el técnico todas, filtrables por estado y paginadas.
15. El técnico debe recibir aviso de cada solicitud nueva o cancelada, y el cliente de cada avance.

---

## 4. Flujo del proceso

```
[Cliente]  Pide RECOGIDA o ENTREGA (dirección, horario, orden)
           │
[Sistema]  Valida reglas por tipo y estado de la orden ── error → 400/404/409
           │ ok → solicitud PENDIENTE + whatsappUrl · avisa al técnico
           ▼
[Cliente]  Abre el enlace wa.me y envía el mensaje a la mensajería
           │
[Técnico]  PENDIENTE → CONFIRMADA → RECOGIDA / ENTREGADA        (cada paso avisa al cliente)
[Cliente]  Puede CANCELAR (con motivo) mientras esté PENDIENTE o CONFIRMADA
```

---

## 5. Reglas de negocio

- Se usa `wa.me` y no la API oficial de WhatsApp por costo (D-07).
- Marcar un domicilio `ENTREGADA` no cambia la orden: el técnico la pasa a `ENTREGADO` por su cuenta (D-26).
- Los números de la mensajería se configuran en RF-008.

---

## 6. Modelo de datos

```
SolicitudDomicilio
├── id, orden (FK nullable), cliente (FK)
├── tipo         ENUM  RECOGIDA, ENTREGA
├── direccion, barrio, referencias, ventanaHoraria, fechaPreferida
├── estado       ENUM  PENDIENTE, CONFIRMADA, RECOGIDA, ENTREGADA, CANCELADA
├── whatsappUrl, motivoCancelacion
└── fechaCreacion
```

---

## 7. Endpoints API REST

| Método | Ruta | Descripción | Código | Autenticación |
|---|---|---|---|---|
| `POST` | `/api/domicilios` | Crea la solicitud | 201 | `CLIENTE` |
| `GET` | `/api/domicilios` | Lista (filtro `estado`, paginada) | 200 | `CLIENTE`, `TECNICO` |
| `PATCH` | `/api/domicilios/{id}/estado` | Cambia el estado `{ estado, motivo? }` | 200 | `CLIENTE`, `TECNICO` |

Cuerpos y respuestas detallados: [contrato de la API](../architecture/contrato-api.md).

---

## 8. Clases del backend

El backend usa capas simples (D-15), sin CQRS: el controlador recibe la petición, el servicio aplica las reglas y el repositorio guarda.

| Capa | Clases |
|---|---|
| Presentación | `DomicilioController`, `DomicilioDtos` |
| Servicio | `DomicilioService`, `WhatsAppEnlace`, `NotificacionService` |
| Repositorio | `SolicitudDomicilioRepository` |
| Dominio | `SolicitudDomicilio`, `TipoDomicilio`, `EstadoDomicilio` |
