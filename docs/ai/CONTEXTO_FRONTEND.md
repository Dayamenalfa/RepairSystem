# Contexto del frontend de RepairSystem (para IA de desarrollo)

> Este archivo es **autosuficiente**: contiene todo lo que una IA necesita para programar el frontend sin romper la compatibilidad con el resto del proyecto. Se entrega junto con `contrato-api.md` y `tailwind.config.ts` (adjuntarlos siempre).

## 0. Reglas de oro (leer primero)

1. **No cambies versiones ni agregues librerías** fuera de la lista pre-aprobada (sección 3). Si crees que hace falta algo, **detente y pregunta**.
2. **No inventes rutas de la API.** El único contrato válido es `contrato-api.md`. Si falta algo, pregunta.
3. **Solo se usan los tokens de diseño** de `tailwind.config.ts`. Prohibido hex directo, `shadow-*`, `rounded-lg` y clases de colores que no existan.
4. **Todo el texto de la interfaz va en español (Colombia).**
5. Trabaja **un hito a la vez**. En cada hito entrega los archivos completos con su ruta, los comandos a ejecutar y lo que debe verse. No avances hasta que el usuario confirme.
6. En los **puntos de revisión (🔔)** detente y pide al usuario que envíe el reporte a Claude (sección 10). No continúes hasta recibir "REVISADO".
7. Antes de dar un hito por terminado deben pasar `npm run lint`, `npm run typecheck` y `npm run build`.

## 1. El proyecto

RepairSystem es una aplicación web para **un solo taller independiente** de reparación de dispositivos electrónicos. Hay **un solo login** y tres roles:

- **CLIENTE:** ve sus reparaciones (en proceso, terminadas), gestiona sus dispositivos, cotiza, solicita recogida/entrega a domicilio (genera un enlace `wa.me` de WhatsApp), chatea con el técnico, ve la tienda (lista de enlaces externos por marca), deja reseñas tras la entrega y ve las promociones del técnico.
- **TECNICO:** gestiona órdenes de reparación y su progreso, calendario por prioridad, chat por cliente, noticias/promociones, inventario de materiales y gastos por proyecto, catálogo de servicios y precios, estadísticas y domicilios. Se registra subiendo un certificado.
- **ADMIN:** verifica (aprueba/rechaza) los certificados de los técnicos.

El **backend** es Spring Boot + PostgreSQL (lo hace otra parte del equipo). El frontend se construye **primero contra datos de prueba (mocks)** que respetan el contrato. **No toques `apps/api`.**

## 2. Repositorio y qué existe ya

Monorepo. Trabaja solo en `apps/web/`. **Estado actual (noviembre 2026): los hitos H0–H9 están hechos.** Estructura vigente de `apps/web/src/` (no recrear nada de esto; solo modificar lo necesario):

```
src/
├── main.tsx · App.tsx                 (todas las rutas por rol; "*" → NotFoundPage)
├── lib/                               (http.ts, cn.ts, formatters, catalogos.ts, schemas de Zod en lib/schemas/)
├── types/index.ts                     (tipos del contrato; espejo exacto de los DTO del backend)
├── contexts/AuthContext.tsx           (sesión, homeRouteForRole)
├── services/                          (un archivo por módulo: ordenes, cotizaciones, materiales, servicios, noticias, tienda, domicilios, chat, estadisticas…)
├── hooks/                             (TanStack Query v5: useOrdenes, useCotizaciones, useEstadisticas…)
├── components/{ui,layout,chat,estadisticas,taller,noticias,…}
├── pages/{auth,cliente,taller,admin}  (+ HomePage, PrivacyPage, SeguimientoPage, NotFoundPage, UiKitPage)
└── mocks/{db.ts,seed.ts,mockAdapter.ts,agenda.ts,handlers/*}
```

Comandos (desde la raíz del repo): `npm run dev:web` (servidor en :5173), `npm run lint`, `npm run typecheck`, `npm run build`, `npm run format`.

## 3. Stack y compatibilidad

| Herramienta | Versión | Cuidado |
|---|---|---|
| Node.js | 24 | |
| Vite / plugin-react | 5.x / 4.x | |
| React | 18.x | No usar APIs de React 19 |
| TypeScript | 5.x estricto | No actualizar |
| **Tailwind CSS** | **3.x** | Config en `tailwind.config.ts`. **Nunca** `@theme` ni `@import "tailwindcss"` (eso es la v4) |
| React Router | 6.x | `<Routes>`, `<Route>`, `<Outlet>`, `<Navigate>`; sin data routers |
| TanStack Query | 5.x | Solo forma de objeto; `gcTime`, no `cacheTime`; `isPending` en mutaciones |
| Axios | 1.x | Instancia única en `src/lib/http.ts` |
| React Hook Form + `@hookform/resolvers` | 7.x + 5.x | |
| **Zod** | **4.x** | API de la v4: `z.email()`, `z.string().min(…)`; no copiar ejemplos de la v3 sin comprobar |
| Lucide React | instalada | Verifica que el ícono exista |

**Pre-aprobadas** (instalar desde la raíz con `npm install <paquete> -w apps/web`): `@fontsource-variable/inter`, `recharts@2`, `date-fns`.

**Prohibido:** `npm audit fix --force`, `--legacy-peer-deps`, subir versiones mayores, librerías de UI o de calendario, Tailwind 4, CSS-in-JS. Si `npm install` muestra un `ERESOLVE`, **detente y consulta**.

## 4. Sistema de diseño (resumen; el detalle está en `tailwind.config.ts`)

Estilo austero blanco/carbón: esquinas rectas, sin sombras, sin degradados, tipografía Inter.

