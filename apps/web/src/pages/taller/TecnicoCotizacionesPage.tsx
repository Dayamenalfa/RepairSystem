import { useState } from 'react'
import { Link } from 'react-router-dom'
import {
  Button,
  Card,
  CotizacionStatusBadge,
  EmptyState,
  Pagination,
  Skeleton,
  Tabs,
} from '@/components/ui'
import { AjusteCotizacionModal } from '@/components/taller/AjusteCotizacionModal'
import { useCotizaciones } from '@/hooks/useCotizaciones'
import { formatCOP, formatFecha } from '@/lib/formatters'
import type { Cotizacion, EstadoCotizacion } from '@/types'

const PESTANAS: { id: EstadoCotizacion; label: string }[] = [
  { id: 'PENDIENTE_REVISION', label: 'Por revisar' },
  { id: 'COTIZADA', label: 'Cotizadas' },
  { id: 'VENCIDA', label: 'Vencidas' },
  { id: 'APROBADA', label: 'Aprobadas' },
  { id: 'RECHAZADA', label: 'Rechazadas' },
]

export function TecnicoCotizacionesPage() {
  const [estado, setEstado] = useState<EstadoCotizacion>('PENDIENTE_REVISION')
  const [pagina, setPagina] = useState(0)
  const { data, isPending, isError } = useCotizaciones(pagina, 10, estado)
  const [ajustar, setAjustar] = useState<Cotizacion | null>(null)

  return (
    <div className="max-w-4xl space-y-6">
      <div>
        <h1 className="text-heading">Cotizaciones</h1>
        <p className="mt-1 text-body-sm text-ash">
          Las que no están en el catálogo llegan aquí para que les pongas precio.
        </p>
      </div>

      <Tabs
        tabs={PESTANAS}
        active={estado}
        onChange={(id) => {
          setEstado(id)
          setPagina(0)
        }}
      />

      {isPending ? (
        <Skeleton className="h-40 w-full" />
      ) : isError ? (
        <EmptyState title="Error al cargar" description="No pudimos obtener las cotizaciones." />
      ) : !data.content.length ? (
        <EmptyState title="Nada por aquí" description="No hay cotizaciones en este estado." />
      ) : (
        <>
          <ul className="space-y-4">
            {data.content.map((c) => (
              <li key={c.id}>
                <Card className="space-y-3">
                  <div className="flex flex-wrap items-start justify-between gap-2">
                    <div>
                      <p className="font-bold text-carbon">
                        {c.marca} {c.modelo}
                      </p>
                      <p className="text-body-sm text-ash">
                        {c.problema} · {c.clienteNombre}
                      </p>
                    </div>
                    <CotizacionStatusBadge estado={c.estado} />
                  </div>
                  {c.descripcion && <p className="text-body-sm text-carbon">“{c.descripcion}”</p>}
                  {c.estado !== 'PENDIENTE_REVISION' && (
                    <p className="text-body-sm text-carbon">
                      Total <strong>{formatCOP(c.total)}</strong> · {c.horasEstimadas} h · entrega{' '}
                      {formatFecha(c.fechaEntregaEstimada)}
                    </p>
                  )}
                  <p className="text-xs text-ash">Pedida el {formatFecha(c.fechaCreacion)}</p>
                  <div className="flex flex-wrap gap-2">
                    {(c.estado === 'PENDIENTE_REVISION' ||
                      c.estado === 'COTIZADA' ||
                      c.estado === 'VENCIDA') && (
                      <Button size="sm" onClick={() => setAjustar(c)}>
                        {c.estado === 'PENDIENTE_REVISION' ? 'Poner precio' : 'Ajustar precio'}
                      </Button>
                    )}
                    {c.estado === 'APROBADA' && c.ordenId && (
                      <Link
                        to={`/taller/reparaciones/${c.ordenId}`}
                        className="text-body-sm font-bold text-accent hover:underline"
                      >
                        Ver reparación {c.codigoSeguimiento}
                      </Link>
                    )}
                  </div>
                </Card>
              </li>
            ))}
          </ul>
          <Pagination
            page={data.page}
            totalPages={data.totalPages}
            totalElements={data.totalElements}
            onChange={setPagina}
          />
        </>
      )}

      <AjusteCotizacionModal cotizacion={ajustar} onClose={() => setAjustar(null)} />
    </div>
  )
}
