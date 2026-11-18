import { db, nextId, tokenForUsuario, toPublicUsuario } from '../db'
import { HttpError, created, noContent, ok, type RouteDef } from '.'
import type { LoginResponse, Usuario } from '@/types'

const TOKEN_TTL_SECONDS = 60 * 60 * 8 // 8 h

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

const recoverCodes = new Map<string, string>()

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
      // No se revela si existe o no.
      if (db.usuarios.some((u) => u.email.toLowerCase() === payload.email!.toLowerCase())) {
        const code = String(Math.floor(100000 + Math.random() * 900000))
        recoverCodes.set(payload.email.toLowerCase(), code)
      }
      return ok({ message: 'Si el correo existe, recibirás un código de recuperación.' })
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
      const expected = recoverCodes.get(payload.email.toLowerCase())
      if (!expected || expected !== payload.codigo.trim()) {
        throw new HttpError(400, 'Código inválido o expirado')
      }
      recoverCodes.delete(payload.email.toLowerCase())
      return ok({ tokenTemporal: `tmp-${Date.now()}-${payload.email}` })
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
      if (payload.nuevaPassword.length < 8) {
        throw new HttpError(400, 'La contraseña debe tener al menos 8 caracteres')
      }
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
