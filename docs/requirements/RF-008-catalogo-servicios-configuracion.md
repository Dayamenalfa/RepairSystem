# RF-008 — Catálogo de Servicios y Configuración de Precios

| Campo | Detalle |
|---|---|
| **ID** | RF-008 |
| **Módulo** | Servicios y configuración |
| **Prioridad** | Alta |
| **Fase** | 2 |
| **Estado** | Backend implementado y probado. El frontend usa datos de prueba (mocks) hasta la integración |
| **Depende de** | RF-003, RF-016 (materiales) |
| **Relacionado con** | RF-009, RF-011 |
| **Pantallas del frontend** | `/taller/servicios`, `/taller/configuracion` |

---

## 1. Descripción

El técnico configura los datos del taller (tarifa por hora, margen, horas por día, horario, días laborales, contactos de WhatsApp y garantía por defecto) y mantiene un **catálogo de servicios**: combinaciones de tipo de dispositivo, marca, modelo y problema con sus horas estimadas y los materiales que usan. Con esto el sistema calcula las cotizaciones y las fechas de entrega.

---

## 2. Actores

| Actor | Rol |
|---|---|
| Técnico | Configura el taller y administra el catálogo |
| Cliente | Consulta las opciones del catálogo al cotizar y la configuración pública (sin tarifa ni margen) |
| Sistema (RepairSystem) | Valida y guarda la configuración y calcula costos de materiales |

---

## 3. Criterios de Aceptación

### CA-008-1: Configuración
1. El técnico debe poder definir tarifa por hora, margen (%), horas por día, hora de inicio y fin, días laborales, teléfono de WhatsApp, mensajería (nombre y WhatsApp) y garantía por defecto.
2. Los días válidos son `LUN` a `DOM`; las horas usan formato `HH:mm`; los teléfonos admiten de 10 a 15 dígitos o ir vacíos.
3. El sistema debe responder `400` si `horaInicio` no es anterior a `horaFin` o si las horas por día no caben en la jornada.

### CA-008-2: Valores por defecto
4. Si el técnico aún no tiene configuración, el sistema debe crearla con tarifa 0, margen 20 %, 6 horas por día, lunes a viernes de 08:00 a 17:00 y garantía de 30 días.

### CA-008-3: Datos internos
5. El cliente debe recibir la configuración con `tarifaHora` y `margenPorcentaje` en `null`.
6. El cliente debe recibir `404` mientras no haya un técnico aprobado.

### CA-008-4: Catálogo
7. El técnico debe poder crear, editar y desactivar servicios con tipo, marca, modelo (opcional = cualquier modelo), problema y horas estimadas.
8. Cada servicio puede llevar materiales con cantidad; no puede repetir un material ni usar uno inexistente (`400`).
9. `DELETE` debe desactivar el servicio (`204`), no borrarlo; se reactiva con `PUT` y `activo: true`.
10. El costo de materiales del servicio debe calcularse con el costo unitario actual de cada material.

### CA-008-5: Opciones para cotizar
11. `GET /api/catalogo/opciones` debe devolver tipos, marcas, modelos por marca, problemas y servicios activos para armar el formulario en cascada.

---

## 4. Flujo del proceso

```
[Técnico]  Abre /taller/configuracion → escribe tarifa, margen, horario, contactos
           │
[Sistema]  Valida (horario coherente, días válidos, teléfonos) → guarda
           ▼
[Técnico]  Abre /taller/servicios → crea servicio (tipo, marca, modelo, problema, horas, materiales)
           │
[Sistema]  Calcula costoMateriales del servicio · lo deja activo
           ▼
[Cliente]  Al cotizar, el formulario toma /api/catalogo/opciones del catálogo activo
```

---

## 5. Reglas de negocio

- Fórmula que consume este catálogo (RF-009): `total = (materiales + horas × tarifa) × (1 + margen/100)`.
- Con tarifa 0 las cotizaciones no se calculan solas y quedan para revisión manual.
- Zona horaria del taller: `America/Bogota`.
- Un solo taller (D-02, D-23).
- El cliente no ve tarifa ni margen (D-22); sí ve el desglose de sus cotizaciones.

---

## 6. Modelo de datos

```
ConfiguracionTaller
├── id, tecnico (FK único)
├── tarifaHora, margenPorcentaje (20), horasPorDia
├── diasLaborales, horaInicio, horaFin
├── telefonoWhatsapp, mensajeriaNombre, mensajeriaWhatsapp
└── garantiaDiasPorDefecto
ServicioCatalogo
├── id, tecnico (FK), tipoDispositivo, marca, modelo (nullable), problema
├── horasEstimadas, activo
└── servicio_material (servicio, material, cantidad)  → clase `MaterialRequerido`
```

---

## 7. Endpoints API REST

| Método | Ruta | Descripción | Código | Autenticación |
|---|---|---|---|---|
| `GET` | `/api/taller/configuracion` | Consulta (el cliente la recibe sin tarifa ni margen) | 200 | `TECNICO`, `CLIENTE` |
| `PUT` | `/api/taller/configuracion` | Actualiza | 200 | `TECNICO` |
| `GET` | `/api/servicios` | Catálogo (`?incluirInactivos=true`) | 200 | `TECNICO` |
| `POST` | `/api/servicios` | Crea un servicio | 201 | `TECNICO` |
| `PUT` | `/api/servicios/{id}` | Actualiza (o reactiva) | 200 | `TECNICO` |
| `DELETE` | `/api/servicios/{id}` | Desactiva | 204 | `TECNICO` |
| `GET` | `/api/catalogo/opciones` | Opciones para el formulario de cotización | 200 | `CLIENTE`, `TECNICO` |

Cuerpos y respuestas detallados: [contrato de la API](../architecture/contrato-api.md).

---

## 8. Clases del backend

El backend usa capas simples (D-15), sin CQRS: el controlador recibe la petición, el servicio aplica las reglas y el repositorio guarda.

| Capa | Clases |
|---|---|
| Presentación | `ConfiguracionController`, `ServicioController`, `TallerDtos`, `ServicioDtos` |
| Servicio | `ConfiguracionService`, `ServicioCatalogoService`, `CostosServicio` |
| Repositorio | `ConfiguracionTallerRepository`, `ServicioCatalogoRepository` |
| Dominio | `ConfiguracionTaller`, `ServicioCatalogo`, `MaterialRequerido` |
