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

### Límite de peticiones (`429`)

`POST /api/auth/**` (login, registro, recuperación) admite **30 peticiones por minuto por IP** y `GET /api/seguimiento/**` **60 por minuto**. Al pasarse, la API responde `429` con el formato de error normal y la cabecera `Retry-After` (segundos de espera). El uso normal nunca lo alcanza; el frontend solo debe mostrar el `message` que llega.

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
| Demasiadas peticiones | 429 |
| Error interno | 500 |

## Autenticación y usuarios (RF-001 a RF-004, RF-020)

| Método | Ruta | Rol | Descripción |
|--------|------|-----|-------------|
| POST | `/api/auth/login` | Público | `{ email, password }` → `{ token, expiresIn, usuario }` |
| POST | `/api/auth/registro-cliente` | Público | Registra un cliente. Requiere `aceptaTratamientoDatos: true` |
| POST | `/api/auth/registro-tecnico` | Público | `multipart`: datos del técnico + archivo `certificado`. Queda `PENDIENTE` |
| POST | `/api/auth/recuperar-password` | Público | `{ email }` → siempre `200 { mensaje }` (no revela si existe) |
| POST | `/api/auth/verificar-codigo` | Público | `{ email, codigo }` → `{ tokenTemporal }` |
| POST | `/api/auth/restablecer-password` | Público | `{ tokenTemporal, nuevaPassword }` → `204` |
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
| PATCH | `/api/ordenes/{id}/costos` | Técnico | `{ horasEstimadas?, costoManoObra? }`. Fija las horas de trabajo y la mano de obra. Responde el detalle |
| PATCH | `/api/ordenes/{id}/respuesta` | Cliente | `{ accion: 'APROBAR' \| 'RECHAZAR', motivo? }`. Solo cuando la orden está `ESPERANDO_APROBACION`. Responde el detalle |
| POST | `/api/ordenes/{id}/fotos` | Técnico | `multipart`: `archivo`, `momento`, `descripcion?` → `201` `Foto`. Ver "Recuperación de contraseña y fotos" |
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
| GET | `/api/taller/configuracion` | Técnico, Cliente (parcial) | Tarifa, margen, horas por día, horario, contacto. El cliente recibe `tarifaHora` y `margenPorcentaje` en `null` |
| PUT | `/api/taller/configuracion` | Técnico | Actualiza la configuración |
| GET | `/api/servicios` | Técnico | Catálogo de servicios (activos; `?incluirInactivos=true` para todos) |
| POST / PUT / DELETE | `/api/servicios`, `/api/servicios/{id}` | Técnico | Administra el catálogo. `DELETE` **desactiva** el servicio (`204`) |
| GET | `/api/catalogo/opciones` | Cliente, Técnico | `{ tipos, marcas, modelosPorMarca, problemas, servicios }` para el formulario de cotización |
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
| GET | `/api/chat/conversaciones` | Cliente, Técnico | Arreglo. Cliente: solo la suya (se crea sola la primera vez). Técnico: todas |
| POST | `/api/chat/conversaciones` | Técnico | `{ clienteId }`. Abre (o encuentra) la conversación con ese cliente. Responde `200` |
| GET | `/api/chat/conversaciones/{id}/mensajes` | Cliente, Técnico | `Page<Mensaje>`, más recientes primero |
| POST | `/api/chat/conversaciones/{id}/mensajes` | Cliente, Técnico | `{ texto }` → `201` `Mensaje` |
| PATCH | `/api/chat/conversaciones/{id}/leido` | Cliente, Técnico | `204`. Marca como leídos los mensajes de la otra persona |

Detalle en la sección "Chat y estadísticas".

## Noticias y tienda (RF-013, RF-014)

| Método | Ruta | Rol | Descripción |
|--------|------|-----|-------------|
| GET | `/api/noticias` | Cliente, Técnico | Arreglo. Cliente: solo vigentes. Técnico: todas las no borradas |
| POST / PUT / DELETE | `/api/noticias`, `/api/noticias/{id}` | Técnico | Administra |
| GET | `/api/tienda/marcas` | Cliente, Técnico | Arreglo `{ marca, cantidad }` |
| GET | `/api/tienda/enlaces` | Cliente, Técnico | Arreglo. Filtros opcionales: `marca`, `modelo`, `categoria`, `q` |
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
| GET | `/api/estadisticas/carga-trabajo` | Técnico | Parámetro `periodo=SEMANA \| MES` (por defecto `SEMANA`) |
| GET | `/api/estadisticas/proyectos` | Técnico | Conteo por grupo y por estado |
| GET | `/api/estadisticas/satisfaccion` | Técnico | Promedio y distribución 1–5 |
| GET | `/api/estadisticas/finanzas` | Técnico | Ingresos y gastos por día. Parámetro `periodo` (por defecto `MES`) |

