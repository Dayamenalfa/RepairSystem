// Reduce una foto a máximo 1600 px de ancho y la convierte a JPG antes de subirla
// (el contrato recomienda esto para que suba rápido y solo acepta JPG o PNG).
export async function reducirImagen(file: File, anchoMax = 1600): Promise<File> {
  try {
    const bitmap = await createImageBitmap(file)
    const escala = Math.min(1, anchoMax / bitmap.width)
    const canvas = document.createElement('canvas')
    canvas.width = Math.round(bitmap.width * escala)
    canvas.height = Math.round(bitmap.height * escala)
    const ctx = canvas.getContext('2d')
    if (!ctx) return file
    ctx.drawImage(bitmap, 0, 0, canvas.width, canvas.height)
    const blob = await new Promise<Blob | null>((resolve) =>
      canvas.toBlob(resolve, 'image/jpeg', 0.85),
    )
    if (!blob) return file
    const nombre = file.name.replace(/\.[^.]+$/, '') + '.jpg'
    return new File([blob], nombre, { type: 'image/jpeg' })
  } catch {
    return file
  }
}
