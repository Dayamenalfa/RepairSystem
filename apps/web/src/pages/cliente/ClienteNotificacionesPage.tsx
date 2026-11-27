import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { Button, Card, EmptyState, Skeleton, Pagination } from '@/components/ui'
import { useNotificaciones, useMarcarLeida, useMarcarTodasLeidas } from '@/hooks/useNotificaciones'
import { formatFechaHora } from '@/lib/formatters'

export function ClienteNotificacionesPage() {
  const [page, setPage] = useState(0)
  const { data, isPending } = useNotificaciones(page)
  const marcarLeida = useMarcarLeida()
  const marcarTodas = useMarcarTodasLeidas()
  const navigate = useNavigate()

  const handleNotiClick = (id: number, enlace?: string, leida?: boolean) => {
    if (!leida) marcarLeida.mutate(id)
    if (enlace) navigate(enlace)
  }

  return (
    <div className="space-y-6 max-w-3xl">
      <div className="flex flex-col sm:flex-row justify-between items-start sm:items-center gap-4 border-b border-concrete pb-4">
        <h1 className="text-heading">Notificaciones</h1>
        <Button
          variant="secondary"
          onClick={() => marcarTodas.mutate()}
          disabled={marcarTodas.isPending}
        >
          Marcar todas como leídas
        </Button>
      </div>

      {isPending ? (
        <Skeleton className="h-40 w-full" />
      ) : !data?.content.length ? (
        <EmptyState title="Sin notificaciones" description="Estás al día." />
      ) : (
        <div className="space-y-2">
          {data.content.map((n) => (
            <Card
              key={n.id}
              className={`p-4 cursor-pointer hover:border-carbon transition-colors ${n.leida ? 'bg-canvas opacity-70' : 'bg-fog border-l-4 border-l-carbon'}`}
              onClick={() => handleNotiClick(n.id, n.enlaceInterno, n.leida)}
            >
              <div className="flex justify-between items-start mb-1 gap-4">
                <h3 className={`text-body-sm ${n.leida ? 'font-normal' : 'font-bold'} text-carbon`}>
                  {n.titulo}
                </h3>
                <span className="text-xs text-ash whitespace-nowrap">
                  {formatFechaHora(n.fecha)}
                </span>
              </div>
              <p className="text-body-sm text-ash">{n.mensaje}</p>
            </Card>
          ))}
          <Pagination
            page={page}
            totalPages={data.totalPages}
            totalElements={data.totalElements}
            onChange={setPage}
          />
        </div>
      )}
    </div>
  )
}