## Notificaciones (RF-019)

| Método | Ruta | Rol | Descripción |
|--------|------|-----|-------------|
| GET | `/api/notificaciones` | Todos | Paginado, con `soloNoLeidas` (por defecto `false`) |
| PATCH | `/api/notificaciones/{id}/leida` | Todos | Marca una |
| PATCH | `/api/notificaciones/leidas` | Todos | Marca todas. `204` |
| GET / PUT | `/api/notificaciones/preferencias` | Todos | Arreglo de canales (`APP`, `CORREO`, `TELEGRAM`) |

## Cuerpos de petición y respuestas de dispositivos y órdenes

| Petición | Cuerpo |
|----------|--------|
| `POST /api/dispositivos` y `PUT /api/dispositivos/{id}` | `{ tipo, marca, modelo, serial?, descripcion? }` |
| `POST /api/ordenes` (técnico) | `{ clienteId, dispositivoId, fallaReportada, prioridad?, horasEstimadas?, garantiaDias? }`. Responde `201` con el detalle. Estado inicial `RECIBIDO`, prioridad `NORMAL` y garantía de 30 días si no se indican |
| `PATCH /api/ordenes/{id}/estado` | `{ estado, diagnostico?, nota? }`. `409` si la transición no es válida |
| `PATCH /api/ordenes/{id}/prioridad` | `{ prioridad }` |

- Transiciones permitidas: `RECIBIDO → EN_DIAGNOSTICO`; `EN_DIAGNOSTICO → ESPERANDO_APROBACION | EN_REPARACION`; `ESPERANDO_APROBACION → EN_REPARACION`; `EN_REPARACION → REPARADO`; `REPARADO → ENTREGADO`. Desde cualquier estado anterior a `ENTREGADO` se puede pasar a `CANCELADO`.
- `GET /api/ordenes`: los filtros `desde` y `hasta` son fechas `AAAA-MM-DD` sobre la fecha de ingreso. Un cliente solo ve sus órdenes.
- `fotos` del detalle trae las fotos de la orden (de la más antigua a la más reciente); `resena` trae la reseña de la orden o `null` si no tiene.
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

## Configuración, catálogo y cotizaciones (RF-008, RF-009)

### Configuración del taller

`PUT /api/taller/configuracion` (técnico) recibe y `GET` devuelve:

```json
{
  "tarifaHora": 30000, "margenPorcentaje": 20, "horasPorDia": 6,
  "horaInicio": "08:00", "horaFin": "17:00",
  "diasLaborales": ["LUN", "MAR", "MIE", "JUE", "VIE"],
  "telefonoWhatsapp": "573007654321", "mensajeriaNombre": "Servi Flash", "mensajeriaWhatsapp": "573001112233",
  "garantiaDiasPorDefecto": 30
}
```

- Días válidos: `LUN`, `MAR`, `MIE`, `JUE`, `VIE`, `SAB`, `DOM`. Horas en formato `HH:mm`. Los teléfonos admiten de 10 a 15 dígitos (con `+` opcional) o vacío.
- `400` si `horaInicio` no es anterior a `horaFin`, si las `horasPorDia` no caben en la jornada, o si algún día no es válido.
- Si el técnico aún no tiene configuración, el `GET` la crea con valores por defecto (tarifa 0, margen 20 %, 6 h por día, lunes a viernes de 08:00 a 17:00, garantía 30 días). Con tarifa 0 las cotizaciones no se calculan solas.
- Para el **cliente**, `GET` responde `404` mientras no haya un técnico aprobado, y devuelve `tarifaHora` y `margenPorcentaje` como `null` (son datos internos).

### Catálogo de servicios

| Petición | Cuerpo / respuesta |
|----------|--------------------|
| `POST /api/servicios`, `PUT /api/servicios/{id}` | `{ tipoDispositivo, marca, modelo?, problema, horasEstimadas, materiales?: [{ materialId, cantidad }], activo? }` → `ServicioCatalogo`. `modelo` vacío significa "cualquier modelo de la marca". `400` si un material no existe o está repetido |
| `GET /api/servicios` | Arreglo de `{ id, tipoDispositivo, marca, modelo, problema, horasEstimadas, materiales: [{ materialId, nombre, cantidad, costoUnitario }], costoMateriales, activo }` |
| `DELETE /api/servicios/{id}` | `204`. No borra: pone `activo = false` porque las cotizaciones ya hechas lo referencian. Se reactiva con `PUT` y `activo: true` |
| `GET /api/catalogo/opciones` | `{ tipos: TipoDispositivo[], marcas: string[], modelosPorMarca: { [marca]: string[] }, problemas: string[], servicios: [{ id, tipoDispositivo, marca, modelo, problema }] }`. Sale de los servicios activos. `servicios` permite filtrar en cascada (tipo → marca → modelo → problema). El cliente puede escribir libremente una marca, modelo o problema que no esté: la cotización queda `PENDIENTE_REVISION` |

