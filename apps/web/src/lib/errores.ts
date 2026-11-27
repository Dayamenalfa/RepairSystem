import { isAxiosError } from 'axios'

// Saca el mensaje que manda la API ({ message, details }) o uno genérico.
export function mensajeError(error: unknown, porDefecto = 'Algo salió mal. Intenta de nuevo.') {
  if (isAxiosError(error)) {
    const data = error.response?.data as { message?: string; details?: string[] } | undefined
    if (data?.details?.length) return `${data.message ?? porDefecto} ${data.details.join(' ')}`
    if (data?.message) return data.message
    if (!error.response) return 'No pudimos conectar con el servidor.'
  }
  return porDefecto
}
