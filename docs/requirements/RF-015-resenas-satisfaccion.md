# RF-015 — Reseñas de Satisfacción

| Campo | Detalle |
|---|---|
| **ID** | RF-015 |
| **Módulo** | Reseñas |
| **Prioridad** | Media |
| **Fase** | 3 |
| **Estado** | Backend implementado y probado. El frontend usa datos de prueba (mocks) hasta la integración |
| **Depende de** | RF-006 |
| **Relacionado con** | RF-017, RF-019 |
| **Pantallas del frontend** | detalle de reparación, `/taller/resenas` |

---

## 1. Descripción

Después de recibir su equipo, el cliente puede dejar **una reseña** por reparación con una calificación de 1 a 5 y un comentario opcional. El técnico ve las reseñas, el promedio y el total.

---

## 2. Actores

| Actor | Rol |
|---|---|
| Cliente | Califica una reparación entregada |
| Técnico | Consulta reseñas y promedio |
| Sistema (RepairSystem) | Valida que la orden esté entregada y que no haya otra reseña |

---

## 3. Criterios de Aceptación

### CA-015-1: Cuándo se puede reseñar
1. La orden debe estar `ENTREGADO`; si no, el sistema debe responder `409`.
2. Solo debe existir una reseña por orden; una segunda debe responder `409`.
3. La orden debe ser del cliente (`404` si es ajena).

### CA-015-2: Contenido
4. La calificación debe ser un entero de 1 a 5 y el comentario opcional.
5. Crear la reseña debe responder `201` con id, orden, calificación, comentario y fecha.

### CA-015-3: Vista del técnico
6. El técnico debe ver el promedio (con un decimal, o `null` sin reseñas), el total y las 100 reseñas más recientes con código de seguimiento, dispositivo y nombre del cliente.

### CA-015-4: Aviso
7. El técnico debe recibir una notificación `RESENA_NUEVA`.

---

## 4. Flujo del proceso

```
[Técnico]  Entrega el equipo → orden ENTREGADO
           ▼
[Cliente]  Abre el detalle de su reparación → califica (1–5) + comentario
           │
[Sistema]  ¿Orden suya y ENTREGADO y sin reseña previa? ── no → 404 / 409
           │ sí → guarda reseña → avisa al técnico
           ▼
[Técnico]  Ve promedio, total y comentarios en /taller/resenas
```

---

## 5. Reglas de negocio

- La reseña también aparece en el detalle de la orden (`resena`, o `null`).
- Solo después de entregar el equipo (D-09).
- Las estadísticas de satisfacción (RF-017) usan estos datos.

---

## 6. Modelo de datos

```
Resena
├── id, orden (FK único), cliente (FK)
├── calificacion  INT 1–5
├── comentario    VARCHAR
└── fecha
```

---

## 7. Endpoints API REST

| Método | Ruta | Descripción | Código | Autenticación |
|---|---|---|---|---|
| `POST` | `/api/ordenes/{id}/resena` | Crea la reseña `{ calificacion, comentario? }` | 201 | `CLIENTE` |
| `GET` | `/api/resenas` | Reseñas, promedio y total | 200 | `TECNICO` |

Cuerpos y respuestas detallados: [contrato de la API](../architecture/contrato-api.md).

---

## 8. Clases del backend

El backend usa capas simples (D-15), sin CQRS: el controlador recibe la petición, el servicio aplica las reglas y el repositorio guarda.

| Capa | Clases |
|---|---|
| Presentación | `ResenaController`, `ResenaDtos` |
| Servicio | `ResenaService`, `NotificacionService` |
| Repositorio | `ResenaRepository` |
| Dominio | `Resena` |
