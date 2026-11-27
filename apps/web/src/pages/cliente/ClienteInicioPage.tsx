import { Link } from 'react-router-dom'
import { Card, EmptyState, Skeleton } from '@/components/ui'
import { useAuth } from '@/contexts/AuthContext'
import { useNoticias } from '@/hooks/useNoticias'
import { useOrdenes } from '@/hooks/useOrdenes'
import { OrderStatusBadge } from '@/components/ui/Badge'
import { formatFecha } from '@/lib/formatters'
import { Wrench, Smartphone, Calculator } from 'lucide-react'

export function ClienteInicioPage() {
  const { usuario } = useAuth()
  const { data: noticias, isPending: loadingNoticias } = useNoticias()
  const { data: ordenesActivas, isPending: loadingOrdenes } = useOrdenes({
    grupo: 'EN_PROCESO',
    size: 3,
  })

  return (
    <div className="space-y-12">
      <section>
        <h1 className="text-heading mb-2">Hola, {usuario?.nombres}</h1>
        <p className="text-body text-ash">Bienvenido a tu panel de reparaciones.</p>
      </section>

      <section className="grid grid-cols-1 md:grid-cols-3 gap-6">
        <Link
          to="/cliente/reparaciones"
          className="block p-6 border border-concrete hover:border-carbon transition-colors"
        >
          <Wrench className="text-carbon mb-4" size={24} />
          <h2 className="text-body font-bold text-carbon">Mis reparaciones</h2>
          <p className="text-body-sm text-ash mt-1">Revisa el estado de tus equipos.</p>
        </Link>
        <Link
          to="/cliente/dispositivos"
          className="block p-6 border border-concrete hover:border-carbon transition-colors"
        >
          <Smartphone className="text-carbon mb-4" size={24} />
          <h2 className="text-body font-bold text-carbon">Mis dispositivos</h2>
          <p className="text-body-sm text-ash mt-1">Gestiona tus equipos registrados.</p>
        </Link>
        <Link
          to="/cliente/cotizar"
          className="block p-6 border border-concrete hover:border-carbon transition-colors"
        >
          <Calculator className="text-carbon mb-4" size={24} />
          <h2 className="text-body font-bold text-carbon">Cotizar</h2>
          <p className="text-body-sm text-ash mt-1">Solicita un presupuesto nuevo.</p>
        </Link>
      </section>

      <section>
        <h2 className="text-heading mb-4 border-b border-concrete pb-2">Reparaciones en proceso</h2>
        {loadingOrdenes ? (
          <Skeleton className="h-32 w-full" />
        ) : !ordenesActivas?.content.length ? (
          <EmptyState
            title="No hay reparaciones activas"
            description="Tus equipos en el taller aparecerán aquí."
          />
        ) : (
          <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
            {ordenesActivas.content.map((o) => (
              <Link to={`/cliente/reparaciones/${o.id}`} key={o.id}>
                <Card className="p-4 h-full flex flex-col justify-between hover:border-carbon">
                  <div>
                    <div className="flex justify-between items-start mb-2">
                      <span className="font-mono text-xs text-ash">{o.codigoSeguimiento}</span>
                      <OrderStatusBadge estado={o.estado} />
                    </div>
                    <h3 className="text-body font-bold text-carbon">
                      {o.dispositivo.marca} {o.dispositivo.modelo}
                    </h3>
                    <p className="text-body-sm text-ash mt-1 line-clamp-2">{o.fallaReportada}</p>
                  </div>
                  <div className="mt-4 pt-4 border-t border-concrete text-body-sm">
                    <span className="text-ash">Entrega estimada: </span>
                    <span className="text-carbon">{formatFecha(o.fechaEntregaEstimada)}</span>
                  </div>
                </Card>
              </Link>
            ))}
          </div>
        )}
      </section>

      <section>
        <h2 className="text-heading mb-4 border-b border-concrete pb-2">Noticias y promociones</h2>
        {loadingNoticias ? (
          <Skeleton className="h-32 w-full" />
        ) : !noticias?.length ? (
          <EmptyState title="No hay noticias" description="Pronto habrá novedades del taller." />
        ) : (
          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            {noticias.slice(0, 4).map((n) => (
              <Card key={n.id} className="p-6">
                <h3 className="text-body font-bold text-carbon mb-2">{n.titulo}</h3>
                <p className="text-body-sm text-ash whitespace-pre-line">{n.texto}</p>
                {n.enlace && (
                  <a
                    href={n.enlace}
                    target="_blank"
                    rel="noopener noreferrer"
                    className="text-body-sm text-carbon font-bold mt-4 inline-block hover:underline"
                  >
                    Ver más
                  </a>
                )}
              </Card>
            ))}
          </div>
        )}
      </section>
    </div>
  )
}
