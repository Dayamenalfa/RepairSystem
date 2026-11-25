# Contrato de la API REST — RepairSystem

Acuerdo entre frontend y backend. **El frontend construye contra este contrato usando datos de prueba (mocks); el backend lo implementa.** Si algo debe cambiar, se cambia primero aquí, en un PR, y se avisa al equipo.

## Convenciones generales

| Tema | Regla |
|------|-------|
| Base | Todas las rutas empiezan con `/api`. En desarrollo el frontend usa el proxy de Vite hacia `http://localhost:8080` |
| Formato | JSON en `camelCase`. Los archivos se envían como `multipart/form-data` |
| Autenticación | Cabecera `Authorization: Bearer <token>`. Sin ella responde `401` |
| Roles | `CLIENTE`, `TECNICO`, `ADMIN`. Un rol sin permiso recibe `403` |
| Identificadores | Números (`number`) |
| Fechas | Texto ISO 8601 (`2026-11-12T14:30:00-05:00`); solo fecha: `2026-11-12` |
| Dinero | Número en pesos colombianos (COP), sin símbolo. El frontend lo formatea |
| Enumeraciones | Texto en `MAYÚSCULAS_CON_GUION_BAJO` |
| Paginación | Parámetros `page` (desde 0) y `size` (por defecto 20, máx. 100). Respuesta: `{ content, page, size, totalElements, totalPages }` |
| Ordenar | `sort=campo,asc` o `sort=campo,desc` |

### Formato de error (siempre igual)

```json
{
  "status": 400,
  "error": "Bad Request",
  "message": "Datos de entrada inválidos",
  "details": ["email: formato no válido"],
  "timestamp": "2026-11-12T14:30:00Z",
  "path": "/api/auth/registro-cliente"
}
```

| Situación | Código |
|-----------|--------|
| Creado | 201 |
| OK | 200 |
| Sin contenido | 204 |
| Datos inválidos | 400 |
| No autenticado | 401 |
| Sin permiso | 403 |
| No encontrado | 404 |
| Conflicto (duplicado, estado no permitido) | 409 |
| Error interno | 500 |

## Autenticación y usuarios (RF-001 a RF-004, RF-020)

| Método | Ruta | Rol | Descripción |
|--------|------|-----|-------------|
| POST | `/api/auth/login` | Público | `{ email, password }` → `{ token, expiresIn, usuario }` |
| POST | `/api/auth/registro-cliente` | Público | Registra un cliente. Requiere `aceptaTratamientoDatos: true` |
| POST | `/api/auth/registro-tecnico` | Público | `multipart`: datos del técnico + archivo `certificado`. Queda `PENDIENTE` |
| POST | `/api/auth/recuperar-password` | Público | `{ email }` → siempre `200` (no revela si existe) |
| POST | `/api/auth/verificar-codigo` | Público | `{ email, codigo }` → `{ tokenTemporal }` |
| POST | `/api/auth/restablecer-password` | Público | `{ tokenTemporal, nuevaPassword }` |
| GET | `/api/auth/me` | Todos | Perfil del usuario autenticado |
| POST | `/api/auth/logout` | Todos | Cierra la sesión |
| GET | `/api/admin/tecnicos` | Admin | Filtros: `verificacion` |
| PATCH | `/api/admin/tecnicos/{id}/verificacion` | Admin | `{ decision: 'APROBADO' \| 'RECHAZADO', motivo? }` |
| GET | `/api/admin/tecnicos/{id}/certificado` | Admin | Descarga el archivo |

## Dispositivos (RF-005)

| Método | Ruta | Rol | Descripción |
|--------|------|-----|-------------|
| GET | `/api/dispositivos` | Cliente, Técnico | Cliente: los suyos. Técnico: exige `?clienteId=`. Devuelve un **arreglo** (lista corta, sin paginar) |
| POST | `/api/dispositivos` | Cliente | Crea un dispositivo |
| GET | `/api/dispositivos/{id}` | Cliente, Técnico | Detalle |
| PUT | `/api/dispositivos/{id}` | Cliente | Actualiza |
| DELETE | `/api/dispositivos/{id}` | Cliente | `409` si tiene órdenes |