### Cotizaciones

| Petición | Cuerpo / respuesta |
|----------|--------------------|
| `POST /api/cotizaciones` (cliente) | `{ dispositivoId?, tipoDispositivo?, marca?, modelo?, problema, descripcion? }` → `201` `Cotizacion`. Con `dispositivoId` (un dispositivo activo del cliente) el tipo, la marca y el modelo se toman de ese dispositivo; sin él los tres son obligatorios (`400`) |
| `GET /api/cotizaciones` | Cliente: las suyas. Técnico: todas. Filtro `estado`. `Page<Cotizacion>`, más recientes primero |
| `GET /api/cotizaciones/{id}` | Cliente (`404` si es ajena) y técnico |
| `PATCH /api/cotizaciones/{id}` (técnico) | `{ horasEstimadas?, costoMateriales?, costoManoObra?, margenPorcentaje? }`. Lo que no se envía conserva su valor. Recalcula, deja la cotización `COTIZADA`, reinicia la vigencia y recalcula la fecha. `409` si ya está `APROBADA` o `RECHAZADA`; `400` si queda sin horas o con total 0. Sin `costoManoObra` se usa `horas × tarifa` |
| `PATCH /api/cotizaciones/{id}/respuesta` (cliente) | `{ accion: 'APROBAR' \| 'RECHAZAR' }` → `Cotizacion`. Aprobar crea la orden y responde con `ordenId` y `codigoSeguimiento` |

`Cotizacion`: `{ id, estado, tipoDispositivo, marca, modelo, problema, descripcion, costoMateriales, costoManoObra, margenPorcentaje, total, horasEstimadas, fechaEntregaEstimada, vigenteHasta, fechaCreacion, clienteNombre, dispositivoId, ordenId, codigoSeguimiento }`. `ordenId` y `codigoSeguimiento` solo vienen si fue aprobada; `fechaEntregaEstimada` y `vigenteHasta` son `null` mientras esté `PENDIENTE_REVISION`.

**Reglas**

- **Cálculo automático:** si el catálogo tiene un servicio activo que coincide en tipo, marca y problema (sin distinguir mayúsculas ni tildes; si hay uno para el modelo exacto se prefiere sobre el de "cualquier modelo") y la tarifa por hora es mayor que 0, la cotización nace `COTIZADA` con `total = (costoMateriales + horasEstimadas × tarifaHora) × (1 + margenPorcentaje / 100)`, redondeado a 2 decimales. Si no, nace `PENDIENTE_REVISION` con todo en 0 y el técnico la completa con `PATCH`.
- **Vigencia:** 7 días desde que se emite. Pasado ese plazo pasa a `VENCIDA` (se actualiza al consultar). Una cotización `VENCIDA` no se puede aprobar (`409`); el técnico puede volver a cotizarla con `PATCH`.
- **Fecha de entrega estimada:** el taller trabaja `horasPorDia` horas en cada día laboral, desde `horaInicio` y sin pasar de `horaFin`. Se suman las horas estimadas de las órdenes que aún no terminan (estados `RECIBIDO` a `EN_REPARACION`) más las de este trabajo. Zona horaria `America/Bogota`.
- **Aprobar:** solo si está `COTIZADA` y vigente (`409` en otro caso). Crea la orden en estado `RECIBIDO` con la garantía por defecto del taller, el código de seguimiento y la fecha estimada de la cotización. Si la cotización no tenía dispositivo, se registra uno nuevo para el cliente. La orden hereda el precio aprobado: `costoManoObra = total − costoMateriales cotizados`; así, al registrar los materiales usados, el `total` de la orden vuelve al precio aprobado.
- **Rechazar:** permitido en `COTIZADA` y `PENDIENTE_REVISION`; `409` en cualquier otro estado.
- La aprobación de una **cotización** es distinta del estado `ESPERANDO_APROBACION` de una **orden**: este último lo pone el técnico y el cliente responde con `PATCH /api/ordenes/{id}/respuesta` (ver más abajo).
- La **fecha de entrega estimada** de una cotización es prudente: suma las horas de **todas** las órdenes activas. Al aprobarla, la agenda (ver más abajo) reubica la orden según su prioridad y puede adelantar la fecha.

