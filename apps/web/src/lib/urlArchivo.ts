// Placeholder para las fotos de ejemplo cuando se usan los datos de prueba:
// el servidor falso no sirve imágenes reales.
const FOTO_DE_PRUEBA = `data:image/svg+xml;utf8,${encodeURIComponent(
  '<svg xmlns="http://www.w3.org/2000/svg" width="400" height="300" viewBox="0 0 400 300"><rect width="400" height="300" fill="#F1F1F1"/><text x="50%" y="50%" dominant-baseline="middle" text-anchor="middle" font-family="sans-serif" font-size="18" fill="#6B6B6B">Foto de ejemplo</text></svg>',
)}`

// Convierte una URL relativa de la API (p. ej. /api/archivos/fotos/ab12.jpg)
// en una URL absoluta usando VITE_API_URL. En dev, VITE_API_URL está vacío,
// así que devuelve la misma ruta y la resuelve el proxy de Vite.
export function urlArchivo(url: string): string {
  if (/^(data:|blob:|https?:)/.test(url)) return url
  if (import.meta.env.VITE_USE_MOCKS !== 'false' && url.startsWith('/api/archivos/')) {
    return FOTO_DE_PRUEBA
  }
  return `${import.meta.env.VITE_API_URL ?? ''}${url}`
}
