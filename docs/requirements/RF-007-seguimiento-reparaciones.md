# RF-007 — Seguimiento de Reparaciones y Código de Seguimiento

| Campo | Detalle |
|---|---|
| **ID** | RF-007 |
| **Módulo** | Seguimiento |
| **Prioridad** | Alta |
| **Fase** | 1 |
| **Estado** | Backend implementado y probado. El frontend usa datos de prueba (mocks) hasta la integración |
| **Depende de** | RF-006 |
| **Relacionado con** | RF-015, RF-019 |
| **Pantallas del frontend** | `/cliente/reparaciones`, `/seguimiento/:codigo` |

---

## 1. Descripción

El cliente ve sus reparaciones agrupadas por estado y el detalle de cada una con su **línea de tiempo**. Además, cualquier persona que tenga el **código de seguimiento** puede consultar el estado de un equipo sin iniciar sesión y sin ver datos personales.

---

## 2. Actores

| Actor | Rol |
|---|---|
| Cliente | Consulta sus reparaciones y la línea de tiempo |
| Persona con el código | Consulta el estado de un equipo sin cuenta |
| Sistema (RepairSystem) | Entrega la información, ocultando datos personales en la consulta pública |

---

## 3. Criterios de Aceptación

### CA-007-1: Mis reparaciones
1. El cliente debe ver solo sus órdenes, filtrables por grupo (`NO_INICIADA`, `EN_PROCESO`, `TERMINADA`, `CANCELADA`) y por estado.
2. Cada orden debe mostrar estado, progreso y fecha de entrega estimada.

### CA-007-2: Detalle y línea de tiempo
3. El detalle debe incluir la línea de tiempo con cada cambio de estado, su fecha y su nota.
4. Si el cliente pide una orden ajena, el sistema debe responder `404`.

### CA-007-3: Consulta pública
5. `GET /api/seguimiento/{codigo}` debe responder sin autenticación con tipo, marca, modelo, estado, grupo, progreso, fechas y línea de tiempo.
6. La respuesta pública no debe incluir nombre, documento, teléfono, correo ni costos.
7. El código no debe distinguir mayúsculas de minúsculas.
8. Un código inexistente debe responder `404` («No encontramos una reparación con ese código»).

### CA-007-4: Protección contra rastreo
9. La consulta pública debe admitir como máximo 60 peticiones por minuto por IP (`429` al pasarse) para impedir probar códigos al azar.

### CA-007-5: Avisos
10. El cliente debe recibir una notificación cada vez que cambie el estado de su orden.

---

## 4. Flujo del proceso

```
[Cliente]  Abre "Mis reparaciones" → ve grupos y progreso → entra al detalle
           │
[Sistema]  Devuelve la orden con su línea de tiempo (solo si es suya)

[Persona]  Escribe el código en /seguimiento/:codigo (sin iniciar sesión)
           │
[Sistema]  ¿Pasó el límite de 60/min? ── sí → 429
           │ no
           ▼
[Sistema]  Busca el código (sin distinguir mayúsculas)
           │ no existe → 404
           │ existe → estado, progreso, fechas y línea de tiempo (sin datos personales)
```

---

## 5. Reglas de negocio

- El código tiene 10 caracteres de un alfabeto sin 0/O/1/I/L: es difícil de adivinar y fácil de leer por teléfono (RF-006).
- La respuesta pública se arma en `OrdenService` con un objeto aparte (`SeguimientoResponse`) que no tiene campos personales.
- Los estados y progresos son los de RF-006.

---

## 6. Modelo de datos

```
Se apoya en las tablas de RF-006:
OrdenReparacion  → codigoSeguimiento, estado, fechas
OrdenEstadoHistorial → la línea de tiempo (estado, fecha, nota)
```

---

## 7. Endpoints API REST

| Método | Ruta | Descripción | Código | Autenticación |
|---|---|---|---|---|
| `GET` | `/api/ordenes` | Mis reparaciones (cliente: solo las suyas) | 200 | `CLIENTE`, `TECNICO` |
| `GET` | `/api/ordenes/{id}` | Detalle con línea de tiempo | 200 | `CLIENTE`, `TECNICO` |
| `GET` | `/api/seguimiento/{codigo}` | Consulta pública por código | 200 | Pública (limitada a 60/min por IP) |

Cuerpos y respuestas detallados: [contrato de la API](../architecture/contrato-api.md).

---

## 8. Clases del backend

El backend usa capas simples (D-15), sin CQRS: el controlador recibe la petición, el servicio aplica las reglas y el repositorio guarda.

| Capa | Clases |
|---|---|
| Presentación | `OrdenController`, `SeguimientoController`, `OrdenDtos` |
| Servicio | `OrdenService` |
| Seguridad | `LimitePeticionesFilter`, `LimitadorPeticiones` |
| Repositorio | `OrdenReparacionRepository`, `OrdenEstadoHistorialRepository` |