| Clase | Uso |
|---|---|
| `bg-canvas` / `bg-carbon` / `bg-fog` | Fondo blanco / franja oscura / franja gris clara |
| `text-carbon` / `text-ash` / `text-canvas` | Texto principal / secundario / sobre fondo oscuro |
| `border-concrete` | **Solo** bordes y divisores |
| `status-success|warning|danger|info` y `-bg` | Solo estados y alertas, **siempre con texto** |
| `text-display` (`text-display-sm` en móvil) | Un solo título grande por página pública (60px, peso 300) |
| `text-heading` / `text-body` / `text-body-sm` / `text-xs` | 28px bold / 18px / 16px (por defecto) / 12px |
| `py-section`, `py-hero`, `max-w-page` | Separación 56px / 100px y ancho máx. 1200px |

Foco visible monocromo ya definido en `globals.css`. Hover sin color (subrayado). Colores de estado → ver mapa en `docs/standards/FRONTEND_STANDARDS.md` (sección 4.1), resumido:
Orden: RECIBIDO neutral · EN_DIAGNOSTICO info · ESPERANDO_APROBACION warning · EN_REPARACION info · REPARADO/ENTREGADO success · CANCELADO danger. Prioridad: URGENTE danger · ALTA warning · resto neutral. Cotización: PENDIENTE_REVISION warning · COTIZADA info · APROBADA success · RECHAZADA danger · VENCIDA neutral. Domicilio: PENDIENTE warning · CONFIRMADA info · RECOGIDA/ENTREGADA success · CANCELADA danger.

**Fuente:** en el hito 0 instalar `@fontsource-variable/inter` e importarla **una vez** en `src/main.tsx` (`import '@fontsource-variable/inter'`).

## 5. Tipos TypeScript (copiar a `src/types/`; no renombrar campos)