### Clientes (para que el técnico registre recepciones)

| Método | Ruta | Rol | Descripción |
|--------|------|-----|-------------|
| GET | `/api/clientes` | Técnico | Busca clientes por nombre, documento o correo (`q`). Paginado. Cada elemento: `{ id, nombres, apellidos, documento, telefono, email }` |

## Órdenes de reparación (RF-006, RF-007, RF-018)

| Método | Ruta | Rol | Descripción |
|--------|------|-----|-------------|
| GET | `/api/ordenes` | Cliente, Técnico | Cliente: las suyas. Técnico: todas. Filtros: `estado`, `grupo` (`NO_INICIADA`, `EN_PROCESO`, `TERMINADA`, `CANCELADA`), `prioridad`, `dispositivoId`, `clienteId`, `desde`, `hasta` |
| GET | `/api/ordenes/{id}` | Cliente, Técnico | Detalle con línea de tiempo, materiales, pagos, fotos y reseña |
| POST | `/api/ordenes` | Técnico | Registra la recepción de un dispositivo |
| PATCH | `/api/ordenes/{id}/estado` | Técnico | `{ estado, diagnostico? }`. `409` si la transición no es válida |
| PATCH | `/api/ordenes/{id}/prioridad` | Técnico | `{ prioridad }` |
| POST | `/api/ordenes/{id}/fotos` | Técnico | `multipart`: `archivo`, `momento`, `descripcion?` |
| GET | `/api/ordenes/{id}/materiales` | Técnico | Materiales usados |
| POST | `/api/ordenes/{id}/materiales` | Técnico | `{ materialId, cantidad }`. Descuenta stock |
| GET | `/api/ordenes/{id}/pagos` | Cliente, Técnico | Abonos y saldo |
| POST | `/api/ordenes/{id}/pagos` | Técnico | `{ monto, metodo, notas? }` |
| POST | `/api/ordenes/{id}/resena` | Cliente | `{ calificacion, comentario? }`. `409` si no está `ENTREGADO` o ya existe |
| GET | `/api/seguimiento/{codigo}` | Público | Estado y línea de tiempo sin datos personales |

Transiciones de estado permitidas: `RECIBIDO → EN_DIAGNOSTICO → ESPERANDO_APROBACION → EN_REPARACION → REPARADO → ENTREGADO`. Se puede ir a `CANCELADO` desde cualquier estado anterior a `ENTREGADO`.

## Servicios, configuración y cotización (RF-008, RF-009)

| Método | Ruta | Rol | Descripción |
|--------|------|-----|-------------|
| GET | `/api/taller/configuracion` | Técnico, Cliente (parcial) | Tarifa, margen, horas por día, horario, contacto |
| PUT | `/api/taller/configuracion` | Técnico | Actualiza la configuración |
| GET | `/api/servicios` | Técnico | Catálogo de servicios |
| POST / PUT / DELETE | `/api/servicios`, `/api/servicios/{id}` | Técnico | Administra el catálogo |
| GET | `/api/catalogo/opciones` | Cliente | `{ tipos, marcas, modelosPorMarca, problemas }` para el formulario de cotización |
| POST | `/api/cotizaciones` | Cliente | Solicita una cotización. Responde `COTIZADA` con precio y fecha, o `PENDIENTE_REVISION` |
| GET | `/api/cotizaciones` | Cliente, Técnico | Lista |
| GET | `/api/cotizaciones/{id}` | Cliente, Técnico | Detalle con desglose |
| PATCH | `/api/cotizaciones/{id}` | Técnico | Ajusta o cotiza manualmente |
| PATCH | `/api/cotizaciones/{id}/respuesta` | Cliente | `{ accion: 'APROBAR' \| 'RECHAZAR' }`. Aprobar crea la orden |

