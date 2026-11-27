import { ok, type RouteDef } from '.'

const DUMMY_SVG = `<svg xmlns="http://www.w3.org/2000/svg" width="400" height="300" viewBox="0 0 400 300"><rect width="400" height="300" fill="#F1F1F1"/><text x="50%" y="50%" dominant-baseline="middle" text-anchor="middle" font-family="sans-serif" font-size="20" fill="#6B6B6B">Foto de reparación (Mock)</text></svg>`

export const archivosRoutes: RouteDef[] = [
  {
    method: 'GET',
    path: '/archivos/fotos/:nombre',
    roles: 'PUBLIC',
    handler: () => {
      return ok(DUMMY_SVG)
    },
  },
]