```ts
export type Rol = 'CLIENTE' | 'TECNICO' | 'ADMIN'
export type EstadoUsuario = 'ACTIVO' | 'PENDIENTE' | 'RECHAZADO' | 'INACTIVO' | 'BLOQUEADO'
export type EstadoOrden =
  | 'RECIBIDO' | 'EN_DIAGNOSTICO' | 'ESPERANDO_APROBACION'
  | 'EN_REPARACION' | 'REPARADO' | 'ENTREGADO' | 'CANCELADO'
export type GrupoEstado = 'NO_INICIADA' | 'EN_PROCESO' | 'TERMINADA' | 'CANCELADA'
export type Prioridad = 'BAJA' | 'NORMAL' | 'ALTA' | 'URGENTE'
export type TipoDispositivo = 'CELULAR' | 'PORTATIL' | 'TABLET' | 'CONSOLA' | 'TELEVISOR' | 'CONTROL' | 'OTRO'
export type EstadoCotizacion = 'PENDIENTE_REVISION' | 'COTIZADA' | 'APROBADA' | 'RECHAZADA' | 'VENCIDA'
export type EstadoDomicilio = 'PENDIENTE' | 'CONFIRMADA' | 'RECOGIDA' | 'ENTREGADA' | 'CANCELADA'
export type Verificacion = 'PENDIENTE' | 'APROBADO' | 'RECHAZADO'
export type MetodoPago = 'EFECTIVO' | 'TRANSFERENCIA'
export type CategoriaTienda = 'CONTROLES' | 'CABLES' | 'CABEZALES' | 'KITS_LIMPIEZA' | 'PANTALLAS' | 'BATERIAS' | 'OTROS'

export interface Page<T> { content: T[]; page: number; size: number; totalElements: number; totalPages: number }
export interface ApiError { status: number; error: string; message: string; details: string[]; timestamp: string; path: string }

export interface Usuario { id: number; nombres: string; apellidos: string; email: string; rol: Rol; estado: EstadoUsuario }
export interface LoginResponse { token: string; expiresIn: number; usuario: Usuario }

export interface Dispositivo {
  id: number; clienteId: number; tipo: TipoDispositivo; marca: string; modelo: string
  serial?: string; descripcion?: string; activo: boolean
}

export interface PasoLineaTiempo { estado: EstadoOrden; fecha: string; nota?: string }
export interface Orden {
  id: number; codigoSeguimiento: string; dispositivo: Dispositivo
  clienteNombre: string; estado: EstadoOrden; grupo: GrupoEstado; prioridad: Prioridad
  fallaReportada: string; diagnostico?: string; horasEstimadas: number
  fechaIngreso: string; fechaEntregaEstimada?: string; fechaEntrega?: string
  costoManoObra: number; costoMateriales: number; total: number; saldoPendiente: number
  garantiaDias: number; progreso: number
}
export interface OrdenDetalle extends Orden {
  lineaTiempo: PasoLineaTiempo[]; materiales: MaterialUsado[]; pagos: Pago[]
  fotos: FotoOrden[]; resena?: Resena
}
// url es relativa a la API (p. ej. /api/archivos/fotos/ab12.jpg): se usa como `${import.meta.env.VITE_API_URL}${foto.url}`
export interface FotoOrden { id: number; url: string; momento: 'RECEPCION' | 'PROCESO' | 'ENTREGA'; descripcion?: string }
export interface Pago { id: number; monto: number; metodo: MetodoPago; fecha: string; notas?: string }

export interface ClienteResumen { id: number; nombres: string; apellidos: string; documento: string; telefono: string; email: string }
export interface CrearOrdenRequest {
  clienteId: number; dispositivoId: number; fallaReportada: string
  prioridad?: Prioridad; horasEstimadas?: number; garantiaDias?: number
}
export interface CambiarEstadoRequest { estado: EstadoOrden; diagnostico?: string; nota?: string }
export interface Proveedor { id: number; nombre: string; nit?: string; telefono?: string; correo?: string; direccion?: string }
export interface MaterialRequest {
  nombre: string; categoria: string; unidad?: string; costoUnitario: number
  stock?: number; stockMinimo: number; proveedorId?: number; activo?: boolean
}
export interface CompraRequest { cantidad: number; costoTotal: number; proveedorId?: number; notas?: string }
export interface UsarMaterialRequest { materialId: number; cantidad: number }
export interface PagoRequest { monto: number; metodo: MetodoPago; notas?: string }
export interface PagosOrden { pagos: Pago[]; total: number; pagado: number; saldoPendiente: number }
export interface Seguimiento {
  codigoSeguimiento: string; tipo: TipoDispositivo; marca: string; modelo: string
  estado: EstadoOrden; grupo: GrupoEstado; progreso: number
  fechaIngreso: string; fechaEntregaEstimada?: string; lineaTiempo: PasoLineaTiempo[]
}

export interface Cotizacion {
  id: number; estado: EstadoCotizacion; tipoDispositivo: TipoDispositivo; marca: string; modelo: string
  problema: string; descripcion?: string; costoMateriales: number; costoManoObra: number
  margenPorcentaje: number; total: number; horasEstimadas: number
  fechaEntregaEstimada?: string; vigenteHasta?: string
  fechaCreacion: string; clienteNombre: string; dispositivoId?: number
  ordenId?: number; codigoSeguimiento?: string   // solo si estado === 'APROBADA'
}
export interface CrearCotizacionRequest {
  dispositivoId?: number   // si se envía, tipo/marca/modelo se toman del dispositivo
  tipoDispositivo?: TipoDispositivo; marca?: string; modelo?: string
  problema: string; descripcion?: string
}
export interface AjustarCotizacionRequest { horasEstimadas?: number; costoMateriales?: number; costoManoObra?: number; margenPorcentaje?: number }
export interface RespuestaCotizacionRequest { accion: 'APROBAR' | 'RECHAZAR' }

export interface Material {
  id: number; nombre: string; categoria: string; unidad: string
  costoUnitario: number; stock: number; stockMinimo: number; activo: boolean
}
export interface MaterialUsado { materialId: number; nombre: string; cantidad: number; costoUnitario: number }
export interface CompraMaterial { id: number; materialId: number; cantidad: number; costoTotal: number; fecha: string }

export interface SolicitudDomicilio {
  id: number; ordenId?: number; codigoSeguimiento?: string; tipo: 'RECOGIDA' | 'ENTREGA'; estado: EstadoDomicilio
  direccion: string; barrio?: string; referencias?: string
  ventanaHoraria?: string; fechaPreferida?: string; whatsappUrl: string
  motivoCancelacion?: string; clienteNombre: string; clienteTelefono: string; fechaCreacion: string
}
export interface CrearDomicilioRequest {
  tipo: 'RECOGIDA' | 'ENTREGA'; ordenId?: number; direccion: string; barrio?: string
  referencias?: string; ventanaHoraria?: string; fechaPreferida?: string   // AAAA-MM-DD, no puede ser pasada
}
export interface CambiarEstadoDomicilioRequest { estado: EstadoDomicilio; motivo?: string }

export interface EventoCalendario {
  ordenId: number; codigoSeguimiento: string; titulo: string; clienteNombre: string
  inicio: string; fin: string; prioridad: Prioridad; estado: EstadoOrden
}
export interface Disponibilidad { horas: number; fechaEntregaEstimada: string }

export interface RespuestaOrdenRequest { accion: 'APROBAR' | 'RECHAZAR'; motivo?: string }
export interface AjustarCostosRequest { horasEstimadas?: number; costoManoObra?: number }   // al menos uno

export interface Conversacion { id: number; clienteId: number; clienteNombre: string; ultimoMensaje?: string; noLeidos: number; fecha?: string }
export interface Mensaje { id: number; conversacionId: number; remitenteRol: 'CLIENTE' | 'TECNICO'; texto: string; fecha: string; leido: boolean }

// Estadísticas (solo técnico)
export type PeriodoEstadistica = 'SEMANA' | 'MES'
export interface ResumenEstadisticas {
  ordenesEnProceso: number; ordenesNoIniciadas: number; entregasHoy: number; alertasStock: number
  satisfaccionPromedio: number | null; totalResenas: number
  domiciliosPendientes: number; cotizacionesPorRevisar: number; mensajesSinLeer: number
}
export interface DiaCarga { fecha: string; ingresadas: number; entregadas: number; horasProgramadas: number }
export interface CargaTrabajo {
  periodo: PeriodoEstadistica; desde: string; hasta: string; dias: DiaCarga[]
  totalIngresadas: number; totalEntregadas: number; totalHorasProgramadas: number
}
export interface ProyectosEstadistica {
  noIniciadas: number; enProceso: number; terminadas: number; canceladas: number; total: number
  porEstado: Record<EstadoOrden, number>
}
export interface Satisfaccion { promedio: number | null; total: number; distribucion: { calificacion: number; cantidad: number }[] }
export interface DiaFinanzas { fecha: string; ingresos: number; gastos: number }
export interface Finanzas {
  periodo: PeriodoEstadistica; desde: string; hasta: string; dias: DiaFinanzas[]
  totalIngresos: number; totalGastos: number; balance: number
}

export type TipoNoticia = 'PROMOCION' | 'NOVEDAD' | 'AVISO' | 'CONSEJO'
export interface Noticia {
  id: number; titulo: string; texto: string; tipo: TipoNoticia; enlace?: string; imagenUrl?: string
  publicadaDesde: string; vigenteHasta?: string; vigente: boolean   // el cliente solo recibe las vigentes
  nueva: boolean   // cliente: aún no la ha visto. Técnico: siempre false
}
export interface NoticiaRequest { titulo: string; texto: string; tipo?: TipoNoticia; enlace?: string; imagenUrl?: string; vigenteHasta?: string }
export interface EnlaceTienda { id: number; marca: string; modelo?: string; categoria: CategoriaTienda; nombre: string; url: string; tienda: string }
export interface EnlaceTiendaRequest { marca: string; modelo?: string; categoria: CategoriaTienda; nombre: string; url: string; tienda: string }
export interface MarcaTienda { marca: string; cantidad: number }
export interface Resena { id: number; ordenId: number; calificacion: number; comentario?: string; fecha: string }
export interface CrearResenaRequest { calificacion: number; comentario?: string }   // 1 a 5; comentario máx. 500
export interface ResenaTecnico extends Resena { codigoSeguimiento: string; dispositivo: string; clienteNombre: string }
export interface ResenasResponse { promedio: number | null; total: number; resenas: ResenaTecnico[] }   // promedio con 1 decimal

export type TipoNotificacion =
  | 'ORDEN_CREADA' | 'ORDEN_ESTADO' | 'ORDEN_RESPUESTA' | 'COTIZACION_REVISION' | 'COTIZACION_APROBADA'
  | 'DOMICILIO_NUEVO' | 'DOMICILIO_ESTADO' | 'RESENA_NUEVA' | 'STOCK_BAJO' | 'NOTICIA' | 'MENSAJE_NUEVO'
export interface Notificacion { id: number; tipo: TipoNotificacion; titulo: string; mensaje: string; enlaceInterno?: string; leida: boolean; fecha: string }
export type CanalNotificacion = 'APP' | 'CORREO' | 'TELEGRAM'
export interface PreferenciaNotificacion { canal: CanalNotificacion; activo: boolean; telegramChatId?: string }

export interface ConfiguracionTaller {
  tarifaHora: number | null; margenPorcentaje: number | null   // null cuando lo consulta un CLIENTE
  horasPorDia: number
  horaInicio: string; horaFin: string          // 'HH:mm'
  diasLaborales: DiaLaboral[]
  telefonoWhatsapp?: string; mensajeriaNombre?: string; mensajeriaWhatsapp?: string; garantiaDiasPorDefecto: number
}
export type DiaLaboral = 'LUN' | 'MAR' | 'MIE' | 'JUE' | 'VIE' | 'SAB' | 'DOM'
// PUT /api/taller/configuracion: mismos campos, con tarifaHora y margenPorcentaje obligatorios (number)
export interface ServicioCatalogo {
  id: number; tipoDispositivo: TipoDispositivo; marca: string; modelo?: string
  problema: string; horasEstimadas: number; activo: boolean
  materiales: { materialId: number; nombre: string; cantidad: number; costoUnitario: number }[]
  costoMateriales: number
}
export interface ServicioRequest {   // POST y PUT /api/servicios
  tipoDispositivo: TipoDispositivo; marca: string; modelo?: string; problema: string
  horasEstimadas: number; materiales?: { materialId: number; cantidad: number }[]; activo?: boolean
}
export interface OpcionesCatalogo {   // GET /api/catalogo/opciones
  tipos: TipoDispositivo[]; marcas: string[]; modelosPorMarca: Record<string, string[]>; problemas: string[]
  servicios: { id: number; tipoDispositivo: TipoDispositivo; marca: string; modelo?: string; problema: string }[]
}
export interface TecnicoPendiente { id: number; nombres: string; apellidos: string; email: string; nombreTaller: string; verificacion: Verificacion; certificadoUrl: string; fechaCarga: string }
```

