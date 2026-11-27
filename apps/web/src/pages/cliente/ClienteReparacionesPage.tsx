import { useState } from 'react'
import { Link } from 'react-router-dom'
import { Card, EmptyState, Skeleton, Tabs, OrderStatusBadge } from '@/components/ui'
import { useOrdenes } from '@/hooks/useOrdenes'
import { formatFecha } from '@/lib/formatters'

export function ClienteReparacionesPage() {
  const [tab, setTab] = useState<'EN_PROCESO' | 'TERMINADA'>('EN_PROCESO')
  const { data, isPending, isError } = useOrdenes({ grupo: tab })

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-heading">Mis reparaciones</h1>
        <p className="text-body-sm text-ash mt-1">
          Consulta el estado y la línea de tiempo de tus equipos.
        </p>
      </div>

      <Tabs
        tabs={[
          { id: 'EN_PROCESO', label: 'En proceso' },
          { id: 'TERMINADA', label: 'Terminadas' },
        ]}
        active={tab}
        onChange={(id) => setTab(id as 'EN_PROCESO' | 'TERMINADA')}
      />

      {isPending ? (
        <Skeleton className="h-40 w-full" />
      ) : isError ? (
        <EmptyState title="Error al cargar" description="No pudimos obtener tus reparaciones." />
      ) : !data?.content.length ? (
        <EmptyState
          title="No hay reparaciones"
          description={`No tienes órdenes en estado ${tab === 'EN_PROCESO' ? 'en proceso' : 'terminadas'}.`}
        />
      ) : (
        <div className="grid grid-cols-1 gap-4">
          {data.content.map((o) => (
            <Link to={`/cliente/reparaciones/${o.id}`} key={o.id}>
              <Card className="p-4 sm:p-6 hover:border-carbon transition-colors flex flex-col sm:flex-row gap-4 sm:items-center justify-between">
                <div className="flex-1 min-w-0">
                  <div className="flex items-center gap-3 mb-1 flex-wrap">
                    <span className="font-mono text-xs text-ash">{o.codigoSeguimiento}</span>
                    <OrderStatusBadge estado={o.estado} />
                  </div>
                  <h3 className="text-body font-bold text-carbon truncate">
                    {o.dispositivo.marca} {o.dispositivo.modelo}
                  </h3>
                  <p className="text-body-sm text-ash truncate">{o.fallaReportada}</p>
                </div>
                <div className="sm:text-right shrink-0">
                  <p className="text-xs text-ash mb-1">Entrega estimada</p>
                  <p className="text-body-sm font-bold text-carbon">
                    {formatFecha(o.fechaEntregaEstimada)}
                  </p>
                </div>
              </Card>
            </Link>
          ))}
        </div>
      )}
    </div>
  )
}
