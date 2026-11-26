# RF-011 — Calendario y Asignación de Fechas por Prioridad

| Campo | Detalle |
|---|---|
| **ID** | RF-011 |
| **Módulo** | Calendario |
| **Prioridad** | Alta |
| **Fase** | 2 |
| **Estado** | Backend implementado y probado. El frontend usa datos de prueba (mocks) hasta la integración |
| **Depende de** | RF-006, RF-008 |
| **Relacionado con** | RF-009, RF-017 |
| **Pantallas del frontend** | `/taller/calendario` |

---

## 1. Descripción

El sistema organiza las órdenes activas en una **agenda**: las atiende una detrás de otra, primero las de mayor prioridad, ocupando sus horas estimadas dentro del horario del taller. De ahí salen la fecha de entrega estimada de cada orden y la vista de calendario del técnico. La agenda se recalcula sola cada vez que algo cambia.

---

## 2. Actores

| Actor | Rol |
|---|---|
| Técnico | Consulta el calendario y cambia prioridades u horas |
| Cliente | Consulta cuándo quedaría lista una reparación nueva |
| Sistema (RepairSystem) | Calcula y actualiza las fechas |

---

## 3. Criterios de Aceptación

### CA-011-1: Calendario del técnico
1. `GET /api/calendario` debe devolver las órdenes en el orden en que se atenderán, con inicio, fin, prioridad, estado, cliente y código; sin parámetros, los próximos 30 días.
2. Si `hasta` es anterior a `desde`, el sistema debe responder `400`.

### CA-011-2: Orden de atención
3. Solo las órdenes activas (`RECIBIDO` a `EN_REPARACION`) con horas estimadas mayores que 0 deben ocupar la agenda.
4. Deben atenderse primero las de mayor prioridad (`URGENTE`, `ALTA`, `NORMAL`, `BAJA`) y, a igual prioridad, la que ingresó antes.

### CA-011-3: Horario del taller
5. Cada orden debe ocupar sus horas dentro de las horas por día, el horario y los días laborales configurados; un trabajo largo debe atravesar varios días.
6. Las fechas deben calcularse en la zona horaria `America/Bogota`.

### CA-011-4: Recálculo automático
7. La agenda debe recalcularse al crear una orden (también al aprobar una cotización), cambiar su estado o prioridad, ajustar sus horas o costos, o cuando el cliente responde una aprobación.
8. Las órdenes sin horas estimadas no deben ocupar agenda y quedan con `fechaEntregaEstimada = null`.

### CA-011-5: Disponibilidad
9. `GET /api/calendario/disponibilidad?horas=` debe devolver cuándo quedaría lista una reparación nueva de esas horas (cola completa más sus horas).
10. El sistema debe responder `400` si `horas` no está entre 0 y 500.

---

## 4. Flujo del proceso

```
[Evento]   Crear orden / cambiar estado / cambiar prioridad / ajustar horas / aprobar
           │
[Sistema]  Toma las órdenes activas con horas > 0
           │  ordena: prioridad (URGENTE → BAJA), luego fecha de ingreso
           │  asigna cada una dentro del horario (horas por día, días laborales)
           │  guarda fechaInicioProgramada y fechaEntregaEstimada
           ▼
[Técnico]  Ve el calendario (GET /api/calendario) con inicio y fin de cada orden
[Cliente]  Consulta GET /api/calendario/disponibilidad?horas=N antes de pedir
```

---

## 5. Reglas de negocio

- La fecha de una cotización es prudente (suma todas las órdenes activas) y la agenda real puede adelantarla (D-25).
- `titulo` del calendario = marca + modelo.
- Decisión relacionada: D-06 y D-24.

---

## 6. Modelo de datos

```
Usa campos de OrdenReparacion (RF-006):
├── prioridad, horasEstimadas, estado
├── fechaInicioProgramada, fechaEntregaEstimada   (las calcula el sistema)
y de ConfiguracionTaller (RF-008):
└── horasPorDia, horaInicio, horaFin, diasLaborales
```

---

## 7. Endpoints API REST

| Método | Ruta | Descripción | Código | Autenticación |
|---|---|---|---|---|
| `GET` | `/api/calendario` | Agenda en el orden de atención (`desde`, `hasta`) | 200 | `TECNICO` |
| `GET` | `/api/calendario/disponibilidad` | Fecha estimada para `horas` nuevas | 200 | `TECNICO`, `CLIENTE` |

Cuerpos y respuestas detallados: [contrato de la API](../architecture/contrato-api.md).

---

## 8. Clases del backend

El backend usa capas simples (D-15), sin CQRS: el controlador recibe la petición, el servicio aplica las reglas y el repositorio guarda.

| Capa | Clases |
|---|---|
| Presentación | `CalendarioController`, `CalendarioDtos` |
| Servicio | `AgendaService`, `PlanificadorEntrega` |
| Repositorio | `OrdenReparacionRepository`, `ConfiguracionTallerRepository` |
| Dominio | `OrdenReparacion`, `Prioridad`, `ConfiguracionTaller` |