**Nota:** `GET /api/dispositivos` devuelve un arreglo `Dispositivo[]` (no paginado). Un técnico lo consulta con `?clienteId=`, y busca clientes con `GET /api/clientes?q=` (`Page<ClienteResumen>`).

**Fórmula de cotización** (la calcula el backend; los mocks deben imitarla): `total = (costoMateriales + horasEstimadas × tarifaHora) × (1 + margenPorcentaje/100)`, redondeado a 2 decimales.

**Cotizaciones, resumen para los mocks** (detalle en `contrato-api.md`): `POST /api/cotizaciones` responde `COTIZADA` (con desglose, `fechaEntregaEstimada` y `vigenteHasta` a 7 días) si existe un servicio activo del catálogo con el mismo tipo, marca y problema, y si no `PENDIENTE_REVISION` con todo en 0 y sin fechas. `PATCH /api/cotizaciones/{id}/respuesta` con `APROBAR` solo vale si está `COTIZADA` y vigente (`409` si no), la pasa a `APROBADA` y responde con `ordenId` y `codigoSeguimiento`; `RECHAZAR` la pasa a `RECHAZADA`. `DELETE /api/servicios/{id}` desactiva (`204`).

**Agenda, domicilios, reseñas y aprobación (resumen para los mocks; detalle en `contrato-api.md`):**
- `GET /api/calendario?desde&hasta` (técnico) devuelve `EventoCalendario[]` (arreglo, no página). Cada orden activa con horas estimadas ocupa un tramo `inicio`→`fin`; los tramos van uno detrás de otro, primero los de mayor prioridad. `fin` es la `fechaEntregaEstimada` de la orden. `GET /api/calendario/disponibilidad?horas=` devuelve `Disponibilidad`.
- `POST /api/domicilios` (cliente) crea con estado `PENDIENTE` y `whatsappUrl` (`https://wa.me/<número>?text=...`). Entrega: exige `ordenId` con la orden en `REPARADO`. Recogida con `ordenId`: la orden debe estar `RECIBIDO`. `409` si ya hay una solicitud activa del mismo tipo para esa orden. `GET /api/domicilios` devuelve una **página** (`Page`); el cliente ve las suyas y el técnico todas, con filtro `estado`.
- `PATCH /api/domicilios/{id}/estado`: el cliente solo puede cancelar (`CANCELADA` con `motivo`, desde `PENDIENTE` o `CONFIRMADA`); el técnico avanza `PENDIENTE → CONFIRMADA → RECOGIDA` (recogidas) o `→ ENTREGADA` (entregas). Marcar `ENTREGADA` no cambia la orden.
- `POST /api/ordenes/{id}/resena` (cliente) responde `201` con la `Resena`; `409` si la orden no está `ENTREGADO` o ya tiene reseña. `GET /api/resenas` (técnico) devuelve `ResenasResponse`. El detalle de la orden trae `resena` cuando existe.
- `PATCH /api/ordenes/{id}/respuesta` (cliente, opcional en la pantalla): solo con la orden en `ESPERANDO_APROBACION`; `APROBAR` → `EN_REPARACION`, `RECHAZAR` → `CANCELADO`. `PATCH /api/ordenes/{id}/costos` (técnico): ajusta `horasEstimadas` y/o `costoManoObra`; responde el detalle.