## Calendario, domicilios, reseñas y aprobación de órdenes (RF-010, RF-011, RF-015)

### Calendario y fecha de entrega (RF-011)

| Petición | Respuesta |
|----------|-----------|
| `GET /api/calendario?desde=AAAA-MM-DD&hasta=AAAA-MM-DD` (técnico) | Arreglo de `{ ordenId, codigoSeguimiento, titulo, clienteNombre, inicio, fin, prioridad, estado }`, en el orden en que se atenderán. Sin parámetros: los próximos 30 días. `400` si `hasta` es anterior a `desde`. `titulo` es `marca + modelo` |
| `GET /api/calendario/disponibilidad?horas=2.5` (técnico, cliente) | `{ horas, fechaEntregaEstimada }`: cuándo quedaría lista una reparación nueva de esas horas si se pidiera ahora (cola completa más sus horas). `400` si `horas` no está entre 0 y 500 |

**Reglas de la agenda**

- Las órdenes **activas** (`RECIBIDO`, `EN_DIAGNOSTICO`, `ESPERANDO_APROBACION`, `EN_REPARACION`) con horas estimadas mayores que 0 se atienden **una detrás de otra**: primero la de mayor prioridad (`URGENTE`, `ALTA`, `NORMAL`, `BAJA`) y, a igual prioridad, la que ingresó antes.
- Cada orden ocupa sus `horasEstimadas` dentro del horario del taller (`horasPorDia`, `horaInicio`, `horaFin`, `diasLaborales`, zona `America/Bogota`). `inicio` es el momento en que empieza a trabajarse y `fin` coincide con `fechaEntregaEstimada` de la orden. Un trabajo largo atraviesa varios días.
- La agenda se **recalcula** (y se guardan `fechaEntregaEstimada` en la orden) cada vez que cambia algo que mueve la cola: crear una orden (también al aprobar una cotización), cambiar su estado o su prioridad, ajustar sus costos u horas, o que el cliente responda una aprobación. Las órdenes sin horas estimadas no ocupan agenda y quedan con `fechaEntregaEstimada = null`.
- `GET /api/ordenes` y `GET /api/ordenes/{id}` ya devuelven la `fechaEntregaEstimada` actualizada.

### Domicilios (RF-010)

| Petición | Cuerpo / respuesta |
|----------|--------------------|
| `POST /api/domicilios` (cliente) | `{ tipo: 'RECOGIDA' \| 'ENTREGA', ordenId?, direccion, barrio?, referencias?, ventanaHoraria?, fechaPreferida? }` → `201` `Domicilio` con estado `PENDIENTE` y `whatsappUrl` |
| `GET /api/domicilios` | Cliente: las suyas. Técnico: todas. Filtro `estado`. `Page<Domicilio>`, más recientes primero |
| `PATCH /api/domicilios/{id}/estado` | `{ estado, motivo? }` → `Domicilio`. Reglas abajo |

`Domicilio`: `{ id, ordenId, codigoSeguimiento, tipo, estado, direccion, barrio, referencias, ventanaHoraria, fechaPreferida, whatsappUrl, motivoCancelacion, clienteNombre, clienteTelefono, fechaCreacion }`.

**Reglas**

- `whatsappUrl` es un enlace `https://wa.me/<número>?text=<mensaje>` que abre WhatsApp con el mensaje ya escrito (cliente, teléfono, tipo, equipo y código de la orden, dirección, referencias, fecha y horario, número de solicitud). El número es el de la mensajería configurada y, si no hay, el WhatsApp del taller; `409` si no hay ninguno.
- **Entrega:** exige `ordenId` (`400`) y que la orden esté `REPARADO` (`409`). **Recogida:** si trae `ordenId`, la orden debe estar `RECIBIDO` (el taller aún no tiene el equipo); sin `ordenId` se permite. La orden debe ser del cliente (`404` si no). `409` si ya hay una solicitud activa (`PENDIENTE` o `CONFIRMADA`) del mismo tipo para esa orden. `400` si `fechaPreferida` es anterior a hoy.
- **Cliente:** solo puede pasar sus solicitudes a `CANCELADA`, con `motivo` obligatorio (`400`), y solo mientras estén `PENDIENTE` o `CONFIRMADA` (`409`). Cualquier otro estado: `403`.
- **Técnico:** `PENDIENTE → CONFIRMADA`; luego `CONFIRMADA → RECOGIDA` si es una recogida o `CONFIRMADA → ENTREGADA` si es una entrega. Cualquier otro cambio, incluido cancelar: `409`.
- Marcar un domicilio como `ENTREGADA` no cambia la orden: el técnico la pasa a `ENTREGADO` por su cuenta.

