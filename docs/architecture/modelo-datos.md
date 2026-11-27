# Modelo de Datos — RepairSystem

Base de datos: **PostgreSQL**. Parte del diccionario de datos del proyecto de Base de Datos (cliente, equipo, técnico, proveedor, repuesto, orden, detalle de repuestos, pago) y lo extiende con los módulos nuevos. En el código Java las entidades llevan nombre en español (`Usuario`, `OrdenReparacion`…) y las tablas en `snake_case`.

Convenciones: `id` autoincremental (`IDENTITY`), fechas con zona horaria (`TIMESTAMPTZ`) o `DATE`, dinero como `NUMERIC(12,2)`, estados como texto restringido (enum).

## Relaciones principales

```
Usuario 1──0..1 Cliente        Usuario 1──0..1 Tecnico
Tecnico 1──N CertificadoTecnico
Cliente 1──N Dispositivo       Dispositivo 1──N OrdenReparacion
Tecnico 1──N OrdenReparacion   OrdenReparacion 1──0..1 Cotizacion
OrdenReparacion 1──N FotoOrden OrdenReparacion 1──N Pago
OrdenReparacion N──M Material (MaterialOrden)   Material 1──N CompraMaterial
Proveedor 1──N Material        ServicioCatalogo N──M Material (ServicioMaterial)
OrdenReparacion 1──N SolicitudDomicilio
OrdenReparacion 1──0..1 Resena Cliente 1──1 Conversacion 1──N Mensaje
Tecnico 1──N Noticia           Tecnico 1──N EnlaceTienda
Usuario 1──N Notificacion      Tecnico 1──1 ConfiguracionTaller
```

## Entidades

### Usuario
| Campo | Tipo | Notas |
|-------|------|-------|
| id | bigint PK | |
| nombres, apellidos | varchar(100) | |
| email | varchar(150) | único |
| passwordHash | varchar(255) | BCrypt |
| rol | enum | `CLIENTE`, `TECNICO`, `ADMIN` |
| estado | enum | `ACTIVO`, `PENDIENTE`, `RECHAZADO`, `INACTIVO`, `BLOQUEADO` |
| intentosFallidos, bloqueadoHasta, ultimoAcceso | | seguridad |
| aceptaTratamientoDatos, fechaAceptacion | boolean, timestamptz | RF-020 |
| fechaCreacion | timestamptz | |

### Cliente
`id`, `usuarioId` (FK, único), `documento` (único), `telefono`, `direccion`, `ciudad`.

### Tecnico
`id`, `usuarioId` (FK, único), `documento` (único), `telefono`, `especialidad`, `nombreTaller`, `direccionTaller`, `verificacion` (`PENDIENTE`, `APROBADO`, `RECHAZADO`), `motivoRechazo`, `verificadoPor` (FK Usuario), `fechaVerificacion`.

### CertificadoTecnico
`id`, `tecnicoId`, `nombreArchivo`, `tipoArchivo` (`PDF`, `JPG`, `PNG`), `url`, `fechaCarga`.

### ConfiguracionTaller
`id`, `tecnicoId`, `tarifaHora` (NUMERIC), `margenPorcentaje` (NUMERIC, inicial 20), `horasPorDia` (NUMERIC), `diasLaborales` (lista `LUN`…`DOM`), `horaInicio`, `horaFin`, `telefonoWhatsapp`, `garantiaDiasPorDefecto`, `mensajeriaNombre`, `mensajeriaWhatsapp`.

### Dispositivo
`id`, `clienteId`, `tipo` (`CELULAR`, `PORTATIL`, `TABLET`, `CONSOLA`, `TELEVISOR`, `CONTROL`, `OTRO`), `marca`, `modelo`, `serial` (único si existe), `descripcion`, `activo`.

### OrdenReparacion
| Campo | Tipo | Notas |
|-------|------|-------|
| id | bigint PK | |
| codigoSeguimiento | varchar(12) | único, público |
| dispositivoId, tecnicoId | FK | |
| cotizacionId | FK nullable | |
| fallaReportada | varchar(500) | |
| diagnostico | varchar(500) | nullable |
| estado | enum | ver glosario |
| prioridad | enum | `BAJA`, `NORMAL`, `ALTA`, `URGENTE` |
| horasEstimadas | numeric | |
| fechaIngreso | timestamptz | |
| fechaInicioProgramada, fechaEntregaEstimada | timestamptz | calculadas por el sistema |
| fechaEntrega | timestamptz | nullable |
| costoManoObra | numeric | |
| garantiaDias | int | |
| fechaCreacion, fechaModificacion | timestamptz | |

### FotoOrden
`id`, `ordenId`, `url`, `descripcion`, `momento` (`RECEPCION`, `PROCESO`, `ENTREGA`), `fechaCarga`.

### ServicioCatalogo
`id`, `tecnicoId`, `tipoDispositivo`, `marca`, `modelo` (nullable), `problema` (texto o `MANTENIMIENTO`), `horasEstimadas`, `activo`. Relación N:M con `Material` mediante `ServicioMaterial(servicioId, materialId, cantidad)`.