**Noticias, tienda y notificaciones (resumen para los mocks; detalle en `contrato-api.md`):**
- `GET /api/noticias` devuelve un **arreglo** (no página): al cliente solo las vigentes (`vigente: true`), al técnico todas las no borradas. `POST` (`201`), `PUT` y `DELETE` (`204`) son del técnico. `enlace` e `imagenUrl` deben empezar por `http://` o `https://`; `vigenteHasta` debe ser futura. El técnico elige un `tipo` (`PROMOCION`, `NOVEDAD`, `AVISO` o `CONSEJO`; sin él, `NOVEDAD`). `PATCH /api/noticias/{id}/vista` y `PATCH /api/noticias/vistas` (cliente, `204`) marcan noticias como vistas; `nueva` pasa a `false`. **Imágenes:** no se suben; se toman de `public/img/noticias/<tipo en minúscula>/<n>.jpg` con `n = 1 + (id % cantidad de fotos de ese tipo)`, salvo que la noticia traiga `imagenUrl`.
- `GET /api/tienda/marcas` devuelve `MarcaTienda[]` y `GET /api/tienda/enlaces?marca&modelo&categoria&q` devuelve `EnlaceTienda[]` (arreglos). Con `modelo` salen los de ese modelo y los generales de la marca. `POST/PUT/DELETE /api/tienda/enlaces` son del técnico. Los filtros no distinguen mayúsculas.
- `GET /api/notificaciones?soloNoLeidas&page&size` devuelve una **página** de `Notificacion`. El contador de la campana es `GET /api/notificaciones?soloNoLeidas=true&size=1` → `totalElements`. `PATCH /api/notificaciones/{id}/leida` devuelve la notificación; `PATCH /api/notificaciones/leidas` responde `204`.
- `GET /api/notificaciones/preferencias` devuelve siempre 3 filas (`APP`, `CORREO`, `TELEGRAM`; solo `APP` activa por defecto). `PUT` recibe un arreglo con los canales que cambian y devuelve las 3 filas; activar `TELEGRAM` exige `telegramChatId` numérico. Hoy solo `APP` se entrega de verdad.
**Chat y estadísticas (resumen para los mocks; detalle en `contrato-api.md`):**
- `GET /api/chat/conversaciones` devuelve un **arreglo**: al cliente, solo la suya (se crea sola); al técnico, todas con la más reciente primero. El técnico puede abrir una con `POST /api/chat/conversaciones { clienteId }`. `noLeidos` es lo que le falta leer a quien consulta.
- `GET /api/chat/conversaciones/{id}/mensajes?page&size` devuelve una **página** del más reciente al más antiguo: hay que invertirla para pintar las burbujas. `POST` (`201`, `texto` máx. 2000) y `PATCH .../leido` (`204`, se llama al abrir la conversación).
- No hay WebSocket: consultar cada 5–10 s la conversación abierta y la lista (un `setInterval` o `refetchInterval` que se detiene cuando la pestaña no está visible). Los mocks pueden simular una respuesta del taller unos segundos después.
- `GET /api/estadisticas/resumen|carga-trabajo|proyectos|satisfaccion|finanzas` son del técnico. `carga-trabajo` y `finanzas` aceptan `?periodo=SEMANA|MES` y traen todos los días del periodo (con ceros). `satisfaccion.distribucion` siempre trae las 5 calificaciones.
- Nueva notificación `MENSAJE_NUEVO` (una sola mientras la otra persona no lea). `enlaceInterno`: `/taller/chat` o `/cliente/chat`.

**Recuperación de contraseña y fotos (resumen para los mocks; detalle en `contrato-api.md`):**
- `POST /api/auth/recuperar-password` → `200 { mensaje }` siempre. `POST /api/auth/verificar-codigo` → `{ tokenTemporal }` (`400` si el código es incorrecto). `POST /api/auth/restablecer-password` → `204`.
- `POST /api/ordenes/{id}/fotos` es `multipart/form-data` con los campos `archivo`, `momento` y `descripcion` (opcional), **una foto por petición**, y responde `201` con la `FotoOrden`. Solo JPG o PNG, máximo 8 MB, máximo 12 fotos por orden. Antes de subir conviene reducir la imagen (unos 1600 px de ancho) y convertirla a JPG.
- `GET /api/ordenes/{id}` trae `fotos: FotoOrden[]`. El `url` de cada foto se completa con la dirección base de la API.

- Los mocks deben generar notificaciones cuando pasa algo (cambio de estado de una orden, domicilio, noticia nueva…), con `enlaceInterno` a la pantalla correspondiente.

## 6. Mocks (datos de prueba)