### Reseñas (RF-015)

| Petición | Cuerpo / respuesta |
|----------|--------------------|
| `POST /api/ordenes/{id}/resena` (cliente) | `{ calificacion: 1-5, comentario? }` → `201` `Resena` (`{ id, ordenId, calificacion, comentario, fecha }`). `404` si la orden es ajena; `409` si no está `ENTREGADO` o ya tiene reseña |
| `GET /api/resenas` (técnico) | `{ promedio, total, resenas: [{ id, ordenId, calificacion, comentario, fecha, codigoSeguimiento, dispositivo, clienteNombre }] }`. `promedio` es `null` sin reseñas, o un número con un decimal. Trae las 100 más recientes |

### Aprobación y costos de una orden

| Petición | Cuerpo / respuesta |
|----------|--------------------|
| `PATCH /api/ordenes/{id}/respuesta` (cliente) | `{ accion: 'APROBAR' \| 'RECHAZAR', motivo? }` → detalle de la orden. `404` si es ajena; `409` si no está `ESPERANDO_APROBACION`. **Aprobar** la pasa a `EN_REPARACION`; **rechazar** la pasa a `CANCELADO`. Ambas dejan una nota en la línea de tiempo (con el motivo, si lo hay) |
| `PATCH /api/ordenes/{id}/costos` (técnico) | `{ horasEstimadas?, costoManoObra? }` → detalle de la orden. Debe venir al menos uno (`400`); ninguno puede ser negativo; `409` si la orden está `ENTREGADO` o `CANCELADO`. Cambiar las horas reacomoda la agenda |

Flujo típico de un costo extra: el técnico diagnostica, ajusta `costoManoObra` y horas con `PATCH .../costos`, pasa la orden a `ESPERANDO_APROBACION` (con una `nota` que explique el cambio) y el cliente responde con `PATCH .../respuesta`.

## Noticias, tienda y notificaciones (RF-013, RF-014, RF-019)

### Noticias

| Petición | Cuerpo / respuesta |
|----------|--------------------|
| `GET /api/noticias` (cliente, técnico) | Arreglo de `Noticia` = `{ id, titulo, texto, tipo, enlace, imagenUrl, publicadaDesde, vigenteHasta, vigente, nueva }`, de la más reciente a la más antigua. **Cliente:** solo las vigentes, máximo 50. **Técnico:** todas las que no ha borrado (también las vencidas), máximo 100; `vigente` indica si hoy las ve el cliente |
| `POST /api/noticias` (técnico) | `{ titulo (3-150), texto (máx. 1000), tipo?, enlace?, imagenUrl?, vigenteHasta? }` → `201` `Noticia` |
| `PUT /api/noticias/{id}` (técnico) | Mismo cuerpo → `Noticia`. Conserva la fecha de publicación. `404` si no existe o ya fue borrada |
| `DELETE /api/noticias/{id}` (técnico) | `204`. Solo la desactiva (deja de verse) |
| `PATCH /api/noticias/{id}/vista` (cliente) | `204`. Marca esa noticia como vista por este cliente. Repetirlo no hace nada. `404` si no existe, está borrada o ya no está vigente |
| `PATCH /api/noticias/vistas` (cliente) | `204`. Marca como vistas todas las noticias vigentes que le salen hoy |

- `tipo` es `PROMOCION`, `NOVEDAD`, `AVISO` o `CONSEJO`. Al crear sin él queda `NOVEDAD`; al editar sin él se conserva el que tenía. Un valor que no sea de esa lista responde `400`.
- **Imagen:** la API no guarda imágenes de noticias. El frontend toma la foto de una carpeta propia según el `tipo`: `/img/noticias/<tipo en minúscula>/<n>.jpg` (por ejemplo `/img/noticias/promocion/2.jpg`), con `n = 1 + (id % cantidadDeFotosDeEseTipo)`, de modo que la elección parece al azar pero no cambia entre visitas. Si la noticia trae `imagenUrl` (enlace `http://` o `https://`), se usa esa en lugar de la de la carpeta.
- **`nueva`:** para el **cliente** es `true` mientras no haya visto esa noticia (ni la haya marcado con `PATCH .../vista` o `PATCH .../vistas`); para el técnico siempre es `false`. El frontend resalta las nuevas y debe marcarlas como vistas cuando el cliente las abre (o con «Marcar todas como vistas»).
- `enlace` e `imagenUrl` son opcionales y, si vienen, deben empezar por `http://` o `https://` (`400` si no). Un texto vacío se trata como "sin enlace".
- `vigenteHasta` debe ser una fecha futura (`400` si no). Sin ella, la noticia no vence.
- Una noticia es **vigente** si no está borrada, ya se publicó y su `vigenteHasta` no pasó.
- Al crear una noticia, todos los clientes con cuenta activa reciben una notificación `NOTICIA`.