## Domicilio (RF-010)

| Método | Ruta | Rol | Descripción |
|--------|------|-----|-------------|
| POST | `/api/domicilios` | Cliente | Crea la solicitud. Responde `{ id, estado, whatsappUrl }` |
| GET | `/api/domicilios` | Cliente, Técnico | Lista |
| PATCH | `/api/domicilios/{id}/estado` | Cliente, Técnico | Cliente: solo `CANCELADA` (con `motivo`). Técnico: `CONFIRMADA`, `RECOGIDA`, `ENTREGADA` |

## Calendario (RF-011)

| Método | Ruta | Rol | Descripción |
|--------|------|-----|-------------|
| GET | `/api/calendario` | Técnico | Parámetros `desde`, `hasta`. Entregas por día y hora, ordenadas por prioridad |
| GET | `/api/calendario/disponibilidad` | Técnico, Cliente | Parámetro `horas`. Responde la fecha de entrega que propondría el sistema |

## Chat (RF-012)

| Método | Ruta | Rol | Descripción |
|--------|------|-----|-------------|
| GET | `/api/chat/conversaciones` | Técnico | Una conversación por cliente, con último mensaje y no leídos. El cliente recibe solo la suya |
| GET | `/api/chat/conversaciones/{id}/mensajes` | Cliente, Técnico | Paginado, más recientes primero |
| POST | `/api/chat/conversaciones/{id}/mensajes` | Cliente, Técnico | `{ texto }` |
| PATCH | `/api/chat/conversaciones/{id}/leido` | Cliente, Técnico | Marca como leídos |

## Noticias y tienda (RF-013, RF-014)

| Método | Ruta | Rol | Descripción |
|--------|------|-----|-------------|
| GET | `/api/noticias` | Cliente, Técnico | Cliente: solo vigentes |
| POST / PUT / DELETE | `/api/noticias`, `/api/noticias/{id}` | Técnico | Administra |
| GET | `/api/tienda/marcas` | Cliente, Técnico | Marcas con cantidad de enlaces |
| GET | `/api/tienda/enlaces` | Cliente, Técnico | Filtros: `marca`, `modelo`, `categoria`, `q` |
| POST / PUT / DELETE | `/api/tienda/enlaces`, `/api/tienda/enlaces/{id}` | Técnico | Administra |

## Reseñas, materiales y estadísticas (RF-015, RF-016, RF-017)

| Método | Ruta | Rol | Descripción |
|--------|------|-----|-------------|
| GET | `/api/resenas` | Técnico | Lista y promedio |
| GET / POST / PUT | `/api/materiales`, `/api/materiales/{id}` | Técnico | Inventario |
| POST | `/api/materiales/{id}/compras` | Técnico | `{ cantidad, costoTotal, proveedorId?, notas? }`. Aumenta el stock |
| GET | `/api/materiales/alertas` | Técnico | Materiales con `stock ≤ stockMinimo` |
| GET | `/api/proveedores` | Técnico | Lista (y alta con POST) |
| GET | `/api/estadisticas/resumen` | Técnico | Totales y alertas para el inicio |
| GET | `/api/estadisticas/carga-trabajo` | Técnico | Parámetro `periodo=SEMANA \| MES` |
| GET | `/api/estadisticas/proyectos` | Técnico | Conteo por grupo de estado |
| GET | `/api/estadisticas/satisfaccion` | Técnico | Promedio y distribución 1–5 |
| GET | `/api/estadisticas/finanzas` | Técnico | Ingresos y gastos por periodo |

## Notificaciones (RF-019)

| Método | Ruta | Rol | Descripción |
|--------|------|-----|-------------|
| GET | `/api/notificaciones` | Todos | Paginado, con `soloNoLeidas` |
| PATCH | `/api/notificaciones/{id}/leida` | Todos | Marca una |
| PATCH | `/api/notificaciones/leidas` | Todos | Marca todas |
| GET / PUT | `/api/notificaciones/preferencias` | Todos | Canales activos (`APP`, `CORREO`, `TELEGRAM`) |

