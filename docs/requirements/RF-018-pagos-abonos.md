# RF-018 — Pagos y Abonos

| Campo | Detalle |
|---|---|
| **ID** | RF-018 |
| **Módulo** | Pagos |
| **Prioridad** | Media |
| **Fase** | 3 |
| **Estado** | Backend implementado y probado. El frontend usa datos de prueba (mocks) hasta la integración |
| **Depende de** | RF-006 |
| **Relacionado con** | RF-016, RF-017 |
| **Pantallas del frontend** | detalle de reparación |

---

## 1. Descripción

Una orden puede pagarse en **varios abonos** (efectivo o transferencia). El técnico los registra y el cliente consulta cuánto ha pagado y cuánto debe. El saldo pendiente se calcula con el total de la orden (mano de obra + materiales) menos los abonos.

---

## 2. Actores

| Actor | Rol |
|---|---|
| Técnico | Registra los abonos |
| Cliente | Consulta los pagos y el saldo de sus órdenes |
| Sistema (RepairSystem) | Valida montos y calcula el saldo |

---

## 3. Criterios de Aceptación

### CA-018-1: Registrar un abono
1. El técnico debe indicar monto (mayor que 0), método (`EFECTIVO` o `TRANSFERENCIA`) y notas opcionales (máx. 300).
2. La respuesta debe ser `201` con la lista de pagos, el total, lo pagado y el saldo pendiente.

### CA-018-2: Reglas
3. El sistema debe responder `409` si el abono supera el saldo pendiente.
4. El sistema debe responder `409` si la orden está `CANCELADO`.

### CA-018-3: Consulta
5. El técnico debe ver los pagos de cualquier orden y el cliente solo los de las suyas (`404` en las ajenas).
6. `GET .../pagos` debe devolver `{ pagos, total, pagado, saldoPendiente }`.

### CA-018-4: Detalle de la orden
7. El detalle de la orden debe incluir los pagos, `total` y `saldoPendiente`.

---

## 4. Flujo del proceso

```
[Técnico]  Recibe un pago → POST /api/ordenes/{id}/pagos { monto, metodo, notas }
           │
[Sistema]  ¿Monto > 0? ¿Orden no cancelada? ¿Monto ≤ saldo pendiente? ── no → 400 / 409
           │ sí → guarda el abono · recalcula saldo
           ▼
[Cliente]  Consulta GET .../pagos → pagado y saldoPendiente
```

---

## 5. Reglas de negocio

- `total = costoManoObra + costoMateriales`; `saldoPendiente = total − abonos`.
- Los abonos son los ingresos de las estadísticas (RF-017, D-36).
- No hay facturación ni pasarela de pago en esta versión.

---

## 6. Modelo de datos

```
Pago
├── id, orden (FK)
├── monto      NUMERIC(12,2)
├── metodo     ENUM  EFECTIVO, TRANSFERENCIA
├── fecha
└── notas      VARCHAR(300)
```

---

## 7. Endpoints API REST

| Método | Ruta | Descripción | Código | Autenticación |
|---|---|---|---|---|
| `GET` | `/api/ordenes/{id}/pagos` | Abonos y saldo | 200 | `CLIENTE` (los suyos), `TECNICO` |
| `POST` | `/api/ordenes/{id}/pagos` | Registra un abono | 201 | `TECNICO` |

Cuerpos y respuestas detallados: [contrato de la API](../architecture/contrato-api.md).

---

## 8. Clases del backend

El backend usa capas simples (D-15), sin CQRS: el controlador recibe la petición, el servicio aplica las reglas y el repositorio guarda.

| Capa | Clases |
|---|---|
| Presentación | `PagoController`, `PagoDtos` |
| Servicio | `PagoService`, `CostosOrden` |
| Repositorio | `PagoRepository` |
| Dominio | `Pago`, `MetodoPago` |
