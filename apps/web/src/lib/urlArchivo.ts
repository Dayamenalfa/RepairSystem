// Convierte una URL relativa de la API (p. ej. /api/archivos/fotos/ab12.jpg)
// en una URL absoluta usando VITE_API_URL. En dev, VITE_API_URL está vacío,
// así que devuelve la misma ruta y la resuelve el proxy de Vite.
export function urlArchivo(url: string): string {
  return `${import.meta.env.VITE_API_URL ?? ''}${url}`
}
