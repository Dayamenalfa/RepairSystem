# RF-017 — Estadísticas del Técnico

| Campo | Detalle |
|---|---|
| **ID** | RF-017 |
| **Módulo** | Estadísticas |
| **Prioridad** | Media |
| **Fase** | 3 |
| **Estado** | Backend implementado y probado. El frontend usa datos de prueba (mocks) hasta la integración |
| **Depende de** | RF-006, RF-015, RF-016, RF-018 |
| **Relacionado con** | RF-011 |
| **Pantallas del frontend** | `/taller/estadisticas`, `/taller/inicio` |

---

## 1. Descripción

El técnico ve un **resumen** de su taller: carga de trabajo por semana y mes, estado de los proyectos, satisfacción de los clientes, ingresos y gastos, y alertas (materiales por agotarse, domicilios y cotizaciones pendientes, mensajes sin leer). Todo se calcula con los datos que el sistema ya guarda.

---

## 2. Actores

| Actor | Rol |
|---|---|
| Técnico | Consulta las estadísticas |
| Sistema (RepairSystem) | Calcula las cifras por periodo |

---

## 3. Criterios de Aceptación

### CA-017-1: Resumen de inicio
1. El resumen debe incluir órdenes en proceso, órdenes no iniciadas, entregas de hoy, alertas de stock, satisfacción promedio (`null` sin reseñas), total de reseñas, domicilios pendientes, cotizaciones por revisar y mensajes sin leer.

### CA-017-2: Carga de trabajo
2. El sistema debe devolver, por cada día del periodo (`SEMANA` de lunes a domingo o `MES`), las órdenes ingresadas, las entregadas y las horas programadas.
3. La lista debe traer todos los días del periodo, con ceros donde no pasó nada, y los totales.

### CA-017-3: Proyectos
4. El sistema debe devolver el conteo por grupo (no iniciadas, en proceso, terminadas, canceladas), el total y el conteo por cada uno de los 7 estados.

### CA-017-4: Satisfacción
5. El sistema debe devolver el promedio con un decimal (o `null`), el total y la distribución de las 5 calificaciones (siempre las cinco).

### CA-017-5: Finanzas
6. El sistema debe devolver ingresos y gastos por día, sus totales y el balance (ingresos − gastos, que puede ser negativo); periodo por defecto `MES`.

### CA-017-6: Zona horaria y acceso
7. Los días deben contarse en la hora del taller (`America/Bogota`).
8. Solo el técnico puede consultar estas rutas (`403` para otros roles).

---

## 4. Flujo del proceso

```
[Técnico]  Abre /taller/estadisticas (o el inicio del taller)
           │
[Sistema]  Consulta órdenes, pagos, compras, reseñas, domicilios, cotizaciones y chat
           │  agrupa por día en hora de Bogotá · rellena los días vacíos con ceros
           ▼
[Frontend] Dibuja: carga de trabajo · proyectos · satisfacción · finanzas · alertas
```

---

## 5. Reglas de negocio

- Ingresos = abonos recibidos; gastos = compras de materiales (D-36). No hay facturas ni costos fijos todavía.
- Horas programadas de un día = horas estimadas de las órdenes activas cuya entrega estimada cae ese día (D-37).
- `entregasHoy` cuenta órdenes activas con `fechaEntregaEstimada` hoy.
- Semana de lunes a domingo (D-35).

---

## 6. Modelo de datos

```
No tiene tablas propias: se calcula con
OrdenReparacion, Pago, CompraMaterial, Resena, Material,
SolicitudDomicilio, Cotizacion y Mensaje.
```

---

## 7. Endpoints API REST

| Método | Ruta | Descripción | Código | Autenticación |
|---|---|---|---|---|
| `GET` | `/api/estadisticas/resumen` | Totales y alertas | 200 | `TECNICO` |
| `GET` | `/api/estadisticas/carga-trabajo` | Carga por día (`periodo`) | 200 | `TECNICO` |
| `GET` | `/api/estadisticas/proyectos` | Conteo por grupo y estado | 200 | `TECNICO` |
| `GET` | `/api/estadisticas/satisfaccion` | Promedio y distribución | 200 | `TECNICO` |
| `GET` | `/api/estadisticas/finanzas` | Ingresos y gastos por día (`periodo`) | 200 | `TECNICO` |

Cuerpos y respuestas detallados: [contrato de la API](../architecture/contrato-api.md).

---

## 8. Clases del backend

El backend usa capas simples (D-15), sin CQRS: el controlador recibe la petición, el servicio aplica las reglas y el repositorio guarda.

| Capa | Clases |
|---|---|
| Presentación | `EstadisticasController`, `EstadisticasDtos` |
| Servicio | `EstadisticasService` |
| Repositorio | Consultas de agregación en los repositorios de órdenes, pagos, compras, reseñas, domicilios, cotizaciones y mensajes |
