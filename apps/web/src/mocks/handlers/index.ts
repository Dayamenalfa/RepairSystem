import type { ApiError, Rol } from '@/types'
import type { SeedUsuario } from '../seed'
import { authRoutes } from './auth'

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

// Añade aquí los `...Routes` de cada módulo cuando llegue su hito.
export const allRoutes: RouteDef[] = [...authRoutes]

// Para no importar `ApiError` sin usarlo en este archivo, expórtalo por conveniencia:
export type { ApiError }
