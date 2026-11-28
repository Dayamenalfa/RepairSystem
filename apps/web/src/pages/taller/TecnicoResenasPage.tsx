import { Link } from 'react-router-dom'
import { Card, EmptyState, Rating, Skeleton } from '@/components/ui'
import { useResenasTaller } from '@/hooks/useEstadisticas'
import { formatFecha } from '@/lib/formatters'

export function TecnicoResenasPage() {
  const { data, isPending, isError } = useResenasTaller()

  return (
    <div className="max-w-3xl space-y-6">
      <div>
        <h1 className="text-heading">Reseñas</h1>
        <p className="mt-1 text-body-sm text-ash">
          Lo que dicen tus clientes después de recibir su equipo.
        </p>
      </div>

      {isPending ? (
        <Skeleton className="h-40 w-full" />
      ) : isError ? (
        <EmptyState title="Error al cargar" description="No pudimos obtener las reseñas." />
      ) : !data.total ? (
        <EmptyState
          title="Aún no tienes reseñas"
          description="Los clientes pueden calificar sus órdenes cuando les entregas el equipo."
        />
      ) : (
        <>
          <Card className="flex flex-wrap items-center gap-4">
            <span className="text-display-sm">{data.promedio}</span>
            <div>
              {data.promedio != null && <Rating value={data.promedio} />}
              <p className="mt-1 text-body-sm text-ash">
                Promedio de {data.total} reseña{data.total === 1 ? '' : 's'}
              </p>
            </div>
          </Card>

          <ul className="space-y-4">
            {data.resenas.map((r) => (
              <li key={r.id}>
                <Card className="space-y-2">
                  <div className="flex flex-wrap items-start justify-between gap-2">
                    <div>
                      <p className="font-bold text-carbon">{r.clienteNombre}</p>
                      <p className="text-body-sm text-ash">
                        {r.dispositivo} ·{' '}
                        <Link
                          to={`/taller/reparaciones/${r.ordenId}`}
                          className="font-mono text-xs font-bold text-accent hover:underline"
                        >
                          {r.codigoSeguimiento}
                        </Link>
                      </p>
                    </div>
                    <div className="text-right">
                      <Rating value={r.calificacion} size="sm" />
                      <p className="text-xs text-ash">{formatFecha(r.fecha)}</p>
                    </div>
                  </div>
                  <p className="text-body-sm text-carbon">
                    {r.comentario ? (
                      `“${r.comentario}”`
                    ) : (
                      <span className="text-ash">Sin comentario</span>
                    )}
                  </p>
                </Card>
              </li>
            ))}
          </ul>
        </>
      )}
    </div>
  )
}
