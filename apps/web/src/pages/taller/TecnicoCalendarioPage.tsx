import { useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import {
  addMonths,
  addWeeks,
  eachDayOfInterval,
  endOfMonth,
  endOfWeek,
  format,
  isSameMonth,
  isToday,
  max as maxDate,
  min as minDate,
  parseISO,
  startOfDay,
  startOfMonth,
  setHours,
  setMinutes,
  startOfWeek,
} from 'date-fns'
import { es } from 'date-fns/locale'
import { ChevronLeft, ChevronRight } from 'lucide-react'
import { Button, EmptyState, PriorityBadge, Skeleton, Tabs } from '@/components/ui'
import { useCalendario } from '@/hooks/useCalendario'
import { useConfiguracionTaller } from '@/hooks/useConfiguracionTaller'
import { cn } from '@/lib/cn'
import type { ConfiguracionTaller, DiaLaboral, EventoCalendario, Prioridad } from '@/types'

type Vista = 'SEMANA' | 'MES'

const BORDE: Record<Prioridad, string> = {
  URGENTE: 'border-l-status-danger',
  ALTA: 'border-l-status-warning',
  NORMAL: 'border-l-concrete',
  BAJA: 'border-l-concrete',
}

const DIAS = ['Lun', 'Mar', 'Mié', 'Jue', 'Vie', 'Sáb', 'Dom']

const DIA_INDEX: Record<DiaLaboral, number> = {
  DOM: 0,
  LUN: 1,
  MAR: 2,
  MIE: 3,
  JUE: 4,
  VIE: 5,
  SAB: 6,
}

// Tramo del día en que el taller trabaja (por defecto, 8:00 a 18:00).
function jornada(dia: Date, cfg?: ConfiguracionTaller) {
  const [hi, mi] = (cfg?.horaInicio ?? '08:00').split(':').map(Number)
  const [hf, mf] = (cfg?.horaFin ?? '18:00').split(':').map(Number)
  return {
    inicio: setMinutes(setHours(startOfDay(dia), hi), mi),
    fin: setMinutes(setHours(startOfDay(dia), hf), mf),
  }
}

// Un trabajo largo cruza varios días: solo aparece en los días laborales
// y solo en las horas en que realmente se trabaja.
function tramoEnDia(e: EventoCalendario, dia: Date, cfg?: ConfiguracionTaller) {
  if (cfg && !cfg.diasLaborales.map((d) => DIA_INDEX[d]).includes(dia.getDay())) return null
  const j = jornada(dia, cfg)
  const ini = maxDate([parseISO(e.inicio), j.inicio])
  const fin = minDate([parseISO(e.fin), j.fin])
  return ini < fin ? { ini, fin } : null
}

export function TecnicoCalendarioPage() {
  const [vista, setVista] = useState<Vista>('SEMANA')
  const [ancla, setAncla] = useState(new Date())

  const { desde, hasta } = useMemo(() => {
    if (vista === 'SEMANA')
      return {
        desde: startOfWeek(ancla, { weekStartsOn: 1 }),
        hasta: endOfWeek(ancla, { weekStartsOn: 1 }),
      }
    return {
      desde: startOfWeek(startOfMonth(ancla), { weekStartsOn: 1 }),
      hasta: endOfWeek(endOfMonth(ancla), { weekStartsOn: 1 }),
    }
  }, [vista, ancla])

  const { data: cfg } = useConfiguracionTaller()
  const dias = eachDayOfInterval({ start: desde, end: hasta })
  const {
    data: eventos = [],
    isPending,
    isError,
  } = useCalendario(format(desde, 'yyyy-MM-dd'), format(hasta, 'yyyy-MM-dd'))

  const mover = (paso: number) =>
    setAncla((a) => (vista === 'SEMANA' ? addWeeks(a, paso) : addMonths(a, paso)))

  const titulo =
    vista === 'SEMANA'
      ? `${format(desde, "d 'de' MMM", { locale: es })} – ${format(hasta, "d 'de' MMM yyyy", { locale: es })}`
      : format(ancla, "MMMM 'de' yyyy", { locale: es })

  const hayEventos = eventos.length > 0

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-heading">Calendario</h1>
        <p className="mt-1 text-body-sm text-ash">
          Entregas programadas, en el orden en que se atenderán.
        </p>
      </div>

      <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
        <Tabs
          tabs={[
            { id: 'SEMANA', label: 'Semana' },
            { id: 'MES', label: 'Mes' },
          ]}
          active={vista}
          onChange={setVista}
        />
        <div className="flex items-center gap-2">
          <Button variant="secondary" size="sm" aria-label="Anterior" onClick={() => mover(-1)}>
            <ChevronLeft size={16} />
          </Button>
          <Button variant="secondary" size="sm" onClick={() => setAncla(new Date())}>
            Hoy
          </Button>
          <Button variant="secondary" size="sm" aria-label="Siguiente" onClick={() => mover(1)}>
            <ChevronRight size={16} />
          </Button>
          <span className="ml-2 block text-body-sm font-bold text-carbon first-letter:uppercase">
            {titulo}
          </span>
        </div>
      </div>

      {isError ? (
        <EmptyState title="Error al cargar" description="No pudimos obtener el calendario." />
      ) : isPending ? (
        <Skeleton className="h-96 w-full" />
      ) : (
        <>
          {!hayEventos && (
            <p className="text-body-sm text-ash">No hay entregas programadas en este periodo.</p>
          )}

          {/* Encabezado de días: solo en pantallas anchas */}
          <div className="hidden grid-cols-7 border-x border-t border-concrete bg-fog md:grid">
            {DIAS.map((d) => (
              <div key={d} className="px-2 py-2 text-xs font-bold text-carbon">
                {d}
              </div>
            ))}
          </div>

          <div className="grid grid-cols-1 border border-concrete md:grid-cols-7 md:border-t-0">
            {dias.map((dia) => {
              const evs = eventos
                .map((e) => ({ e, tramo: tramoEnDia(e, dia, cfg) }))
                .filter((x) => x.tramo)
                .sort((a, b) => a.tramo!.ini.getTime() - b.tramo!.ini.getTime())
              const fueraDelMes = vista === 'MES' && !isSameMonth(dia, ancla)
              // En móvil, el mes solo muestra los días con entregas.
              const ocultoEnMovil = vista === 'MES' && evs.length === 0
              return (
                <div
                  key={dia.toISOString()}
                  className={cn(
                    'border-b border-concrete p-2 md:border-r md:last:border-r-0',
                    vista === 'SEMANA' ? 'md:min-h-56' : 'md:min-h-28',
                    fueraDelMes && 'bg-fog/60',
                    ocultoEnMovil && 'hidden md:block',
                  )}
                >
                  <p
                    className={cn(
                      'mb-2 text-xs',
                      isToday(dia) ? 'font-bold text-accent' : 'text-ash',
                    )}
                  >
                    <span className="md:hidden">
                      {format(dia, "EEEE d 'de' MMMM", { locale: es })}
                    </span>
                    <span className="hidden md:inline">{format(dia, 'd')}</span>
                    {isToday(dia) && ' · hoy'}
                  </p>
                  <ul className="space-y-1">
                    {evs.map(({ e, tramo }) => (
                      <li key={`${e.ordenId}-${dia.toISOString()}`}>
                        <Link
                          to={`/taller/reparaciones/${e.ordenId}`}
                          className={cn(
                            'block border border-concrete border-l-4 bg-canvas p-2 hover:border-carbon',
                            BORDE[e.prioridad],
                          )}
                          aria-label={`${e.titulo}, ${e.clienteNombre}, prioridad ${e.prioridad.toLowerCase()}`}
                        >
                          <p className="truncate text-xs font-bold text-carbon">{e.titulo}</p>
                          {vista === 'SEMANA' && (
                            <>
                              <p className="truncate text-xs text-ash">{e.clienteNombre}</p>
                              <p className="text-xs text-ash">
                                {format(tramo!.ini, 'HH:mm')}–{format(tramo!.fin, 'HH:mm')}
                              </p>
                            </>
                          )}
                          <div className={cn(vista === 'SEMANA' ? 'mt-1' : 'mt-0.5')}>
                            <PriorityBadge prioridad={e.prioridad} />
                          </div>
                        </Link>
                      </li>
                    ))}
                  </ul>
                </div>
              )
            })}
          </div>
        </>
      )}
    </div>
  )
}