`src/lib/http.ts` crea la instancia de Axios y, **si `import.meta.env.VITE_USE_MOCKS !== 'false'`**, le asigna el adaptador `mockAdapter` de `src/mocks/mockAdapter.ts`. Ese adaptador:
- Resuelve `método + ruta` contra manejadores en `src/mocks/handlers/` (uno por módulo) y una base en memoria `src/mocks/db.ts`.
- Respeta el contrato: rutas, paginación (`Page<T>`), códigos HTTP, formato `ApiError`, roles (lee el token falso para saber quién llama: `mock-token-cliente`, `mock-token-tecnico`, `mock-token-admin`).
- Simula latencia de 300–600 ms.
- Usuarios de prueba: `cliente@demo.com`, `tecnico@demo.com`, `admin@demo.com`, contraseña `Demo1234`.
- Datos realistas en español: nombres colombianos, direcciones de Valledupar, precios en COP, 8–12 órdenes en distintos estados, 3 dispositivos por cliente, materiales con alguno bajo el stock mínimo, conversaciones, noticias, enlaces de tienda por marca (Sony, Samsung, Apple, Xiaomi, Nintendo…).

Al conectar el backend se define `VITE_USE_MOCKS=false` en `apps/web/.env.local` y no cambia ninguna pantalla.

## 7. Pantallas (qué debe tener cada una)

Toda lista maneja **carga** (skeleton), **vacío** (`EmptyState`) y **error**. Toda página es responsiva (móvil y escritorio).

**Públicas**
- `/` Inicio: título `text-display`, propuesta de valor, botones "Iniciar sesión" y "Registrarme", enlace "Consultar mi reparación" (código de seguimiento).
- `/login`: correo y contraseña; redirige según el rol. Enlaces a registro y a recuperar contraseña.
- `/registro` (cliente): nombres, apellidos, documento, correo, teléfono, dirección, contraseña, casilla de **tratamiento de datos** obligatoria.
- `/registro-tecnico`: lo anterior + nombre del taller + `FileUpload` del certificado (PDF/JPG/PNG, máx. 5 MB). Mensaje final: "Tu cuenta será revisada por nuestro equipo".
- `/recuperar-password`: 3 pasos (correo → código de 6 dígitos → nueva contraseña). Paso 1: `POST /api/auth/recuperar-password` responde siempre igual (mostrar "Si el correo está registrado, te enviamos un código" y pasar al paso 2; sin reenviar antes de 60 s). Paso 2: `POST /api/auth/verificar-codigo` devuelve `{ tokenTemporal }`; el código vence a los 15 minutos y tras 5 errores hay que pedir otro. Paso 3: `POST /api/auth/restablecer-password` con ese token (vale 10 minutos) y la nueva contraseña (mismas reglas que el registro); responde `204` y se lleva a `/login` con un aviso de éxito. En los mocks, el código válido puede ser siempre `123456`.
- `/seguimiento/:codigo`: estado y `Timeline` de la orden, sin datos personales.
- `/privacidad`: política de tratamiento de datos (texto de ejemplo).

**Cliente**
- `/cliente/inicio`: saludo, tarjetas de noticias/promociones del técnico (`GET /api/noticias`; cada una con su imagen según el `tipo`; las que tienen `nueva: true` se resaltan con borde de acento y la etiqueta «Nueva» hasta que el cliente las abre; botón «Marcar todas como vistas»), resumen de reparaciones en proceso y accesos rápidos.
- `/cliente/reparaciones`: `Tabs` En proceso / Terminadas; tarjeta o fila con dispositivo, estado (`OrderStatusBadge`), progreso y fecha estimada.
- `/cliente/reparaciones/:id`: `Timeline`, datos del dispositivo, costos, abonos y saldo, fotos, garantía; botón "Dejar reseña" (`Rating` + comentario) **solo si `ENTREGADO` y sin reseña**; si la orden está `ESPERANDO_APROBACION` mostrar un aviso ("El taller espera tu confirmación; escríbenos por el chat"). La cotización se aprueba o rechaza en `/cliente/cotizar`. **Opcional:** con la orden en `ESPERANDO_APROBACION` se pueden mostrar los botones "Aprobar" / "Rechazar" (con motivo opcional) que llaman a `PATCH /api/ordenes/{id}/respuesta`; el aviso del chat se mantiene.
- `/cliente/dispositivos`: lista, crear, editar y desactivar (modal).
- `/cliente/cotizar`: formulario paso a paso (dispositivo propio o nuevo → marca → modelo → problema o mantenimiento → descripción). Resultado: desglose (materiales, mano de obra, margen, total, fecha estimada, vigencia) y botones "Aprobar" / "Rechazar". Si queda `PENDIENTE_REVISION`, mensaje de espera. Debajo, la lista de "Mis cotizaciones" (`GET /api/cotizaciones`) con `CotizacionStatusBadge`; una `COTIZADA` permite aprobar o rechazar, y una `APROBADA` enlaza a la reparación (`ordenId`). Las opciones del formulario salen de `GET /api/catalogo/opciones`; si el cliente no encuentra su marca, modelo o problema, permitir escribirlo libremente.
- `/cliente/domicilio`: lista de solicitudes y formulario (tipo recogida/entrega, orden, dirección, barrio, referencias, ventana horaria). Al crear, mostrar el botón "Enviar por WhatsApp" que abre `whatsappUrl` en pestaña nueva. Botón "Cancelar" con motivo (obligatorio) solo mientras esté `PENDIENTE` o `CONFIRMADA`. En el formulario, "Entrega" solo se ofrece para órdenes `REPARADO` y "Recogida" para órdenes `RECIBIDO` o sin orden.
- `/cliente/tienda`: una sección por marca (acordeón o pestañas), filtros por modelo y categoría, buscador; cada enlace se abre en pestaña nueva con `rel="noopener noreferrer"`.
- `/cliente/chat`: conversación única con el técnico (burbujas con hora, campo de envío, no leídos).
- `/cliente/notificaciones` (lista paginada, marcar una o todas como leídas; clic abre `enlaceInterno`), `/cliente/perfil` (datos y preferencias de canales: tres interruptores `APP`, `CORREO` y `TELEGRAM` con campo de ID de chat; aclarar que hoy solo la app envía avisos). La campana de la cabecera usa el contador de no leídas.

