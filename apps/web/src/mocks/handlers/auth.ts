import { db, nextId, tokenForUsuario, toPublicUsuario } from '../db'
import { HttpError, created, noContent, ok, type RouteDef } from '.'
import type { LoginResponse, Usuario } from '@/types'

const TOKEN_TTL_SECONDS = 60 * 60 * 8 // 8 h

// Recuperación de contraseña en 3 pasos.
const CODE_TTL_MS = 15 * 60 * 1000 // 15 min
const TEMPORAL_TOKEN_TTL_MS = 10 * 60 * 1000 // 10 min
const REQUEST_THROTTLE_MS = 60 * 1000 // 60 s
const MAX_ATTEMPTS = 5
// En mocks, este código siempre sirve para facilitar las pruebas.
const MASTER_CODE = '123456'

interface RecoverState {
  code: string
  expiresAt: number
  attempts: number
  lastRequestAt: number
}

interface TemporalToken {
  email: string
  expiresAt: number
}

const recoverStates = new Map<string, RecoverState>()
const temporalTokens = new Map<string, TemporalToken>()

function body<T>(data: unknown): T {
  if (typeof data === 'string') {
    try {
      return JSON.parse(data) as T
    } catch {
      throw new HttpError(400, 'JSON inválido')
    }
  }
  if (data && typeof data === 'object') {
    return data as T
  }
  throw new HttpError(400, 'Cuerpo de la petición vacío o inválido')
}

function formField(form: FormData, key: string, required = true): string {
  const value = form.get(key)
  if (typeof value !== 'string' || (required && value.trim() === '')) {
    if (required) throw new HttpError(400, `Falta el campo ${key}`, [`${key}: requerido`])
    return ''
  }
  return value.trim()
}

function loginResponse(usuario: Usuario): LoginResponse {
  return {
    token: tokenForUsuario(usuario),
    expiresIn: TOKEN_TTL_SECONDS,
    usuario,
  }
}

function normalizarEmail(email: string): string {
  return email.trim().toLowerCase()
}

function genCode(): string {
  return String(Math.floor(100000 + Math.random() * 900000))
}

function genToken(): string {
  const rand =
    typeof crypto !== 'undefined' && 'randomUUID' in crypto
      ? crypto.randomUUID()
      : Math.random().toString(36).slice(2) + Date.now().toString(36)
  return `tmp-${rand}`
}

// 8 a 64 caracteres, al menos una mayúscula y un número.
function passwordValida(pwd: string): boolean {
  return /^(?=.*[A-Z])(?=.*\d).{8,64}$/.test(pwd)
}

