# RF-009 — Cotización y Aprobación por el Cliente

| Campo | Detalle |
|---|---|
| **ID** | RF-009 |
| **Módulo** | Cotizaciones |
| **Prioridad** | Alta |
| **Fase** | 2 |
| **Estado** | Backend implementado y probado. El frontend usa datos de prueba (mocks) hasta la integración |
| **Depende de** | RF-005, RF-008, RF-011 |
| **Relacionado con** | RF-006, RF-016, RF-019 |
| **Pantallas del frontend** | `/cliente/cotizar` |

---

## 1. Descripción

El cliente pide una **cotización** eligiendo uno de sus dispositivos (o escribiendo tipo, marca y modelo) y el problema. Si el catálogo tiene un servicio que coincide, el sistema calcula el precio y la fecha de entrega al instante; si no, la cotización queda `PENDIENTE_REVISION` para que el técnico la complete. El cliente la **aprueba o rechaza**; solo una cotización aprobada genera la orden de reparación.

---

## 2. Actores

| Actor | Rol |
|---|---|
| Cliente | Pide, consulta, aprueba o rechaza cotizaciones |
| Técnico | Revisa y ajusta cotizaciones que no se calcularon solas |
| Sistema (RepairSystem) | Calcula precio y fecha, controla la vigencia y crea la orden al aprobar |

---

## 3. Criterios de Aceptación

### CA-009-1: Solicitud
1. El cliente debe indicar el problema y, o un `dispositivoId` suyo, o tipo, marca y modelo (`400` si faltan).
2. Con `dispositivoId` el sistema debe tomar tipo, marca y modelo del dispositivo.

### CA-009-2: Cálculo automático
3. Si existe un servicio activo que coincide en tipo, marca y problema (sin distinguir mayúsculas ni tildes, y prefiriendo el del modelo exacto) y la tarifa es mayor que 0, la cotización debe nacer `COTIZADA`.
4. El total debe ser `(costoMateriales + horasEstimadas × tarifaHora) × (1 + margenPorcentaje / 100)`, redondeado a 2 decimales.
5. Si no hay coincidencia, debe nacer `PENDIENTE_REVISION` con valores en 0 y avisar al técnico.

### CA-009-3: Ajuste del técnico
6. El técnico debe poder ajustar horas, costo de materiales, mano de obra y margen; el sistema recalcula, deja la cotización `COTIZADA` y reinicia la vigencia.
7. El sistema debe responder `409` si la cotización ya está `APROBADA` o `RECHAZADA`, y `400` si queda sin horas o con total 0.

### CA-009-4: Fecha estimada
8. La cotización debe mostrar una fecha de entrega estimada, calculada con las horas de todas las órdenes activas más las de este trabajo.

### CA-009-5: Vigencia
9. La cotización debe valer 7 días; pasado el plazo debe pasar a `VENCIDA` y no poder aprobarse (`409`).

### CA-009-6: Respuesta del cliente
10. Aprobar solo debe ser posible si está `COTIZADA` y vigente; crea la orden en `RECIBIDO` con el código de seguimiento y devuelve `ordenId` y `codigoSeguimiento`.
11. La orden creada debe heredar el precio aprobado (`costoManoObra = total − materiales cotizados`).
12. Rechazar debe ser posible en `COTIZADA` y `PENDIENTE_REVISION`; en otro estado, `409`.

### CA-009-7: Privacidad y avisos
13. Un cliente solo debe ver sus cotizaciones (`404` en las ajenas); el técnico ve todas.
14. El técnico debe recibir avisos cuando llega una cotización para revisar y cuando el cliente aprueba una.

---

## 4. Flujo del proceso

```
[Cliente]  Elige dispositivo (o escribe tipo/marca/modelo) y el problema
           │
[Sistema]  ¿Hay servicio del catálogo que coincida y tarifa > 0?
           │ sí → COTIZADA: precio = (materiales + horas × tarifa) × (1 + margen) · fecha · vigencia 7 días
           │ no → PENDIENTE_REVISION → avisa al técnico → el técnico ajusta (PATCH) → COTIZADA
           ▼
[Cliente]  Aprueba o rechaza
           │ aprobar (COTIZADA y vigente) → crea orden RECIBIDO + código de seguimiento + agenda
           │ vencida → 409 · el técnico puede volver a cotizar
           │ rechazar → RECHAZADA
```

---

## 5. Reglas de negocio

- Estados: `PENDIENTE_REVISION`, `COTIZADA`, `APROBADA`, `RECHAZADA`, `VENCIDA`.
- La aprobación de una **cotización** es distinta del estado `ESPERANDO_APROBACION` de una **orden** (D-27).
- La fecha de la cotización es prudente (suma todas las órdenes activas); al aprobar, la agenda real puede adelantarla (D-25).
- Decisiones relacionadas: D-05, D-19, D-20.

---

## 6. Modelo de datos

```
Cotizacion
├── id, cliente (FK), dispositivo (FK nullable), servicio (FK nullable), orden (FK nullable)
├── tipoDispositivo, marca, modelo, problema, descripcion
├── costoMateriales, costoManoObra, margenPorcentaje, total
├── horasEstimadas, fechaEntregaEstimada
├── estado        ENUM  PENDIENTE_REVISION, COTIZADA, APROBADA, RECHAZADA, VENCIDA
└── vigenteHasta, fechaCreacion
```

---

## 7. Endpoints API REST

| Método | Ruta | Descripción | Código | Autenticación |
|---|---|---|---|---|
| `POST` | `/api/cotizaciones` | Solicita una cotización | 201 | `CLIENTE` |
| `GET` | `/api/cotizaciones` | Lista (filtro `estado`, paginada) | 200 | `CLIENTE`, `TECNICO` |
| `GET` | `/api/cotizaciones/{id}` | Detalle con desglose | 200 | `CLIENTE`, `TECNICO` |
| `PATCH` | `/api/cotizaciones/{id}` | El técnico ajusta o cotiza a mano | 200 | `TECNICO` |
| `PATCH` | `/api/cotizaciones/{id}/respuesta` | `{ accion: APROBAR | RECHAZAR }` | 200 | `CLIENTE` |

Cuerpos y respuestas detallados: [contrato de la API](../architecture/contrato-api.md).

---

## 8. Clases del backend

El backend usa capas simples (D-15), sin CQRS: el controlador recibe la petición, el servicio aplica las reglas y el repositorio guarda.

| Capa | Clases |
|---|---|
| Presentación | `CotizacionController`, `CotizacionDtos` |
| Servicio | `CotizacionService`, `CotizadorPrecio`, `CatalogoMatcher`, `PlanificadorEntrega`, `CostosOrden` |
| Repositorio | `CotizacionRepository`, `ServicioCatalogoRepository` |
| Dominio | `Cotizacion`, `EstadoCotizacion` |
