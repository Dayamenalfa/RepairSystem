import type { Usuario } from '@/types'
import { seedDb, type SeedDb, type SeedUsuario } from './seed'

// Copia mutable: cada vez que se reinicia el navegador, vuelve al estado inicial.
export const db: SeedDb = JSON.parse(JSON.stringify(seedDb))

// Tokens fijos para los usuarios demo (los menciona el contexto).
export const DEMO_TOKENS: Record<string, string> = {
  'cliente@demo.com': 'mock-token-cliente',
  'tecnico@demo.com': 'mock-token-tecnico',
  'admin@demo.com': 'mock-token-admin',
}

export function tokenForUsuario(u: Pick<Usuario, 'id' | 'email'>): string {
  return DEMO_TOKENS[u.email] ?? `mock-token-${u.id}`
}

export function usuarioFromToken(token: string | null): SeedUsuario | null {
  if (!token) return null
  const demoEmail = Object.keys(DEMO_TOKENS).find((email) => DEMO_TOKENS[email] === token)
  if (demoEmail) {
    return db.usuarios.find((u) => u.email === demoEmail) ?? null
  }
  const match = /^mock-token-(\d+)$/.exec(token)
  if (!match) return null
  const id = Number(match[1])
  return db.usuarios.find((u) => u.id === id) ?? null
}

export function toPublicUsuario(u: SeedUsuario): Usuario {
  return {
    id: u.id,
    nombres: u.nombres,
    apellidos: u.apellidos,
    email: u.email,
    rol: u.rol,
    estado: u.estado,
  }
}

export function nextId<T extends { id: number }>(arr: T[]): number {
  return arr.reduce((max, item) => (item.id > max ? item.id : max), 0) + 1
}