### Tienda

| Petición | Cuerpo / respuesta |
|----------|--------------------|
| `GET /api/tienda/marcas` | Arreglo `[{ marca, cantidad }]` ordenado por nombre. `Samsung` y `samsung` cuentan como la misma marca |
| `GET /api/tienda/enlaces?marca&modelo&categoria&q` | Arreglo de `EnlaceTienda` = `{ id, marca, modelo, categoria, nombre, url, tienda }`, ordenado por marca y nombre. Todos los filtros son opcionales |
| `POST /api/tienda/enlaces` (técnico) | `{ marca, modelo?, categoria, nombre, url, tienda }` → `201` `EnlaceTienda` |
| `PUT /api/tienda/enlaces/{id}` (técnico) | Mismo cuerpo → `EnlaceTienda`. `404` si no existe o fue borrado |
| `DELETE /api/tienda/enlaces/{id}` (técnico) | `204`. Solo lo desactiva |

- `categoria`: `CONTROLES`, `CABLES`, `CABEZALES`, `KITS_LIMPIEZA`, `PANTALLAS`, `BATERIAS` u `OTROS`.
- Los filtros no distinguen mayúsculas. `modelo` devuelve los enlaces de ese modelo **y** los generales de la marca (los que no tienen modelo). `q` busca en nombre, marca, modelo y tienda.
- `url` debe empezar por `http://` o `https://` y no llevar espacios (`400` si no). El frontend la abre en otra pestaña con `rel="noopener noreferrer"`.

### Notificaciones

`Notificacion` = `{ id, tipo, titulo, mensaje, enlaceInterno, leida, fecha }`, de la más reciente a la más antigua. `enlaceInterno` es una ruta del frontend (por ejemplo `/cliente/reparaciones/7`) o `null`.

| Petición | Respuesta |
|----------|-----------|
| `GET /api/notificaciones?soloNoLeidas=false&page&size` | `Page<Notificacion>` de la persona que consulta. **Contador de la campana:** `?soloNoLeidas=true&size=1` y leer `totalElements` |
| `PATCH /api/notificaciones/{id}/leida` | `Notificacion` marcada como leída. `404` si no es suya |
| `PATCH /api/notificaciones/leidas` | `204`. Marca como leídas todas las suyas |
| `GET /api/notificaciones/preferencias` | Siempre 3 filas, en este orden: `[{ canal: 'APP', activo, telegramChatId }, { canal: 'CORREO', ... }, { canal: 'TELEGRAM', ... }]`. Sin nada guardado: `APP` activo, los otros apagados |
| `PUT /api/notificaciones/preferencias` | Cuerpo: arreglo `[{ canal, activo, telegramChatId? }]` con los canales que cambian (los demás se quedan igual). Responde las 3 filas |

- Para activar `TELEGRAM` hace falta un `telegramChatId` numérico (puede ser negativo); si ya había uno guardado y no se envía otro, se conserva. `400` si falta, si hay canales repetidos o si falta `canal` o `activo`.
- **Hoy solo se entrega el canal `APP`** (la campana). `CORREO` y `TELEGRAM` se guardan como preferencia para cuando existan esos envíos. Si alguien apaga `APP`, deja de recibir avisos en la campana.

**Tipos y cuándo se generan**

| `tipo` | Para quién | Cuándo |
|--------|-----------|--------|
| `ORDEN_CREADA` | Cliente | El técnico registra la recepción de su equipo |
| `ORDEN_ESTADO` | Cliente | El técnico cambia el estado de su orden (con `ESPERANDO_APROBACION` el título pide su aprobación) |
| `ORDEN_RESPUESTA` | Técnico | El cliente aprueba o rechaza una orden en `ESPERANDO_APROBACION` |
| `COTIZACION_REVISION` | Técnico | Un cliente pide una cotización que no está en el catálogo |
| `COTIZACION_APROBADA` | Técnico | Un cliente aprueba una cotización (se crea la orden) |
| `DOMICILIO_NUEVO` | Técnico | Un cliente pide una recogida o entrega |
| `DOMICILIO_ESTADO` | Cliente / técnico | El técnico avanza la solicitud (aviso al cliente) o el cliente la cancela (aviso al técnico) |
| `RESENA_NUEVA` | Técnico | Un cliente deja una reseña |
| `STOCK_BAJO` | Técnico | Un material baja hasta su stock mínimo o menos (una sola vez al cruzar el mínimo) |
| `NOTICIA` | Todos los clientes | El técnico publica una noticia |
| `MENSAJE_NUEVO` | La otra persona del chat | Alguien escribe y la otra persona no tenía mensajes suyos sin leer (una ráfaga avisa una sola vez) |