**Técnico**
- `/taller/inicio`: `StatCard` (órdenes en proceso, entregas de hoy, alertas de stock, satisfacción; salen de `GET /api/estadisticas/resumen`, que también trae domicilios pendientes, cotizaciones por revisar y mensajes sin leer) y lista de próximas entregas por prioridad.
- `/taller/reparaciones`: tabla filtrable (grupo, estado, prioridad, cliente) con progreso; botón "Registrar recepción" (modal: cliente, dispositivo, falla, prioridad, fotos).
- `/taller/reparaciones/:id`: cambio de estado (solo transiciones válidas), prioridad, diagnóstico, **materiales usados** (agregar y ver costo), fotos, abonos, `Timeline`.
- `/taller/calendario`: vista de semana (y mes) construida con CSS Grid con los `EventoCalendario` (cada trabajo de `inicio` a `fin`, un trabajo largo cruza varios días), `PriorityBadge`; clic abre la orden. Pide los datos con `desde` y `hasta` de la semana o mes visible.
- `/taller/chat`: lista de clientes (con no leídos) + conversación seleccionada; botón "Avisar por WhatsApp" (`wa.me`).
- `/taller/noticias`: crear, editar y eliminar noticias/promociones (título, texto, tipo, enlace opcional, vigencia). El técnico elige el **tipo** con un selector y la imagen sale sola de la carpeta de ese tipo; no hay subida de imágenes. Muestra todas, con una etiqueta "Vencida" cuando `vigente` es `false`; no se puede poner una vigencia en el pasado.
- `/taller/materiales`: inventario (stock, mínimo, `StockBadge`), registrar compra (cantidad y costo), alertas destacadas arriba.
- `/taller/servicios` y `/taller/configuracion`: catálogo de servicios (horas y materiales); tarifa por hora, margen %, horas por día, horario, contacto de la mensajería.
- `/taller/domicilios`: solicitudes (filtro por estado) con las acciones válidas según el tipo: Confirmar → Marcar recogida (o entregada). El técnico no cancela.
- `/taller/estadisticas`: carga de trabajo (semana/mes), proyectos (en proceso / terminados / no iniciados), satisfacción (promedio y distribución), ingresos y gastos, materiales por agotarse. Gráficas con `recharts` o barras CSS.
- `/taller/resenas`, `/taller/notificaciones`.

**Admin**
- `/admin/tecnicos`: tabla de técnicos con verificación `PENDIENTE`; ver certificado y Aprobar / Rechazar (con motivo).

## 8. Navegación

Menú lateral (`AppShell`) distinto por rol, con cabecera (nombre, campana de notificaciones con contador, cerrar sesión). Móvil: menú colapsable. `RequireRole` protege cada área. Tras iniciar sesión: `CLIENTE` → `/cliente/inicio`, `TECNICO` → `/taller/inicio`, `ADMIN` → `/admin/tecnicos`. El token se guarda en `localStorage` y se envía en `Authorization: Bearer`; un `401` cierra la sesión. Si la API responde `429` (demasiados intentos en login o seguimiento), se muestra el `message` del error y no se reintenta sola.

## 9. Hitos y puntos de revisión

| Hito | Contenido | Revisión |
|---|---|---|
| **H0** | Instalar `@fontsource-variable/inter`, `recharts@2`, `date-fns`; importar la fuente; confirmar que `HomePage` se ve con los tokens | |
| **H1** | Tipos completos, `http.ts` con adaptador de mocks, `AuthContext`, `RequireRole`, esqueleto del enrutador por rol | |
| **H2** | Kit UI completo (sección 4 de FRONTEND_STANDARDS) con una página temporal `/ui` que muestre todos los componentes | 🔔 **REVISIÓN 1** |
| **H3** | Layouts (público y `AppShell` por rol), login, registro de cliente y de técnico, recuperar contraseña, `/privacidad` | 🔔 **REVISIÓN 2** |
| **H4** | Área cliente I: inicio, reparaciones y detalle, dispositivos, notificaciones, seguimiento público | |
| **H5** | Área cliente II: cotizar, domicilio, tienda, reseña, chat | 🔔 **REVISIÓN 3** |
| **H6** | Técnico I: inicio, reparaciones y detalle (materiales, pagos), calendario | |
| **H7** | Técnico II: materiales, servicios y configuración, noticias, domicilios, chat | 🔔 **REVISIÓN 4** |
| **H8** | Técnico III: estadísticas, reseñas, admin de certificados | |
| **H9** | Pulido: responsive, accesibilidad, estados de carga/vacío/error, textos, limpieza de `console.log`, README del frontend | 🔔 **REVISIÓN 5 (final)** |

**Estado:** H0–H9 terminados y fusionados en `develop` (H9 = auditoría de accesibilidad con axe-core en 0 violaciones, página 404 propia, comparación de rutas/tipos/enums contra el backend sin diferencias). Lo único pendiente es **probar contra el backend real** (`VITE_USE_MOCKS=false`) y los ajustes que salgan de esa prueba.

Al terminar cada hito: commit con formato `tipo(alcance): descripción` en una rama `feature/frontend-hN-nombre`.

## 10. Reporte de revisión (lo que la IA debe pedir al usuario en cada 🔔)

La IA debe mostrar este bloque, completado, y pedir al usuario que lo envíe a Claude junto con lo indicado:

```
🔔 PUNTO DE REVISIÓN <n> — Envíale esto a Claude
Hitos completados: H_
Rama: feature/frontend-h_-...
Archivos creados o modificados (lista con rutas):
- ...
Dependencias instaladas (si hubo): ...
Desviaciones del contrato o de los estándares (si hubo) y por qué: ...
Dudas abiertas: ...

El usuario debe adjuntar:
1. La salida completa de: npm run lint · npm run typecheck · npm run build
2. La salida de: git status --short
3. Capturas de las pantallas nuevas (escritorio y móvil)
4. El contenido de los archivos que Claude pida revisar
```

