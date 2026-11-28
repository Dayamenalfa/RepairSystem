# RF-006 — Órdenes de Reparación, Fotos y Garantía

| Campo | Detalle |
|---|---|
| **ID** | RF-006 |
| **Módulo** | Órdenes de reparación |
| **Prioridad** | Alta |
| **Fase** | 1 |
| **Estado** | Backend implementado y probado. El frontend usa datos de prueba (mocks) hasta la integración |
| **Depende de** | RF-001, RF-005 |
| **Relacionado con** | RF-007, RF-009, RF-011, RF-016, RF-018, RF-019 |
| **Pantallas del frontend** | `/taller/reparaciones` |

---

## 1. Descripción

El técnico registra la **recepción** de un dispositivo, lo que crea una orden de reparación con su código de seguimiento, la falla reportada, la prioridad, las horas estimadas, la garantía y las fotos del estado inicial. Después hace avanzar la orden por un flujo de estados fijo, registra el diagnóstico, ajusta costos y prioridad, y sube fotos del proceso y de la entrega. Cada cambio queda en una línea de tiempo.

---

## 2. Actores

| Actor | Rol |
|---|---|
| Técnico | Registra recepciones, cambia estados, diagnostica, sube fotos y ajusta costos |
| Cliente | Consulta sus órdenes; aprueba o rechaza un costo extra cuando la orden está `ESPERANDO_APROBACION` |
| Sistema (RepairSystem) | Genera el código, valida las transiciones, guarda el historial y recalcula la agenda |

---

## 3. Criterios de Aceptación

### CA-006-1: Registrar la recepción
1. El técnico debe indicar cliente, dispositivo y falla reportada (máx. 500 caracteres); prioridad, horas estimadas y días de garantía son opcionales.
2. El dispositivo debe pertenecer al cliente indicado (`400` si no).
3. La orden debe nacer en `RECIBIDO`, con prioridad `NORMAL` y 30 días de garantía si no se indican, y devolver `201` con el detalle.

### CA-006-2: Código de seguimiento
4. El sistema debe generar un código aleatorio de 10 caracteres, único y sin letras ni números que se confunden (0/O, 1/I/L).

### CA-006-3: Flujo de estados
5. Los estados deben ser `RECIBIDO → EN_DIAGNOSTICO → ESPERANDO_APROBACION → EN_REPARACION → REPARADO → ENTREGADO`; desde `EN_DIAGNOSTICO` también se puede ir directo a `EN_REPARACION`.
6. Desde cualquier estado anterior a `ENTREGADO` se debe poder pasar a `CANCELADO`; `ENTREGADO` y `CANCELADO` son finales.
7. Una transición no permitida debe responder `409`.

### CA-006-4: Diagnóstico y notas
8. Al cambiar de estado el técnico debe poder registrar el diagnóstico (máx. 500 caracteres) y una nota.
9. Cada cambio de estado debe agregar una fila a la línea de tiempo con fecha, nota y quién lo hizo.
10. Al pasar a `ENTREGADO` el sistema debe guardar la fecha de entrega.

### CA-006-5: Prioridad y costos
11. El técnico debe poder cambiar la prioridad (`BAJA`, `NORMAL`, `ALTA`, `URGENTE`).
12. El técnico debe poder fijar horas estimadas y mano de obra (no negativas) mientras la orden no esté `ENTREGADO` ni `CANCELADO` (`409`).

### CA-006-6: Fotos
13. El técnico debe poder subir fotos con momento (`RECEPCION`, `PROCESO`, `ENTREGA`) y descripción opcional (máx. 200).
14. Solo JPG y PNG de hasta 8 MB, comprobando el contenido real; máximo 12 fotos por orden (`409`).

### CA-006-7: Consulta
15. El técnico debe ver todas las órdenes y el cliente solo las suyas (`404` en las ajenas).
16. El listado debe permitir filtrar por estado, grupo, prioridad, dispositivo, cliente y rango de fechas de ingreso, con paginación.
17. El detalle debe incluir línea de tiempo, materiales, pagos, fotos y reseña.

### CA-006-8: Avisos
18. Al registrar la recepción y en cada cambio de estado el cliente debe recibir una notificación (RF-019).

---

## 4. Flujo del proceso

