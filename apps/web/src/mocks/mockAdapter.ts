import {
  AxiosError,
  type AxiosAdapter,
  type AxiosResponse,
  type InternalAxiosRequestConfig,
} from 'axios'
import { usuarioFromToken } from './db'
import { HttpError, allRoutes, type HandlerContext, type RouteDef } from './handlers'
import type { ApiError } from '@/types'

const STATUS_TEXT: Record<number, string> = {
  200: 'OK',
  201: 'Created',
  204: 'No Content',
  400: 'Bad Request',
  401: 'Unauthorized',
  403: 'Forbidden',
  404: 'Not Found',
  409: 'Conflict',
  500: 'Internal Server Error',
  501: 'Not Implemented',
}

function apiErrorBody(
  status: number,
  message: string,
  path: string,
  details: string[] = [],
): ApiError {
  return {
    status,
    error: STATUS_TEXT[status] ?? 'Error',
    message,
    details,
    timestamp: new Date().toISOString(),
    path,
  }
}

function buildResponse(
  config: InternalAxiosRequestConfig,
  status: number,
  data: unknown,
): AxiosResponse {
  const response: AxiosResponse = {
    data,
    status,
    statusText: STATUS_TEXT[status] ?? 'Unknown',
    headers: {},
    config,
  }
  // Como hace axios con un servidor real: los 4xx y 5xx se rechazan, para que
  // `isError`, los `onError` y el interceptor de 401 funcionen igual con los datos de prueba.
  if (status >= 400) {
    const message =
      (data as ApiError | null)?.message ?? `Request failed with status code ${status}`
    throw new AxiosError(
      message,
      status >= 500 ? AxiosError.ERR_BAD_RESPONSE : AxiosError.ERR_BAD_REQUEST,
      config,
      null,
      response,
    )
  }
  return response
}

function parseQuery(config: InternalAxiosRequestConfig): Record<string, string> {
  const fromParams: Record<string, string> = {}
  if (config.params && typeof config.params === 'object') {
    for (const [k, v] of Object.entries(config.params as Record<string, unknown>)) {
      if (v !== undefined && v !== null) fromParams[k] = String(v)
    }
  }
  const urlStr = config.url ?? ''
  const qIndex = urlStr.indexOf('?')
  if (qIndex >= 0) {
    const search = new URLSearchParams(urlStr.slice(qIndex + 1))
    for (const [k, v] of search.entries()) fromParams[k] = v
  }
  return fromParams
}

function extractToken(config: InternalAxiosRequestConfig): string | null {
  const headers = config.headers as unknown as {
    Authorization?: string
    get?: (name: string) => string | null | undefined
  }
  const header = headers?.Authorization ?? headers?.get?.('Authorization') ?? null
  if (typeof header !== 'string') return null
  const m = /^Bearer\s+(.+)$/i.exec(header)
  return m ? m[1].trim() : null
}

function matchRoute(
  method: string,
  path: string,
): { route: RouteDef; pathParams: Record<string, string> } | null {
  for (const route of allRoutes) {
    if (route.method !== method) continue
    const paramNames: string[] = []
    const pattern = route.path.replace(/:([A-Za-z]+)/g, (_, name: string) => {
      paramNames.push(name)
      return '([^/]+)'
    })
    const match = new RegExp(`^${pattern}$`).exec(path)
    if (!match) continue
    const pathParams: Record<string, string> = {}
    paramNames.forEach((name, i) => {
      pathParams[name] = decodeURIComponent(match[i + 1])
    })
    return { route, pathParams }
  }
  return null
}

const sleep = (ms: number) => new Promise<void>((resolve) => setTimeout(resolve, ms))

export const mockAdapter: AxiosAdapter = async (config) => {
  await sleep(300 + Math.random() * 300)

  const method = (config.method ?? 'get').toUpperCase()
  const fullUrl = config.url ?? ''
  const qIndex = fullUrl.indexOf('?')
  const path = qIndex >= 0 ? fullUrl.slice(0, qIndex) : fullUrl
  const query = parseQuery(config)
  const token = extractToken(config)
  const user = usuarioFromToken(token)

  const matched = matchRoute(method, path)
  if (!matched) {
    return buildResponse(
      config,
      501,
      apiErrorBody(501, `Handler de mock no implementado todavía: ${method} ${path}`, path, [
        'Este endpoint se implementará en un hito posterior del frontend.',
      ]),
    )
  }

  const { route, pathParams } = matched

  if (route.roles !== 'PUBLIC') {
    if (!user) {
      return buildResponse(
        config,
        401,
        apiErrorBody(401, 'No autenticado', path, ['Falta el token o es inválido.']),
      )
    }
    if (!route.roles.includes(user.rol)) {
      return buildResponse(
        config,
        403,
        apiErrorBody(403, 'Sin permiso', path, [`El rol ${user.rol} no tiene acceso.`]),
      )
    }
  }

  const ctx: HandlerContext = {
    method,
    path,
    query,
    pathParams,
    data: config.data,
    user,
    token,
    headers: (config.headers ?? {}) as Record<string, string>,
  }

  try {
    const result = await route.handler(ctx)
    return buildResponse(config, result.status, result.body)
  } catch (err) {
    if (err instanceof HttpError) {
      return buildResponse(
        config,
        err.status,
        apiErrorBody(err.status, err.message, path, err.details),
      )
    }
    console.error('[mock] error inesperado en handler', path, err)
    return buildResponse(config, 500, apiErrorBody(500, 'Error interno del mock', path))
  }
}