La IA **no continúa** hasta que el usuario escriba "REVISADO" (con las correcciones de Claude, si las hay).

## 11. Definición de terminado (por hito)

- `npm run lint`, `npm run typecheck` y `npm run build` pasan sin errores.
- Solo tokens de diseño; textos en español; sin `any`; sin `console.log`.
- Cada lista tiene estados de carga, vacío y error.
- Se respeta el contrato de la API y los tipos de la sección 5.
- La pantalla se ve bien en 375px y en 1280px.
- El commit sigue el formato convencional.

## 12. Lecciones de las revisiones (aplicar en todas las pantallas nuevas)

Salieron de la REVISIÓN 2 (H3) y deben repetirse en cada hito, sin que Claude tenga que volver a pedirlas:

- **Autocompletado:** cada campo lleva su atributo `autoComplete` correcto (`email`, `current-password`, `new-password`, `given-name`, `family-name`, `tel`, `street-address`, `one-time-code` para el código de 6 dígitos…).
- **Móvil (375 px):** nada de `whitespace-nowrap` ni anchos fijos que desborden; los textos largos hacen salto de línea y las tablas se convierten en tarjetas o tienen desplazamiento horizontal controlado.
- **Placeholders:** deben ser texto de ayuda («Tu contraseña», «nombre@correo.com»), nunca puntos (`••••`) que parezcan algo ya escrito.
- **Enlaces a `/privacidad`:** abren sin hacer perder lo que la persona ya escribió en el formulario.
- **Mensajes de error:** se muestran en español y tal como llegan en `message` y `details` del `ApiError`.
- **Fotos:** el `url` de cada foto es relativo a la API; se usa como `${import.meta.env.VITE_API_URL ?? ''}${foto.url}`.

## 13. Estado final y guía para continuar (H9)

**Pantallas por rol (rutas en `App.tsx`)**
- Público: `/`, `/login`, `/registro`, `/registro-tecnico`, `/recuperar-password`, `/privacidad`, `/seguimiento/:codigo`, `*` (404).
- Cliente (`/cliente/…`): inicio, reparaciones (+detalle), dispositivos, cotizar, domicilio, tienda, chat, notificaciones, perfil.
- Técnico (`/taller/…`): inicio, reparaciones (+detalle), calendario, chat, noticias, materiales, servicios, cotizaciones, tienda, configuración, domicilios, estadísticas, reseñas, notificaciones.
- Admin: `/admin/tecnicos` (aprobar/rechazar técnicos pendientes).

**Mocks.** Los usuarios de demostración (`cliente@demo.com`, `tecnico@demo.com`, `admin@demo.com`, `maria@example.com`, `nuevo.tecnico@example.com` pendiente de aprobación; contraseña `Demo1234`) existen **solo** en los mocks. Con el backend real el admin sale de `ADMIN_EMAIL`/`ADMIN_PASSWORD` y los técnicos nuevos necesitan aprobación del admin. Para agregar un endpoint al mock: crear/editar un archivo en `mocks/handlers/` con `RouteDef {method, path, roles, handler}`, usar `ok/created/noContent/HttpError` y registrarlo en `handlers/index.ts` (`allRoutes`). La base en memoria se reinicia al recargar la página.

**Convenciones que ya se aplican (mantenerlas)**
- Alias `@/`; solo tokens Tailwind (`bg-canvas`, `bg-fog`, `text-carbon`, `text-ash`, `border-concrete`, `accent`); estilo austero (sin esquinas redondeadas ni sombras). Tamaños de fuente permitidos: `xs, body-sm, body, heading, display-sm, display`.
- TanStack Query v5 en forma de objeto (`isPending`, `placeholderData: keepPreviousData`). Una sola instancia de Axios (`lib/http.ts`).
- Formularios con React Hook Form + Zod 4; los números se escriben como texto (helper `numeroTexto`) y se convierten al enviar. Siempre dar `defaultValues` si se usa `watch` antes del `reset`.
- `cn()` no incluye tailwind-merge: para sobrescribir una clase usar el modificador `!`.
- Dos botones `type="button"` y `type="submit"` en la misma posición necesitan `key` distinta (si no React reutiliza el nodo y se envía el formulario antes de tiempo).
- Gráficas (recharts): paleta de 2 series teal `#0d9488` + naranja `#C2410C` (validada con CVD), barras delgadas, leyenda y tooltip, botón «Ver como tabla», sin doble eje, `isAnimationActive={false}`.

**Accesibilidad (aplicar siempre)**
- Cada página va dentro de un único `<main>` (lo pone `PublicLayout` o `AppShell`; las páginas no deben crear otro).
- Los `<nav>` llevan `aria-label`. Un enlace con texto visible no debe tener un `aria-label` que no lo contenga (la campana de notificaciones incluye el contador: «Notificaciones, 3 sin leer»).
- Los títulos no saltan niveles: tras el `<h1>` van `<h2>` (títulos de tarjeta y `EmptyState`). El título de `Alert` es un `<p>` en negrita.
- `ProgressBar` siempre con nombre accesible (prop `label`). No usar `opacity-*` sobre texto gris (contraste mínimo 4.5:1).

**Cómo probar antes de entregar**
`npm run lint` · `npm run typecheck` · `npm run build` y, con el servidor de desarrollo, revisar a 375 px y 1280 px sin desbordes. Auditoría opcional: ejecutar axe-core (`@axe-core/playwright` o el script de axe) sobre cada ruta; el objetivo es 0 violaciones.

**Pendiente / ideas**
Probar con el backend real (`VITE_USE_MOCKS=false`, `VITE_API_URL` apuntando a la API) y corregir lo que difiera; pruebas automáticas del frontend; correos con Brevo; monitor de disponibilidad (UptimeRobot) el día de la presentación.
