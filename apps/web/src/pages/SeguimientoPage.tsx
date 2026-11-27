import { useParams, Link } from 'react-router-dom'
import { ArrowLeft } from 'lucide-react'
import { Skeleton, EmptyState, Timeline, OrderStatusBadge, Card } from '@/components/ui'
import { useSeguimiento } from '@/hooks/useSeguimiento'
import { formatFecha } from '@/lib/formatters'

export function SeguimientoPage() {
  const { codigo } = useParams()
  const { data: orden, isPending, isError } = useSeguimiento(codigo || '')

  return (
    <div className="min-h-screen bg-fog py-12 px-4">
      <div className="max-w-2xl mx-auto space-y-6">
        <Link to="/" className="inline-flex items-center text-body-sm text-ash hover:text-carbon">
          <ArrowLeft size={16} className="mr-1" /> Volver al inicio
        </Link>

        <Card className="p-6 sm:p-8 bg-canvas">
          {isPending ? (
            <Skeleton className="h-64 w-full" />
          ) : isError || !orden ? (
            <EmptyState
              title="Código no encontrado"
              description="Verifica que el código de seguimiento sea correcto."
            />
          ) : (
            <>
              <div className="flex flex-col sm:flex-row justify-between items-start sm:items-center gap-4 mb-8 border-b border-concrete pb-6">
                <div>
                  <p className="text-xs font-mono text-ash mb-1">{orden.codigoSeguimiento}</p>
                  <h1 className="text-heading">
                    {orden.marca} {orden.modelo}
                  </h1>
                  <p className="text-body-sm text-ash mt-1">
                    Ingresó el {formatFecha(orden.fechaIngreso)}
                  </p>
                </div>
                <OrderStatusBadge estado={orden.estado} />
              </div>

              <div className="mb-8">
                <h2 className="text-body font-bold text-carbon mb-4">Progreso de reparación</h2>
                <div className="w-full bg-fog h-2 mb-2">
                  <div className="bg-carbon h-2" style={{ width: `${orden.progreso}%` }} />
                </div>
                <p className="text-right text-xs text-ash font-bold">{orden.progreso}%</p>
              </div>

              <div>
                <h2 className="text-body font-bold text-carbon mb-4">Línea de tiempo</h2>
                <Timeline pasos={orden.lineaTiempo} />
              </div>
            </>
          )}
        </Card>
      </div>
    </div>
  )
}
