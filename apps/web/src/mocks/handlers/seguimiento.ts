import { db } from '../db'
import { HttpError, ok, type RouteDef } from '.'
export const seguimientoRoutes: RouteDef[] = [
  {
    method: 'GET',
    path: '/seguimiento/:codigo',
    roles: 'PUBLIC',
    handler: (ctx) => {
      const codigo = ctx.pathParams.codigo.toUpperCase()
      const orden = db.ordenes.find((o) => o.codigoSeguimiento.toUpperCase() === codigo)
      if (!orden) throw new HttpError(404, 'No encontramos una reparación con ese código')

      return ok({
        codigoSeguimiento: orden.codigoSeguimiento,
        tipo: orden.dispositivo.tipo,
        marca: orden.dispositivo.marca,
        modelo: orden.dispositivo.modelo,
        estado: orden.estado,
        grupo: orden.grupo,
        progreso: orden.progreso,
        fechaIngreso: orden.fechaIngreso,
        fechaEntregaEstimada: orden.fechaEntregaEstimada,
        lineaTiempo: orden.lineaTiempo,
      })
    },
  },
]
