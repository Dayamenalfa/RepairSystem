import type { CategoriaTienda, TipoDispositivo, TipoNoticia } from '@/types'

export const TIPOS_DISPOSITIVO: { id: TipoDispositivo; label: string }[] = [
  { id: 'CELULAR', label: 'Celular' },
  { id: 'PORTATIL', label: 'Portátil' },
  { id: 'TABLET', label: 'Tablet' },
  { id: 'CONSOLA', label: 'Consola' },
  { id: 'TELEVISOR', label: 'Televisor' },
  { id: 'CONTROL', label: 'Control' },
  { id: 'OTRO', label: 'Otro' },
]

export const etiquetaTipo = (t: TipoDispositivo) =>
  TIPOS_DISPOSITIVO.find((x) => x.id === t)?.label ?? t

export const CATEGORIAS_TIENDA: { id: CategoriaTienda; label: string }[] = [
  { id: 'CONTROLES', label: 'Controles' },
  { id: 'CABLES', label: 'Cables' },
  { id: 'CABEZALES', label: 'Cabezales' },
  { id: 'KITS_LIMPIEZA', label: 'Kits de limpieza' },
  { id: 'PANTALLAS', label: 'Pantallas' },
  { id: 'BATERIAS', label: 'Baterías' },
  { id: 'OTROS', label: 'Otros' },
]

export const TIPOS_NOTICIA: { id: TipoNoticia; label: string }[] = [
  { id: 'PROMOCION', label: 'Promoción' },
  { id: 'NOVEDAD', label: 'Novedad' },
  { id: 'AVISO', label: 'Aviso' },
  { id: 'CONSEJO', label: 'Consejo' },
]