---

## Chat y estadísticas (RF-012, RF-017)

### Chat

`Conversacion` = `{ id, clienteId, clienteNombre, ultimoMensaje, noLeidos, fecha }`. `ultimoMensaje` trae como máximo 100 caracteres (termina en `…` si se recortó) y es `null` si aún no hay mensajes; `fecha` es la del último mensaje (`null` si no hay). `noLeidos` es lo que **le falta leer a quien consulta**: al cliente, los mensajes del taller; al técnico, los de sus clientes.

`Mensaje` = `{ id, conversacionId, remitenteRol: 'CLIENTE' | 'TECNICO', texto, fecha, leido }`.

| Petición | Cuerpo / respuesta |
|----------|--------------------|
| `GET /api/chat/conversaciones` | Arreglo (no página) de `Conversacion`. **Cliente:** una sola, la suya; si no existe se crea con el técnico del taller (`404` si el taller aún no tiene técnico aprobado). **Técnico:** todas, la del mensaje más reciente primero y las que no tienen mensajes al final |
| `POST /api/chat/conversaciones` (técnico) | `{ clienteId }` → `200` `Conversacion`. Si ya existía, devuelve la misma. `404` si el cliente no existe |
| `GET /api/chat/conversaciones/{id}/mensajes?page&size` | `Page<Mensaje>`, **del más reciente al más antiguo** (el frontend los invierte para mostrarlos). `size` por defecto 20, máximo 100 |
| `POST /api/chat/conversaciones/{id}/mensajes` | `{ texto }` (obligatorio, máx. 2000 caracteres; se recortan los espacios) → `201` `Mensaje` |
| `PATCH /api/chat/conversaciones/{id}/leido` | `204`. Marca como leídos los mensajes que escribió la otra persona |

- Hay **una conversación por cliente** (D-11) y no usa WebSocket: el frontend consulta cada pocos segundos (por ejemplo 5–10 s) los mensajes de la conversación abierta y la lista de conversaciones.
- Un cliente que pide una conversación que no es suya recibe `404`; el técnico puede abrir cualquiera.
- Cada mensaje avisa a la otra persona con una notificación `MENSAJE_NUEVO` (enlace `/taller/chat` o `/cliente/chat`), pero solo si esa persona no tenía ya mensajes tuyos sin leer: escribir cinco mensajes seguidos genera un solo aviso.
- Contador de mensajes del cliente para el menú: suma de `noLeidos` de `GET /api/chat/conversaciones`.

### Estadísticas (solo técnico)

Los días se cuentan en la zona horaria del taller (`America/Bogota`). `SEMANA` es de lunes a domingo de la semana actual; `MES`, del día 1 al último día del mes actual. Las listas por día traen **todos** los días del periodo, con ceros donde no pasó nada. El dinero y las horas son números decimales.

| Petición | Respuesta |
|----------|-----------|
| `GET /api/estadisticas/resumen` | `{ ordenesEnProceso, ordenesNoIniciadas, entregasHoy, alertasStock, satisfaccionPromedio, totalResenas, domiciliosPendientes, cotizacionesPorRevisar, mensajesSinLeer }`. `satisfaccionPromedio` es `null` sin reseñas |
| `GET /api/estadisticas/carga-trabajo?periodo` | `{ periodo, desde, hasta, dias: [{ fecha, ingresadas, entregadas, horasProgramadas }], totalIngresadas, totalEntregadas, totalHorasProgramadas }` |
| `GET /api/estadisticas/proyectos` | `{ noIniciadas, enProceso, terminadas, canceladas, total, porEstado: { RECIBIDO: n, ... } }`. `porEstado` trae los 7 estados |
| `GET /api/estadisticas/satisfaccion` | `{ promedio, total, distribucion: [{ calificacion: 1, cantidad }, ... hasta 5] }`. `promedio` con un decimal o `null`; la distribución siempre trae las 5 calificaciones |
| `GET /api/estadisticas/finanzas?periodo` | `{ periodo, desde, hasta, dias: [{ fecha, ingresos, gastos }], totalIngresos, totalGastos, balance }` |