## Cuerpos de petición y respuestas de dispositivos y órdenes

| Petición | Cuerpo |
|----------|--------|
| `POST /api/dispositivos` y `PUT /api/dispositivos/{id}` | `{ tipo, marca, modelo, serial?, descripcion? }` |
| `POST /api/ordenes` (técnico) | `{ clienteId, dispositivoId, fallaReportada, prioridad?, horasEstimadas?, garantiaDias? }`. Responde `201` con el detalle. Estado inicial `RECIBIDO`, prioridad `NORMAL` y garantía de 30 días si no se indican |
| `PATCH /api/ordenes/{id}/estado` | `{ estado, diagnostico?, nota? }`. `409` si la transición no es válida |
| `PATCH /api/ordenes/{id}/prioridad` | `{ prioridad }` |

- Transiciones permitidas: `RECIBIDO → EN_DIAGNOSTICO`; `EN_DIAGNOSTICO → ESPERANDO_APROBACION | EN_REPARACION`; `ESPERANDO_APROBACION → EN_REPARACION`; `EN_REPARACION → REPARADO`; `REPARADO → ENTREGADO`. Desde cualquier estado anterior a `ENTREGADO` se puede pasar a `CANCELADO`.
- `GET /api/ordenes`: los filtros `desde` y `hasta` son fechas `AAAA-MM-DD` sobre la fecha de ingreso. Un cliente solo ve sus órdenes.
- `fotos` del detalle llega como arreglo vacío y `resena` como `null` mientras no existan esos módulos.
- `GET /api/seguimiento/{codigo}` responde `{ codigoSeguimiento, tipo, marca, modelo, estado, grupo, progreso, fechaIngreso, fechaEntregaEstimada, lineaTiempo }`, sin datos personales. El código no distingue mayúsculas de minúsculas.

## Materiales, proveedores y pagos (RF-016, RF-018)

| Petición | Cuerpo / respuesta |
|----------|--------------------|
| `GET /api/materiales?q=` | Técnico. `Page<Material>` (`q` busca por nombre o categoría) |
| `GET /api/materiales/alertas` | Técnico. **Arreglo** de materiales activos con `stock ≤ stockMinimo` |
| `POST /api/materiales`, `PUT /api/materiales/{id}` | `{ nombre, categoria, unidad?, costoUnitario, stock?, stockMinimo, proveedorId?, activo? }`. `stock` solo se usa al crear: después cambia con compras y con el uso en órdenes |
| `POST /api/materiales/{id}/compras` | `{ cantidad, costoTotal, proveedorId?, notas? }` → `201` `{ id, materialId, cantidad, costoTotal, fecha }`. Suma al stock y actualiza el costo unitario (`costoTotal / cantidad`) |
| `GET /api/proveedores`, `POST /api/proveedores` | Técnico. Arreglo de `{ id, nombre, nit, telefono, correo, direccion }` |
| `GET /api/ordenes/{id}/materiales` | Técnico. Arreglo de `MaterialUsado` |
| `POST /api/ordenes/{id}/materiales` | `{ materialId, cantidad }` → `201` `MaterialUsado`. `409` si no hay stock suficiente o la orden está `ENTREGADO` o `CANCELADO` |
| `GET /api/ordenes/{id}/pagos` | Cliente (solo las suyas) y técnico. `{ pagos: Pago[], total, pagado, saldoPendiente }` |
| `POST /api/ordenes/{id}/pagos` | Técnico. `{ monto, metodo, notas? }` → `201` con el mismo formato. `409` si el abono supera el saldo o la orden está cancelada |

El detalle de la orden (`GET /api/ordenes/{id}`) ya trae `materiales` y `pagos` reales, y `costoMateriales`, `total` y `saldoPendiente` se calculan con ellos: `total = costoManoObra + costoMateriales` y `saldoPendiente = total − abonos`.
