import { useState } from 'react'
import { useParams, Link } from 'react-router-dom'
import { ArrowLeft } from 'lucide-react'
import { Card, Skeleton, EmptyState, Timeline, OrderStatusBadge, Button } from '@/components/ui'
import { useOrdenDetalle } from '@/hooks/useOrdenes'
import { formatCOP, formatFecha } from '@/lib/formatters'
import { urlArchivo } from '@/lib/urlArchivo'
import { ResenaModal } from '@/components/cliente/ResenaModal'
import { RespuestaOrdenModal } from '@/components/cliente/RespuestaOrdenModal'

export function ClienteReparacionDetallePage() {
  const { id } = useParams()
  const { data: orden, isPending, isError } = useOrdenDetalle(Number(id))
  const [modalResenaOpen, setModalResenaOpen] = useState(false)
  const [respuesta, setRespuesta] = useState<'APROBAR' | 'RECHAZAR' | null>(null)

  if (isPending) return <Skeleton className="h-96 w-full" />
  if (isError || !orden)
    return <EmptyState title="No encontrada" description="La orden no existe o no tienes acceso." />

  const puedeResenar = orden.estado === 'ENTREGADO' && !orden.resena
  const esperandoAprobacion = orden.estado === 'ESPERANDO_APROBACION'

  return (
    <div className="space-y-8 max-w-4xl">
      <div>
        <Link
          to="/cliente/reparaciones"
          className="inline-flex items-center text-body-sm text-ash hover:text-carbon mb-4"
        >
          <ArrowLeft size={16} className="mr-1" /> Volver a reparaciones
        </Link>
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
          <div>
            <h1 className="text-heading mb-1">
              {orden.dispositivo.marca} {orden.dispositivo.modelo}
            </h1>
            <p className="text-ash font-mono text-body-sm">{orden.codigoSeguimiento}</p>
          </div>
          <OrderStatusBadge estado={orden.estado} />
        </div>
      </div>

      {esperandoAprobacion && (
        <Card className="p-4 bg-status-warning-bg border-status-warning text-status-warning">
          <p className="font-bold mb-1">El taller está esperando tu confirmación.</p>
          <p className="text-sm">
            Revisa el costo y apruébalo o recházalo aquí, o escríbenos por el chat si tienes dudas.
          </p>
          <div className="mt-3 flex flex-wrap gap-2">
            <Button size="sm" onClick={() => setRespuesta('APROBAR')}>
              Aprobar costo
            </Button>
            <Button size="sm" variant="secondary" onClick={() => setRespuesta('RECHAZAR')}>
              Rechazar
            </Button>
          </div>
        </Card>
      )}

      <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
        <div className="md:col-span-2 space-y-6">
          <Card className="p-6">
            <h2 className="text-body font-bold text-carbon mb-4 border-b border-concrete pb-2">
              Detalles del equipo
            </h2>
            <dl className="grid grid-cols-1 sm:grid-cols-2 gap-4 text-body-sm">
              <div>
                <dt className="text-ash">Tipo</dt>
                <dd className="font-bold text-carbon">{orden.dispositivo.tipo}</dd>
              </div>
              <div>
                <dt className="text-ash">Serial</dt>
                <dd className="font-bold text-carbon font-mono">
                  {orden.dispositivo.serial || '—'}
                </dd>
              </div>
              <div className="sm:col-span-2">
                <dt className="text-ash">Falla reportada</dt>
                <dd className="text-carbon mt-1">{orden.fallaReportada}</dd>
              </div>
              {orden.diagnostico && (
                <div className="sm:col-span-2">
                  <dt className="text-ash">Diagnóstico</dt>
                  <dd className="text-carbon mt-1">{orden.diagnostico}</dd>
                </div>
              )}
            </dl>
          </Card>

          <Card className="p-6">
            <h2 className="text-body font-bold text-carbon mb-4 border-b border-concrete pb-2">
              Línea de tiempo
            </h2>
            <Timeline pasos={orden.lineaTiempo} />
          </Card>
        </div>

        <div className="space-y-6">
          <Card className="p-6">
            <h2 className="text-body font-bold text-carbon mb-4 border-b border-concrete pb-2">
              Costos y pagos
            </h2>
            <div className="space-y-2 text-body-sm mb-4">
              <div className="flex justify-between text-ash">
                <span>Mano de obra</span>
                <span>{formatCOP(orden.costoManoObra)}</span>
              </div>
              <div className="flex justify-between text-ash">
                <span>Materiales</span>
                <span>{formatCOP(orden.costoMateriales)}</span>
              </div>
              <div className="flex justify-between font-bold text-carbon pt-2 border-t border-concrete">
                <span>Total</span>
                <span>{formatCOP(orden.total)}</span>
              </div>
              <div className="flex justify-between text-status-success font-bold">
                <span>Abonado</span>
                <span>{formatCOP(orden.total - orden.saldoPendiente)}</span>
              </div>
              <div className="flex justify-between text-status-danger font-bold">
                <span>Saldo pendiente</span>
                <span>{formatCOP(orden.saldoPendiente)}</span>
              </div>
            </div>
            <h3 className="text-sm font-bold text-carbon mt-4 mb-2">Historial de abonos</h3>
            {!orden.pagos.length ? (
              <p className="text-xs text-ash">Sin abonos registrados.</p>
            ) : (
              <ul className="space-y-2">
                {orden.pagos.map((p) => (
                  <li key={p.id} className="text-xs flex justify-between text-ash">
                    <span>{formatFecha(p.fecha)}</span>
                    <span className="font-bold text-carbon">{formatCOP(p.monto)}</span>
                  </li>
                ))}
              </ul>
            )}
          </Card>

          {puedeResenar && (
            <Button className="w-full" onClick={() => setModalResenaOpen(true)}>
              Dejar una reseña
            </Button>
          )}

          {orden.resena && (
            <Card className="p-4 bg-fog border-concrete">
              <p className="text-xs font-bold text-ash mb-1">
                Tu reseña ({orden.resena.calificacion}/5)
              </p>
              <p className="text-body-sm text-carbon italic">
                "{orden.resena.comentario || 'Sin comentario'}"
              </p>
            </Card>
          )}
        </div>
      </div>

      {orden.fotos.length > 0 && (
        <section>
          <h2 className="text-heading mb-4">Fotos del equipo</h2>
          <div className="grid grid-cols-2 sm:grid-cols-4 gap-4">
            {orden.fotos.map((f) => (
              <div key={f.id} className="border border-concrete p-2">
                <img
                  src={urlArchivo(f.url)}
                  alt={f.descripcion || 'Foto'}
                  className="w-full h-32 object-cover bg-fog mb-2"
                />
                <p className="text-xs text-ash truncate">{f.momento}</p>
              </div>
            ))}
          </div>
        </section>
      )}

      <RespuestaOrdenModal
        ordenId={orden.id}
        accion={respuesta}
        onClose={() => setRespuesta(null)}
      />
      <ResenaModal
        isOpen={modalResenaOpen}
        onClose={() => setModalResenaOpen(false)}
        ordenId={orden.id}
      />
    </div>
  )
}