Qué significa cada cifra:
- **En proceso / no iniciadas:** órdenes por el grupo de su estado (`NO_INICIADA` = `RECIBIDO`; `EN_PROCESO` = `EN_DIAGNOSTICO`, `ESPERANDO_APROBACION`, `EN_REPARACION`). Las terminadas y canceladas no cuentan en el resumen.
- **Entregas de hoy:** órdenes activas cuya `fechaEntregaEstimada` cae hoy.
- **Ingresadas / entregadas:** órdenes cuya `fechaIngreso` o `fechaEntrega` cae ese día.
- **Horas programadas:** suma de las horas estimadas de las órdenes activas (`RECIBIDO` a `EN_REPARACION`) cuya fecha de entrega estimada cae ese día.
- **Ingresos:** abonos registrados (`Pago`). **Gastos:** compras de materiales. **Balance:** ingresos − gastos (puede ser negativo).
- **Alertas de stock:** materiales activos con `stock ≤ stockMinimo`. **Domicilios pendientes:** solicitudes en `PENDIENTE`. **Cotizaciones por revisar:** las que están en `PENDIENTE_REVISION`.

---

## Recuperación de contraseña y fotos (RF-004, RF-006)

### Recuperar la contraseña (tres pasos, endpoints públicos)

| Petición | Cuerpo / respuesta |
|----------|--------------------|
| `POST /api/auth/recuperar-password` | `{ email }` → siempre `200` `{ mensaje }`, exista o no el correo. Si la cuenta existe y está activa, le llega un correo con un código de 6 dígitos |
| `POST /api/auth/verificar-codigo` | `{ email, codigo }` (código de 6 dígitos) → `200` `{ tokenTemporal }`. `400` si el código es incorrecto, venció o ya no sirve |
| `POST /api/auth/restablecer-password` | `{ tokenTemporal, nuevaPassword }` → `204`. La contraseña sigue las mismas reglas del registro (8 a 64 caracteres, una mayúscula y un número). `400` si el permiso venció o ya se usó |

- El código **vence a los 15 minutos** y se guarda cifrado. Pedir otro código anula el anterior; no se envía más de uno por minuto (si se pide antes, la respuesta es la misma `200` pero no sale otro correo).
- Con **5 códigos incorrectos** seguidos el código deja de servir y hay que pedir uno nuevo. Todos los errores de código dicen lo mismo, sin revelar si el correo existe.
- `tokenTemporal` dura 10 minutos, **no sirve como sesión** (no se puede usar en `Authorization`) y se gasta al cambiar la contraseña: sirve una sola vez.
- Al cambiar la contraseña también se desbloquea la cuenta si estaba bloqueada por intentos fallidos, y la persona recibe un correo avisando del cambio. No se inicia sesión sola: el frontend lleva a `/login`.
- Las cuentas que no están activas (pendientes, rechazadas, bloqueadas) no reciben código.
- **Desarrollo:** sin proveedor de correo, el correo (con el código) se escribe en la consola donde corre la API; con el perfil `dev` no hace falta configurar nada.

### Fotos de las órdenes

`Foto` = `{ id, url, momento: 'RECEPCION' | 'PROCESO' | 'ENTREGA', descripcion }`. `url` es **relativa al servidor de la API** (por ejemplo `/api/archivos/fotos/3f2a....jpg`): el frontend le antepone la dirección base de la API (`VITE_API_URL`) para el `<img src>`. Las fotos se piden sin token, para que funcionen en una etiqueta `<img>`; su nombre es un identificador aleatorio imposible de adivinar.

| Petición | Cuerpo / respuesta |
|----------|--------------------|
| `POST /api/ordenes/{id}/fotos` (técnico) | `multipart/form-data`: `archivo` (JPG o PNG, máx. 8 MB), `momento` (`RECEPCION`, `PROCESO` o `ENTREGA`), `descripcion?` (máx. 200) → `201` `Foto` |
| `GET /api/archivos/fotos/{nombre}` | La imagen. Público |
| `GET /api/ordenes/{id}` | Trae `fotos: Foto[]` |

- Una foto por petición; el frontend envía una petición por foto cuando hay varias. Una orden admite **máximo 12 fotos** (`409` si ya las tiene).
- Se comprueba que el archivo sea de verdad una imagen (`400` si no, aunque tenga extensión `.jpg`). No se aceptan otros formatos (por ejemplo `HEIC` o `WEBP`): conviene que el frontend reduzca la foto a unos 1600 px de ancho y la convierta a JPG antes de enviarla, para que suba rápido.
- Dónde se guardan los archivos (disco o base de datos) es asunto del servidor y no cambia la API (ver D-43).