```
[Técnico]  Busca al cliente → elige su dispositivo → escribe falla, prioridad, horas, garantía
           │
[Sistema]  Valida · genera código · crea orden RECIBIDO · primera fila de la línea de tiempo
           │  recalcula la agenda (RF-011) · avisa al cliente
           ▼
[Técnico]  Sube fotos de recepción
           │
[Técnico]  Cambia el estado paso a paso (con diagnóstico/nota)
           │   RECIBIDO → EN_DIAGNOSTICO → [ESPERANDO_APROBACION] → EN_REPARACION → REPARADO → ENTREGADO
           │   (transición inválida → 409 · desde cualquier estado previo a ENTREGADO → CANCELADO)
           ▼
[Sistema]  Guarda historial · recalcula agenda · avisa al cliente
           │  ENTREGADO guarda fechaEntrega y habilita la reseña (RF-015)
```

---

## 5. Reglas de negocio

- Progreso mostrado al cliente: `RECIBIDO` 10, `EN_DIAGNOSTICO` 25, `ESPERANDO_APROBACION` 40, `EN_REPARACION` 65, `REPARADO` 90, `ENTREGADO` 100, `CANCELADO` 0.
- Grupos de estado: `NO_INICIADA` (`RECIBIDO`), `EN_PROCESO` (diagnóstico, espera de aprobación y reparación), `TERMINADA` (`REPARADO`, `ENTREGADO`) y `CANCELADA`.
- Las fotos son públicas por URL con nombre aleatorio (D-41) y se guardan según el almacenamiento configurado (D-43).
- Total de la orden = mano de obra + materiales; saldo pendiente = total − abonos (RF-018).
- El aviso de costo extra se hace pasando la orden a `ESPERANDO_APROBACION` (D-27).

---

## 6. Modelo de datos

```
OrdenReparacion
├── id, codigoSeguimiento (único), dispositivo (FK), tecnico (FK), cotizacion (FK nullable)
├── fallaReportada VARCHAR(500) · diagnostico VARCHAR(500)
├── estado, prioridad, horasEstimadas
├── fechaIngreso, fechaInicioProgramada, fechaEntregaEstimada, fechaEntrega
├── costoManoObra, garantiaDias
OrdenEstadoHistorial
├── id, orden (FK), estado, fecha, nota, usuario (FK nullable)
FotoOrden
├── id, orden (FK), url/ruta, descripcion, momento (RECEPCION/PROCESO/ENTREGA), fechaCarga
```

---

## 7. Endpoints API REST

| Método | Ruta | Descripción | Código | Autenticación |
|---|---|---|---|---|
| `GET` | `/api/ordenes` | Lista con filtros y paginación | 200 | `CLIENTE`, `TECNICO` |
| `GET` | `/api/ordenes/{id}` | Detalle completo | 200 | `CLIENTE`, `TECNICO` |
| `POST` | `/api/ordenes` | Registra la recepción | 201 | `TECNICO` |
| `PATCH` | `/api/ordenes/{id}/estado` | Cambia el estado `{ estado, diagnostico?, nota? }` | 200 | `TECNICO` |
| `PATCH` | `/api/ordenes/{id}/prioridad` | Cambia la prioridad | 200 | `TECNICO` |
| `PATCH` | `/api/ordenes/{id}/costos` | Fija horas y mano de obra | 200 | `TECNICO` |
| `PATCH` | `/api/ordenes/{id}/respuesta` | El cliente aprueba o rechaza un costo extra | 200 | `CLIENTE` |
| `POST` | `/api/ordenes/{id}/fotos` | Sube una foto (`multipart`) | 201 | `TECNICO` |
| `GET` | `/api/archivos/fotos/{nombre}` | Descarga la foto (URL con nombre aleatorio) | 200 | Pública |

Cuerpos y respuestas detallados: [contrato de la API](../architecture/contrato-api.md).

---

## 8. Clases del backend

El backend usa capas simples (D-15), sin CQRS: el controlador recibe la petición, el servicio aplica las reglas y el repositorio guarda.

| Capa | Clases |
|---|---|
| Presentación | `OrdenController`, `FotoOrdenController`, `OrdenDtos` |
| Servicio | `OrdenService`, `FotoOrdenService`, `FileStorageService`, `AgendaService`, `CodigoSeguimientoGenerator` |
| Repositorio | `OrdenReparacionRepository`, `OrdenEstadoHistorialRepository`, `FotoOrdenRepository` |
| Dominio | `OrdenReparacion`, `EstadoOrden`, `GrupoEstado`, `Prioridad`, `FotoOrden`, `MomentoFoto` |
