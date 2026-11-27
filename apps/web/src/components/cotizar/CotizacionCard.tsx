import { Link } from 'react-router-dom'
import { Button, Card, CotizacionStatusBadge } from '@/components/ui'
import { formatCOP, formatFecha } from '@/lib/formatters'
import type { Cotizacion } from '@/types'

interface Props {
  cotizacion: Cotizacion
  detallada?: boolean
  onAprobar?: () => void
  onRechazar?: () => void
}

// Desglose de una cotización (RF-009): materiales, mano de obra, margen, total, fecha y vigencia.
export function CotizacionCard({ cotizacion: c, detallada, onAprobar, onRechazar }: Props) {
  const conPrecio = c.estado !== 'PENDIENTE_REVISION'
  const margenValor = (c.costoMateriales + c.costoManoObra) * (c.margenPorcentaje / 100)

  return (
    <Card className="space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-2">
        <div className="min-w-0">
          <p className="text-body font-bold text-carbon">
            {c.marca} {c.modelo}
          </p>
          <p className="text-body-sm text-ash">{c.problema}</p>
        </div>
        <CotizacionStatusBadge estado={c.estado} />
      </div>

      {c.estado === 'PENDIENTE_REVISION' && (
        <p className="border border-status-warning bg-status-warning-bg p-3 text-body-sm text-status-warning">
          El taller revisará tu solicitud y te responderá con el precio. Te avisaremos en
          Notificaciones.
        </p>
      )}

      {conPrecio && (
        <dl className="space-y-1 text-body-sm">
          {detallada && (
            <>
              <div className="flex justify-between text-ash">
                <dt>Materiales</dt>
                <dd>{formatCOP(c.costoMateriales)}</dd>
              </div>
              <div className="flex justify-between text-ash">
                <dt>Mano de obra ({c.horasEstimadas} h)</dt>
                <dd>{formatCOP(c.costoManoObra)}</dd>
              </div>
              <div className="flex justify-between text-ash">
                <dt>Margen ({c.margenPorcentaje}%)</dt>
                <dd>{formatCOP(margenValor)}</dd>
              </div>
            </>
          )}
          <div className="flex justify-between border-t border-concrete pt-2 font-bold text-carbon">
            <dt>Total</dt>
            <dd>{formatCOP(c.total)}</dd>
          </div>
          <div className="flex justify-between text-ash">
            <dt>Entrega estimada</dt>
            <dd>{formatFecha(c.fechaEntregaEstimada)}</dd>
          </div>
          {c.estado === 'COTIZADA' && (
            <div className="flex justify-between text-ash">
              <dt>Válida hasta</dt>
              <dd>{formatFecha(c.vigenteHasta)}</dd>
            </div>
          )}
        </dl>
      )}

      {c.estado === 'VENCIDA' && (
        <p className="text-body-sm text-ash">
          Esta cotización venció. Pide una nueva y te la actualizamos.
        </p>
      )}

      {c.estado === 'APROBADA' && c.ordenId && (
        <Link
          to={`/cliente/reparaciones/${c.ordenId}`}
          className="inline-block text-body-sm font-bold text-accent hover:underline"
        >
          Ver mi reparación {c.codigoSeguimiento}
        </Link>
      )}

      {(c.estado === 'COTIZADA' || c.estado === 'PENDIENTE_REVISION') && (
        <div className="flex flex-wrap gap-2">
          {c.estado === 'COTIZADA' && onAprobar && (
            <Button size="sm" onClick={onAprobar}>
              Aprobar
            </Button>
          )}
          {onRechazar && (
            <Button size="sm" variant="secondary" onClick={onRechazar}>
              Rechazar
            </Button>
          )}
        </div>
      )}
    </Card>
  )
}
