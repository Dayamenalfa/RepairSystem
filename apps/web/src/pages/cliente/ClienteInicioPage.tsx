import { Link } from 'react-router-dom'
import { Card, EmptyState, Skeleton, Button } from '@/components/ui'
import { useAuth } from '@/contexts/AuthContext'
import {
  useNoticias,
  useMarcarVistaNoticia,
  useMarcarTodasNoticiasVistas,
} from '@/hooks/useNoticias'
import { useOrdenes } from '@/hooks/useOrdenes'
import { OrderStatusBadge } from '@/components/ui/Badge'
import { formatFecha } from '@/lib/formatters'
import { Wrench, Smartphone, Calculator } from 'lucide-react'
import { NoticiaCard } from '@/components/noticias/NoticiaCard'

export function ClienteInicioPage() {
  const { usuario } = useAuth()
  const { data: noticias, isPending: loadingNoticias } = useNoticias()
  const { data: ordenesActivas, isPending: loadingOrdenes } = useOrdenes({
    grupo: 'EN_PROCESO',
    size: 3,
  })

  const marcarVista = useMarcarVistaNoticia()
  const marcarTodas = useMarcarTodasNoticiasVistas()

  const nuevasCount = noticias?.filter((n) => n.nueva).length || 0

  return (
    <div className="space-y-12">
      <section>
        <h1 className="text-heading mb-2">Hola, {usuario?.nombres}</h1>
        <p className="text-body text-ash">Bienvenido a tu panel de reparaciones.</p>
      </section>

      <section className="grid grid-cols-1 md:grid-cols-3 gap-6">
        <Link
          to="/cliente/reparaciones"
          className="block p-6 border border-concrete hover:border-accent transition-colors"
        >
          <Wrench className="text-accent mb-4" size={24} />
          <h2 className="text-body font-bold text-carbon">Mis reparaciones</h2>
          <p className="text-body-sm text-ash mt-1">Revisa el estado de tus equipos.</p>
        </Link>
        <Link
          to="/cliente/dispositivos"
          className="block p-6 border border-concrete hover:border-accent transition-colors"
        >
          <Smartphone className="text-accent mb-4" size={24} />
          <h2 className="text-body font-bold text-carbon">Mis dispositivos</h2>
          <p className="text-body-sm text-ash mt-1">Gestiona tus equipos registrados.</p>
        </Link>
        <Link
          to="/cliente/cotizar"
          className="block p-6 border border-concrete hover:border-accent transition-colors"
        >
          <Calculator className="text-accent mb-4" size={24} />
          <h2 className="text-body font-bold text-carbon">Cotizar</h2>
          <p className="text-body-sm text-ash mt-1">Solicita un presupuesto nuevo.</p>
        </Link>
      </section>

      <section>
        <h2 className="text-heading mb-4 border-b border-concrete pb-2">Reparaciones en proceso</h2>
        {/* ... igual que antes ... */}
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
                <Card className="p-4 h-full flex flex-col justify-between hover:border-accent">
                  <div>
                    <div className="flex justify-between items-start mb-2">
                      <span className="font-mono text-xs text-ash">{o.codigoSeguimiento}</span>
                      <OrderStatusBadge estado={o.estado} />
                    </div>
                    <h2 className="text-body font-bold text-carbon">
                      {o.dispositivo.marca} {o.dispositivo.modelo}
                    </h2>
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
        <div className="flex flex-col sm:flex-row justify-between items-start sm:items-center mb-4 border-b border-concrete pb-2 gap-2">
          <div className="flex items-center gap-3">
            <h2 className="text-heading">Noticias y promociones</h2>
            {nuevasCount > 0 && (
              <span className="bg-accent text-canvas text-xs font-bold px-2 py-0.5 rounded-full">
                {nuevasCount} nuevas
              </span>
            )}
          </div>
          {nuevasCount > 0 && (
            <Button
              variant="ghost"
              size="sm"
              onClick={() => marcarTodas.mutate()}
              disabled={marcarTodas.isPending}
            >
              Marcar todas como vistas
            </Button>
          )}
        </div>

        {loadingNoticias ? (
          <Skeleton className="h-64 w-full" />
        ) : !noticias?.length ? (
          <EmptyState title="No hay noticias" description="Pronto habrá novedades del taller." />
        ) : (
          <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
            {noticias.map((n) => (
              <NoticiaCard
                key={n.id}
                noticia={n}
                onClick={() => {
                  if (n.nueva) {
                    marcarVista.mutate(n.id)
                  }
                  if (n.enlace) {
                    window.open(n.enlace, '_blank', 'noopener,noreferrer')
                  }
                }}
              />
            ))}
          </div>
        )}
      </section>
    </div>
  )
}
