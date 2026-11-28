# RF-016 — Inventario de Materiales, Compras y Gastos por Proyecto

| Campo | Detalle |
|---|---|
| **ID** | RF-016 |
| **Módulo** | Inventario |
| **Prioridad** | Alta |
| **Fase** | 2 |
| **Estado** | Backend implementado y probado. El frontend usa datos de prueba (mocks) hasta la integración |
| **Depende de** | RF-003, RF-006 |
| **Relacionado con** | RF-008, RF-017, RF-019 |
| **Pantallas del frontend** | `/taller/materiales` |

---

## 1. Descripción

El técnico controla su inventario de **materiales** (stock, stock mínimo y costo), registra las **compras** a proveedores y el **consumo** de materiales en cada orden. El sistema avisa cuando un material baja de su mínimo y calcula el costo real de materiales de cada proyecto (orden).

---

## 2. Actores

| Actor | Rol |
|---|---|
| Técnico | Administra materiales, proveedores, compras y consumo |
| Sistema (RepairSystem) | Actualiza el stock, calcula costos y genera alertas |

---

## 3. Criterios de Aceptación

### CA-016-1: Materiales
1. El técnico debe poder crear y editar materiales con nombre (máx. 100), categoría (máx. 60), unidad, costo unitario, stock y stock mínimo, y desactivarlos.
2. El stock inicial solo debe usarse al crear: después cambia únicamente con compras y con el uso en órdenes.
3. Costos y cantidades no pueden ser negativos.
4. El listado debe ser paginado y buscable por nombre o categoría (`q`).

### CA-016-2: Proveedores
5. El técnico debe poder registrar y listar proveedores con nombre, NIT, teléfono, correo y dirección.
6. Un NIT repetido debe responder `409`.

### CA-016-3: Compras
7. Una compra debe indicar cantidad (mayor que 0), costo total, proveedor opcional y notas.
8. Registrar una compra debe sumar al stock y actualizar el costo unitario (`costoTotal / cantidad`).

### CA-016-4: Consumo en órdenes
9. El técnico debe poder registrar el material usado en una orden con cantidad mayor que 0; el sistema descuenta el stock y guarda el costo unitario del momento.
10. El sistema debe responder `409` si el stock no alcanza, si el material está inactivo o si la orden está `ENTREGADO` o `CANCELADO`.

### CA-016-5: Alertas
11. `GET /api/materiales/alertas` debe devolver los materiales activos con `stock ≤ stockMinimo`.
12. Cuando un material cruza su mínimo hacia abajo, el técnico debe recibir una sola notificación `STOCK_BAJO`.

### CA-016-6: Costo por proyecto
13. El detalle de la orden debe incluir los materiales usados y su `costoMateriales`, que entra en el `total` de la orden.

---

## 4. Flujo del proceso

```
[Técnico]  Registra el material (stock, mínimo, costo)  ── POST /api/materiales
           │
[Técnico]  Compra al proveedor ── POST .../compras → suma stock, recalcula costo unitario
           │
[Técnico]  Usa el material en una orden ── POST /api/ordenes/{id}/materiales
           │
[Sistema]  ¿Stock suficiente y orden abierta? ── no → 409
           │ sí → descuenta stock · guarda costo del momento
           │ ¿cruzó el mínimo? ── sí → notificación STOCK_BAJO (una vez)
           ▼
[Técnico]  Consulta alertas y el costo de materiales de cada orden
```

---

## 5. Reglas de negocio

- Una compra y el cambio de stock ocurren en la misma transacción.
- El stock nunca queda negativo.
- Los gastos de las estadísticas (RF-017) son las compras de materiales.
- `GET /api/materiales/alertas` y las listas de proveedores y materiales de una orden devuelven arreglos; el listado de materiales es una página.

---

## 6. Modelo de datos

```
Material
├── id, tecnico (FK), proveedor (FK nullable)
├── nombre, categoria, unidad, costoUnitario, stock, stockMinimo, activo
CompraMaterial
├── id, material (FK), cantidad, costoTotal, fecha, proveedor (FK), notas
MaterialOrden
├── id, orden (FK), material (FK), cantidad, costoUnitario, fecha
Proveedor
└── id, nombre, nit (único), telefono, correo, direccion
```

---

## 7. Endpoints API REST

| Método | Ruta | Descripción | Código | Autenticación |
|---|---|---|---|---|
| `GET` | `/api/materiales` | Inventario paginado (`q`) | 200 | `TECNICO` |
| `GET` | `/api/materiales/{id}` | Detalle de un material | 200 | `TECNICO` |
| `POST` | `/api/materiales` | Crea un material | 201 | `TECNICO` |
| `PUT` | `/api/materiales/{id}` | Actualiza | 200 | `TECNICO` |
| `POST` | `/api/materiales/{id}/compras` | Registra una compra | 201 | `TECNICO` |
| `GET` | `/api/materiales/alertas` | Materiales por agotarse | 200 | `TECNICO` |
| `GET` | `/api/proveedores` | Lista proveedores | 200 | `TECNICO` |
| `POST` | `/api/proveedores` | Crea un proveedor | 201 | `TECNICO` |
| `GET` | `/api/ordenes/{id}/materiales` | Materiales usados en la orden | 200 | `TECNICO` |
| `POST` | `/api/ordenes/{id}/materiales` | Registra el uso de un material | 201 | `TECNICO` |

Cuerpos y respuestas detallados: [contrato de la API](../architecture/contrato-api.md).

---

## 8. Clases del backend

El backend usa capas simples (D-15), sin CQRS: el controlador recibe la petición, el servicio aplica las reglas y el repositorio guarda.

| Capa | Clases |
|---|---|
| Presentación | `MaterialController`, `OrdenMaterialController`, `ProveedorController`, `MaterialDtos` |
| Servicio | `MaterialService`, `OrdenMaterialService`, `ProveedorService`, `CostosOrden` |
| Repositorio | `MaterialRepository`, `CompraMaterialRepository`, `MaterialOrdenRepository`, `ProveedorRepository` |
| Dominio | `Material`, `CompraMaterial`, `MaterialOrden`, `Proveedor` |