export const authRoutes: RouteDef[] = [
  {
    method: 'POST',
    path: '/auth/login',
    roles: 'PUBLIC',
    handler: (ctx) => {
      const { email, password } = body<{ email?: string; password?: string }>(ctx.data)
      if (!email || !password) {
        throw new HttpError(400, 'Datos de entrada inválidos', [
          'email y password son obligatorios',
        ])
      }
      const user = db.usuarios.find((u) => u.email.toLowerCase() === email.toLowerCase())
      if (!user || user.password !== password) {
        throw new HttpError(401, 'Credenciales inválidas')
      }
      if (user.estado === 'BLOQUEADO' || user.estado === 'INACTIVO') {
        throw new HttpError(403, 'Tu cuenta está inactiva o bloqueada')
      }
      if (user.estado === 'PENDIENTE') {
        throw new HttpError(403, 'Tu cuenta está pendiente de verificación por un administrador')
      }
      if (user.estado === 'RECHAZADO') {
        throw new HttpError(403, 'Tu registro fue rechazado')
      }
      return ok(loginResponse(toPublicUsuario(user)))
    },
  },
  {
    method: 'POST',
    path: '/auth/registro-cliente',
    roles: 'PUBLIC',
    handler: (ctx) => {
      const payload = body<{
        nombres?: string
        apellidos?: string
        documento?: string
        email?: string
        telefono?: string
        direccion?: string
        password?: string
        aceptaTratamientoDatos?: boolean
      }>(ctx.data)
      const required: (keyof typeof payload)[] = [
        'nombres',
        'apellidos',
        'documento',
        'email',
        'telefono',
        'password',
      ]
      const details = required
        .filter((k) => !payload[k] || String(payload[k]).trim() === '')
        .map((k) => `${String(k)}: requerido`)
      if (payload.aceptaTratamientoDatos !== true) {
        details.push('aceptaTratamientoDatos: debe aceptarse para continuar')
      }
      if (details.length > 0) throw new HttpError(400, 'Datos de entrada inválidos', details)
      if (db.usuarios.some((u) => u.email.toLowerCase() === payload.email!.toLowerCase())) {
        throw new HttpError(409, 'Ya existe un usuario con ese correo')
      }
      const user = {
        id: nextId(db.usuarios),
        nombres: payload.nombres!,
        apellidos: payload.apellidos!,
        email: payload.email!,
        rol: 'CLIENTE' as const,
        estado: 'ACTIVO' as const,
        password: payload.password!,
        documento: payload.documento!,
        telefono: payload.telefono!,
        direccion: payload.direccion,
      }
      db.usuarios.push(user)
      return created(loginResponse(toPublicUsuario(user)))
    },
  },
  {
    method: 'POST',
    path: '/auth/registro-tecnico',
    roles: 'PUBLIC',
    handler: (ctx) => {
      if (!(ctx.data instanceof FormData)) {
        throw new HttpError(400, 'Se esperaba multipart/form-data con el certificado')
      }
      const form = ctx.data
      const nombres = formField(form, 'nombres')
      const apellidos = formField(form, 'apellidos')
      const documento = formField(form, 'documento')
      const email = formField(form, 'email')
      const telefono = formField(form, 'telefono')
      const password = formField(form, 'password')
      const nombreTaller = formField(form, 'nombreTaller')
      const certificado = form.get('certificado')
      if (!(certificado instanceof File)) {
        throw new HttpError(400, 'Falta el archivo del certificado', ['certificado: requerido'])
      }
      if (certificado.size > 5 * 1024 * 1024) {
        throw new HttpError(400, 'El certificado supera 5 MB')
      }
      const mime = certificado.type
      const validMimes = ['application/pdf', 'image/jpeg', 'image/png']
      if (!validMimes.includes(mime)) {
        throw new HttpError(400, 'Formato de certificado no permitido (PDF/JPG/PNG)')
      }
      if (db.usuarios.some((u) => u.email.toLowerCase() === email.toLowerCase())) {
        throw new HttpError(409, 'Ya existe un usuario con ese correo')
      }
      const user = {
        id: nextId(db.usuarios),
        nombres,
        apellidos,
        email,
        rol: 'TECNICO' as const,
        estado: 'PENDIENTE' as const,
        password,
        documento,
        telefono,
        nombreTaller,
        verificacion: 'PENDIENTE' as const,
        certificadoUrl: `https://example.com/certificados/${certificado.name}`,
        fechaCarga: new Date().toISOString(),
      }
      db.usuarios.push(user)
      return created({ usuario: toPublicUsuario(user) })
    },
  },
  {
    method: 'POST',
    path: '/auth/recuperar-password',
    roles: 'PUBLIC',
    handler: (ctx) => {
      const payload = body<{ email?: string }>(ctx.data)
      if (!payload.email) throw new HttpError(400, 'Falta el correo')
      const email = normalizarEmail(payload.email)
      const now = Date.now()
      const prev = recoverStates.get(email)

      // Throttle de 60 s: si aún no pasó, no se emite uno nuevo pero respondemos igual.
      const shouldIssue = !prev || now - prev.lastRequestAt >= REQUEST_THROTTLE_MS
      const user = db.usuarios.find((u) => u.email.toLowerCase() === email)

      // Solo cuentas activas reciben código, pero la respuesta es la misma siempre.
      if (shouldIssue && user && user.estado === 'ACTIVO') {
        recoverStates.set(email, {
          code: genCode(),
          expiresAt: now + CODE_TTL_MS,
          attempts: 0,
          lastRequestAt: now,
        })
      }

      return ok({ mensaje: 'Si el correo está registrado, te enviamos un código de verificación.' })
    },
  },
  {
    method: 'POST',
    path: '/auth/verificar-codigo',
    roles: 'PUBLIC',
    handler: (ctx) => {
      const payload = body<{ email?: string; codigo?: string }>(ctx.data)
      if (!payload.email || !payload.codigo) {
        throw new HttpError(400, 'Faltan email o codigo')
      }
      const email = normalizarEmail(payload.email)
      const codigo = payload.codigo.trim()
      const state = recoverStates.get(email)

      if (!state || Date.now() > state.expiresAt) {
        recoverStates.delete(email)
        throw new HttpError(400, 'Código inválido o expirado')
      }

      const valido = codigo === MASTER_CODE || codigo === state.code
      if (!valido) {
        state.attempts += 1
        if (state.attempts >= MAX_ATTEMPTS) {
          recoverStates.delete(email)
        }
        throw new HttpError(400, 'Código inválido o expirado')
      }

      // Código correcto: se consume y se emite el tokenTemporal (un solo uso).
      recoverStates.delete(email)
      const token = genToken()
      temporalTokens.set(token, {
        email,
        expiresAt: Date.now() + TEMPORAL_TOKEN_TTL_MS,
      })
      return ok({ tokenTemporal: token })
    },
  },
  {
    method: 'POST',
    path: '/auth/restablecer-password',
    roles: 'PUBLIC',
    handler: (ctx) => {
      const payload = body<{ tokenTemporal?: string; nuevaPassword?: string }>(ctx.data)
      if (!payload.tokenTemporal || !payload.nuevaPassword) {
        throw new HttpError(400, 'Faltan tokenTemporal o nuevaPassword')
      }
      if (!passwordValida(payload.nuevaPassword)) {
        throw new HttpError(400, 'Contraseña inválida', [
          'Debe tener entre 8 y 64 caracteres, al menos una mayúscula y un número',
        ])
      }
      const token = temporalTokens.get(payload.tokenTemporal)
      if (!token || Date.now() > token.expiresAt) {
        temporalTokens.delete(payload.tokenTemporal)
        throw new HttpError(400, 'El permiso venció o ya se usó')
      }
      // El token se gasta al usarse.
      temporalTokens.delete(payload.tokenTemporal)

      const user = db.usuarios.find((u) => u.email.toLowerCase() === token.email)
      if (!user) throw new HttpError(400, 'El permiso venció o ya se usó')
      user.password = payload.nuevaPassword
      // Al cambiar la contraseña se desbloquea la cuenta, si estaba bloqueada.
      if (user.estado === 'BLOQUEADO') user.estado = 'ACTIVO'

      return noContent()
    },
  },
  {
    method: 'GET',
    path: '/auth/me',
    roles: ['CLIENTE', 'TECNICO', 'ADMIN'],
    handler: (ctx) => {
      if (!ctx.user) throw new HttpError(401, 'No autenticado')
      return ok(toPublicUsuario(ctx.user))
    },
  },
  {
    method: 'POST',
    path: '/auth/logout',
    roles: ['CLIENTE', 'TECNICO', 'ADMIN'],
    handler: () => noContent(),
  },
]
