import type { ApiError, Rol } from '@/types'
import type { SeedUsuario } from '../seed'
import { adminRoutes } from './admin'
import { authRoutes } from './auth'
import { calendarioRoutes } from './calendario'
import { chatRoutes } from './chat'
import { clientesRoutes } from './clientes'
import { cotizacionesRoutes } from './cotizaciones'
import { domiciliosRoutes } from './domicilios'
import { archivosRoutes } from './archivos'
import { dispositivosRoutes } from './dispositivos'
import { estadisticasRoutes } from './estadisticas'
import { materialesRoutes } from './materiales'
import { noticiasRoutes } from './noticias'
import { notificacionesRoutes } from './notificaciones'
import { ordenesRoutes } from './ordenes'
import { seguimientoRoutes } from './seguimiento'
import { serviciosRoutes } from './servicios'
import { tallerRoutes } from './taller'
import { tiendaRoutes } from './tienda'

export interface HandlerContext {
  method: string
  path: string
  query: Record<string, string>
  pathParams: Record<string, string>
  data: unknown
  user: SeedUsuario | null
  token: string | null
  headers: Record<string, string>
}

export interface HandlerResult {
  status: number
  body: unknown
}

export type HandlerFn = (ctx: HandlerContext) => Promise<HandlerResult> | HandlerResult

export interface RouteDef {
  method: string
  path: string
  roles: Rol[] | 'PUBLIC'
  handler: HandlerFn
}

export class HttpError extends Error {
  constructor(
    public status: number,
    message: string,
    public details: string[] = [],
  ) {
    super(message)
    this.name = 'HttpError'
  }
}

export function ok(body: unknown): HandlerResult {
  return { status: 200, body }
}
export function created(body: unknown): HandlerResult {
  return { status: 201, body }
}
export function noContent(): HandlerResult {
  return { status: 204, body: null }
}

export const allRoutes: RouteDef[] = [
  ...adminRoutes,
  ...archivosRoutes,
  ...authRoutes,
  ...calendarioRoutes,
  ...chatRoutes,
  ...clientesRoutes,
  ...cotizacionesRoutes,
  ...domiciliosRoutes,
  ...dispositivosRoutes,
  ...estadisticasRoutes,
  ...materialesRoutes,
  ...noticiasRoutes,
  ...notificacionesRoutes,
  ...ordenesRoutes,
  ...seguimientoRoutes,
  ...serviciosRoutes,
  ...tallerRoutes,
  ...tiendaRoutes,
]

export type { ApiError }
