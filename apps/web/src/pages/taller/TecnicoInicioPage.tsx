import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { addDays, format } from 'date-fns'
import { AlertTriangle, CalendarCheck, Plus, Star, Wrench } from 'lucide-react'
import { Button, EmptyState, PriorityBadge, Skeleton, StatCard } from '@/components/ui'
import { RecepcionModal } from '@/components/taller/RecepcionModal'
import { useAuth } from '@/contexts/AuthContext'
import { useCalendario } from '@/hooks/useCalendario'
import { useResumenEstadisticas } from '@/hooks/useEstadisticas'
import { formatFechaHora } from '@/lib/formatters'

export function TecnicoInicioPage() {
  const { usuario } = useAuth()
  const navigate = useNavigate()
  const [recepcionOpen, setRecepcionOpen] = useState(false)

  const hoy = new Date()
  const { data: resumen, isPending, isError } = useResumenEstadisticas()
  const proximas = useCalendario(format(hoy, 'yyyy-MM-dd'), format(addDays(hoy, 14), 'yyyy-MM-dd'))

  const avisos = resumen
    ? [
        { n: resumen.ordenesNoIniciadas, texto: 'sin iniciar', to: '/taller/reparaciones' },
        {
          n: resumen.domiciliosPendientes,
          texto: 'domicilios por confirmar',
          to: '/taller/domicilios',
        },
        {
          n: resumen.cotizacionesPorRevisar,
          texto: 'cotizaciones por revisar',
          to: '/taller/cotizaciones',
        },
        { n: resumen.mensajesSinLeer, texto: 'mensajes sin leer', to: '/taller/chat' },
      ].filter((a) => a.n > 0)
    : []

  return (
    <div className="space-y-10">
      <section className="flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
        <div>
          <h1 className="mb-1 text-heading">Hola, {usuario?.nombres}</h1>
          <p className="text-body text-ash">Así va el taller hoy.</p>
        </div>
        <Button leftIcon={<Plus size={16} />} onClick={() => setRecepcionOpen(true)}>
          Registrar recepción
        </Button>
      </section>

      {isError ? (
        <EmptyState
          title="No pudimos cargar el resumen"
          description="Intenta recargar la página."
        />
      ) : (
        <section className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
          {isPending || !resumen ? (
            Array.from({ length: 4 }).map((_, i) => <Skeleton key={i} className="h-32 w-full" />)
          ) : (
            <>
              <StatCard
                label="Órdenes en proceso"
                value={resumen.ordenesEnProceso}
                icon={<Wrench size={18} />}
                helper={`${resumen.ordenesNoIniciadas} sin iniciar`}
              />
              <StatCard
                label="Entregas de hoy"
                value={resumen.entregasHoy}
                icon={<CalendarCheck size={18} />}
                tone={resumen.entregasHoy > 0 ? 'info' : 'neutral'}
              />
              <StatCard
                label="Alertas de stock"
                value={resumen.alertasStock}
                icon={<AlertTriangle size={18} />}
                tone={resumen.alertasStock > 0 ? 'warning' : 'success'}
                helper={resumen.alertasStock > 0 ? 'Materiales por reponer' : 'Todo en orden'}
              />
              <StatCard
                label="Satisfacción"
                value={
                  resumen.satisfaccionPromedio === null
                    ? '—'
                    : `${resumen.satisfaccionPromedio} / 5`
                }
                icon={<Star size={18} />}
                helper={`${resumen.totalResenas} reseña${resumen.totalResenas === 1 ? '' : 's'}`}
              />
            </>
          )}
        </section>
      )}

      {avisos.length > 0 && (
        <section aria-label="Pendientes" className="flex flex-wrap gap-3">
          {avisos.map((a) => (
            <Link
              key={a.texto}
              to={a.to}
              className="border border-concrete px-4 py-2 text-body-sm text-carbon hover:border-accent"
            >
              <span className="font-bold">{a.n}</span> {a.texto}
            </Link>
          ))}
        </section>
      )}

      <section>
        <div className="mb-4 flex items-center justify-between">
          <h2 className="text-heading">Próximas entregas</h2>
          <Link to="/taller/calendario" className="text-body-sm text-accent hover:underline">
            Ver calendario
          </Link>
        </div>
        {proximas.isPending ? (
          <Skeleton className="h-40 w-full" />
        ) : !proximas.data?.length ? (
          <EmptyState
            title="No hay entregas programadas"
            description="Las órdenes con horas estimadas aparecen aquí, ordenadas por prioridad."
          />
        ) : (
          <ul className="divide-y divide-concrete border border-concrete">
            {proximas.data.slice(0, 6).map((e) => (
              <li key={e.ordenId}>
                <Link
                  to={`/taller/reparaciones/${e.ordenId}`}
                  className="flex flex-col gap-2 p-4 hover:bg-fog/50 sm:flex-row sm:items-center sm:justify-between"
                >
                  <div className="min-w-0">
                    <p className="truncate font-bold text-carbon">{e.titulo}</p>
                    <p className="truncate text-body-sm text-ash">
                      {e.clienteNombre} · <span className="font-mono">{e.codigoSeguimiento}</span>
                    </p>
                  </div>
                  <div className="flex items-center gap-3 sm:text-right">
                    <PriorityBadge prioridad={e.prioridad} />
                    <span className="text-body-sm text-carbon">
                      Entrega: {formatFechaHora(e.fin)}
                    </span>
                  </div>
                </Link>
              </li>
            ))}
          </ul>
        )}
      </section>

      <RecepcionModal
        open={recepcionOpen}
        onClose={() => setRecepcionOpen(false)}
        onCreada={(o) => navigate(`/taller/reparaciones/${o.id}`)}
      />
    </div>
  )
}