### Cotizacion
| Campo | Notas |
|-------|-------|
| id, clienteId, dispositivoId, servicioId (nullable) | |
| tipoDispositivo, marca, modelo, problema, descripcion | lo que pidió el cliente |
| costoMateriales, costoManoObra, margenPorcentaje, total | calculados |
| horasEstimadas, fechaEntregaEstimada | calculadas |
| estado | `PENDIENTE_REVISION`, `COTIZADA`, `APROBADA`, `RECHAZADA`, `VENCIDA` |
| vigenteHasta, fechaCreacion | |

Fórmula: `costoMateriales = Σ(precio × cantidad)`; `costoManoObra = horasEstimadas × tarifaHora`; `total = (costoMateriales + costoManoObra) × (1 + margenPorcentaje/100)`. Si no existe un servicio del catálogo que coincida, queda en `PENDIENTE_REVISION` para que el técnico la cotice a mano.

### Material y movimientos
- **Material:** `id`, `tecnicoId`, `proveedorId` (nullable), `nombre`, `categoria`, `unidad`, `costoUnitario`, `stock`, `stockMinimo`, `activo`.
- **CompraMaterial:** `id`, `materialId`, `cantidad`, `costoTotal`, `fecha`, `proveedorId`, `notas`. Aumenta el stock.
- **MaterialOrden:** `ordenId`, `materialId`, `cantidad`, `costoUnitario`, `fecha`. Disminuye el stock.
- **Proveedor:** `id`, `nombre`, `nit`, `telefono`, `correo`, `direccion`.

### Pago
`id`, `ordenId`, `monto`, `metodo` (`EFECTIVO`, `TRANSFERENCIA`), `fecha`, `notas`.

### SolicitudDomicilio
`id`, `ordenId` (nullable al solicitar antes de la orden), `clienteId`, `tipo` (`RECOGIDA`, `ENTREGA`), `direccion`, `barrio`, `referencias`, `ventanaHoraria`, `fechaPreferida`, `estado` (`PENDIENTE`, `CONFIRMADA`, `RECOGIDA`, `ENTREGADA`, `CANCELADA`), `whatsappUrl`, `motivoCancelacion`, `fechaCreacion`.

### Conversacion y Mensaje
- **Conversacion:** `id`, `clienteId` (único), `tecnicoId`, `ultimoMensajeFecha`.
- **Mensaje:** `id`, `conversacionId`, `remitenteRol` (`CLIENTE`, `TECNICO`), `texto`, `fecha`, `leido`.

### Noticia
`id`, `tecnicoId`, `titulo`, `texto`, `tipo` (`PROMOCION`, `NOVEDAD`, `AVISO`, `CONSEJO`; por defecto `NOVEDAD`), `enlace`, `imagenUrl`, `publicadaDesde`, `vigenteHasta`, `activa`.

### NoticiaVista (migración V7)
`usuarioId`, `noticiaId`, `fecha`. Clave primaria compuesta (`usuarioId`, `noticiaId`): una fila por cada noticia que un usuario ya vio. Una noticia es «nueva» para un cliente mientras no tenga esa fila.

### EnlaceTienda
`id`, `tecnicoId`, `marca`, `modelo` (nullable), `categoria` (`CONTROLES`, `CABLES`, `CABEZALES`, `KITS_LIMPIEZA`, `PANTALLAS`, `BATERIAS`, `OTROS`), `nombre`, `url`, `tienda`, `activo`.

### Resena
`id`, `ordenId` (único), `clienteId`, `calificacion` (1–5), `comentario`, `fecha`.

### Notificacion
`id`, `usuarioId`, `tipo`, `titulo`, `mensaje`, `enlaceInterno`, `leida`, `fecha`. **PreferenciaNotificacion:** `usuarioId`, `canal` (`APP`, `CORREO`, `TELEGRAM`), `activo`, `telegramChatId`.

### CodigoRecuperacion
`id`, `usuarioId`, `codigoHash`, `estado` (`PENDIENTE`, `USADO`, `EXPIRADO`), `fechaExpiracion`, `fechaUso`.

## Reglas de integridad
- Clave foránea con `ON DELETE RESTRICT`; no se elimina un registro con datos relacionados (se desactiva).
- `Resena.ordenId` único y solo para órdenes `ENTREGADO`.
- `Material.stock` nunca negativo; `MaterialOrden` y `CompraMaterial` actualizan el stock en la misma transacción.
- `OrdenReparacion.codigoSeguimiento` se genera aleatorio y no secuencial.

### OrdenEstadoHistorial (agregada en la migración V4)
`id`, `ordenId`, `estado`, `fecha`, `nota`, `usuarioId` (quién hizo el cambio, nullable). Una fila por cada cambio de estado de una orden; es la línea de tiempo que ve el cliente. Relación: `OrdenReparacion 1──N OrdenEstadoHistorial`.
