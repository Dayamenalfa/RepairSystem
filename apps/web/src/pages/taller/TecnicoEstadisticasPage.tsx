import { useState } from 'react'
import { format, parseISO } from 'date-fns'
import { es } from 'date-fns/locale'
import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { EmptyState, Rating, Skeleton, StatCard, Tabs } from '@/components/ui'
import {
  ChartCard,
  COLOR_A,
  COLOR_B,
  COLOR_EJE,
  COLOR_REJILLA,
  Leyenda,
  TooltipAustero,
} from '@/components/estadisticas/ChartCard'
import {
  useCargaTrabajo,
  useFinanzas,
  useProyectos,
  useResumenEstadisticas,
  useSatisfaccion,
} from '@/hooks/useEstadisticas'
import { formatCOP } from '@/lib/formatters'
import { ESTADOS_ORDEN, ESTADO_LABEL } from '@/lib/ordenEstados'
import type { PeriodoEstadistica } from '@/types'

const PERIODOS: { id: PeriodoEstadistica; label: string }[] = [
  { id: 'SEMANA', label: 'Últimos 7 días' },
  { id: 'MES', label: 'Últimos 30 días' },
]

const corta = (iso: string) => format(parseISO(iso), 'd MMM', { locale: es })
const larga = (iso: string | number) =>
  format(parseISO(String(iso)), "EEEE d 'de' MMMM", { locale: es })
const compactoCOP = (v: number) =>
  v >= 1_000_000 ? `${v / 1_000_000}M` : v >= 1000 ? `${Math.round(v / 1000)}k` : String(v)

const EJE = { fontSize: 12, fill: COLOR_EJE }
const CAJA = { height: 260 }

export function TecnicoEstadisticasPage() {
  const [periodo, setPeriodo] = useState<PeriodoEstadistica>('SEMANA')
  const resumen = useResumenEstadisticas()
  const carga = useCargaTrabajo(periodo)
  const proyectos = useProyectos()
  const satisfaccion = useSatisfaccion()
  const finanzas = useFinanzas(periodo)

  const datosEstados = proyectos.data
    ? ESTADOS_ORDEN.map((e) => ({ estado: ESTADO_LABEL[e], cantidad: proyectos.data.porEstado[e] }))
    : []

  return (
    <div className="space-y-8">
      <div className="flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
        <div>
          <h1 className="text-heading">Estadísticas</h1>
          <p className="mt-1 text-body-sm text-ash">
            Cómo va el taller: trabajo, clientes y dinero.
          </p>
        </div>
      </div>

      {resumen.isPending ? (
        <Skeleton className="h-28 w-full" />
      ) : resumen.data ? (
        <section className="grid grid-cols-2 gap-4 lg:grid-cols-4" aria-label="Resumen">
          <StatCard label="En proceso" value={resumen.data.ordenesEnProceso} />
          <StatCard label="Sin iniciar" value={resumen.data.ordenesNoIniciadas} />
          <StatCard label="Entregas hoy" value={resumen.data.entregasHoy} />
          <StatCard
            label="Satisfacción"
            value={resumen.data.satisfaccionPromedio ?? '—'}
            helper={`${resumen.data.totalResenas} reseña${resumen.data.totalResenas === 1 ? '' : 's'}`}
          />
        </section>
      ) : null}

      <Tabs tabs={PERIODOS} active={periodo} onChange={setPeriodo} />

      <div className="grid grid-cols-1 gap-6 xl:grid-cols-2">
        <ChartCard
          titulo="Órdenes ingresadas y entregadas"
          descripcion={
            carga.data
              ? `${carga.data.totalIngresadas} ingresadas · ${carga.data.totalEntregadas} entregadas`
              : undefined
          }
          tabla={
            carga.data && {
              columnas: ['Día', 'Ingresadas', 'Entregadas'],
              filas: carga.data.dias.map((d) => [corta(d.fecha), d.ingresadas, d.entregadas]),
            }
          }
          vacio={!!carga.data && carga.data.totalIngresadas + carga.data.totalEntregadas === 0}
          vacioTexto="No hubo ingresos ni entregas en este periodo."
        >
          {carga.isPending ? (
            <Skeleton className="h-64 w-full" />
          ) : carga.isError ? (
            <EmptyState title="Error al cargar" description="No pudimos obtener estos datos." />
          ) : (
            <>
              <Leyenda
                items={[
                  { nombre: 'Ingresadas', color: COLOR_A },
                  { nombre: 'Entregadas', color: COLOR_B },
                ]}
              />
              <div style={CAJA} className="mt-2">
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart data={carga.data.dias} margin={{ top: 8, right: 8, left: -16 }}>
                    <CartesianGrid stroke={COLOR_REJILLA} vertical={false} />
                    <XAxis
                      dataKey="fecha"
                      tickFormatter={corta}
                      tick={EJE}
                      tickLine={false}
                      minTickGap={16}
                    />
                    <YAxis allowDecimals={false} tick={EJE} tickLine={false} axisLine={false} />
                    <Tooltip
                      cursor={{ fill: '#F1F1F1' }}
                      content={<TooltipAustero formatoEtiqueta={larga} />}
                    />
                    <Bar
                      isAnimationActive={false}
                      dataKey="ingresadas"
                      name="Ingresadas"
                      fill={COLOR_A}
                      maxBarSize={18}
                      stroke="#fff"
                      strokeWidth={1}
                    />
                    <Bar
                      isAnimationActive={false}
                      dataKey="entregadas"
                      name="Entregadas"
                      fill={COLOR_B}
                      maxBarSize={18}
                      stroke="#fff"
                      strokeWidth={1}
                    />
                  </BarChart>
                </ResponsiveContainer>
              </div>
            </>
          )}
        </ChartCard>

        <ChartCard
          titulo="Horas de trabajo programadas"
          descripcion={
            carga.data ? `${carga.data.totalHorasProgramadas} h en el periodo` : undefined
          }
          tabla={
            carga.data && {
              columnas: ['Día', 'Horas'],
              filas: carga.data.dias.map((d) => [corta(d.fecha), d.horasProgramadas]),
            }
          }
          vacio={!!carga.data && carga.data.totalHorasProgramadas === 0}
          vacioTexto="No hay horas programadas en este periodo."
        >
          {carga.isPending ? (
            <Skeleton className="h-64 w-full" />
          ) : carga.isError ? (
            <EmptyState title="Error al cargar" description="No pudimos obtener estos datos." />
          ) : (
            <div style={CAJA}>
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={carga.data.dias} margin={{ top: 8, right: 8, left: -16 }}>
                  <CartesianGrid stroke={COLOR_REJILLA} vertical={false} />
                  <XAxis
                    dataKey="fecha"
                    tickFormatter={corta}
                    tick={EJE}
                    tickLine={false}
                    minTickGap={16}
                  />
                  <YAxis tick={EJE} tickLine={false} axisLine={false} unit=" h" />
                  <Tooltip
                    cursor={{ fill: '#F1F1F1' }}
                    content={
                      <TooltipAustero formatoEtiqueta={larga} formatoValor={(v) => `${v} h`} />
                    }
                  />
                  <Bar
                    isAnimationActive={false}
                    dataKey="horasProgramadas"
                    name="Horas"
                    fill={COLOR_A}
                    maxBarSize={18}
                  />
                </BarChart>
              </ResponsiveContainer>
            </div>
          )}
        </ChartCard>

        <ChartCard
          titulo="Órdenes por estado"
          descripcion={proyectos.data ? `${proyectos.data.total} órdenes en total` : undefined}
          tabla={{
            columnas: ['Estado', 'Órdenes'],
            filas: datosEstados.map((d) => [d.estado, d.cantidad]),
          }}
          vacio={!!proyectos.data && proyectos.data.total === 0}
        >
          {proyectos.isPending ? (
            <Skeleton className="h-64 w-full" />
          ) : proyectos.isError ? (
            <EmptyState title="Error al cargar" description="No pudimos obtener estos datos." />
          ) : (
            <div style={{ height: 300 }}>
              <ResponsiveContainer width="100%" height="100%">
                <BarChart
                  data={datosEstados}
                  layout="vertical"
                  margin={{ top: 8, right: 24, left: 8 }}
                >
                  <CartesianGrid stroke={COLOR_REJILLA} horizontal={false} />
                  <XAxis
                    type="number"
                    allowDecimals={false}
                    tick={EJE}
                    tickLine={false}
                    axisLine={false}
                  />
                  <YAxis type="category" dataKey="estado" width={130} tick={EJE} tickLine={false} />
                  <Tooltip cursor={{ fill: '#F1F1F1' }} content={<TooltipAustero />} />
                  <Bar
                    isAnimationActive={false}
                    dataKey="cantidad"
                    name="Órdenes"
                    fill={COLOR_A}
                    maxBarSize={16}
                    label={{ position: 'right', fontSize: 12, fill: '#262626' }}
                  />
                </BarChart>
              </ResponsiveContainer>
            </div>
          )}
        </ChartCard>

        <ChartCard
          titulo="Satisfacción de los clientes"
          descripcion={
            satisfaccion.data?.promedio != null
              ? `Promedio ${satisfaccion.data.promedio} de 5 · ${satisfaccion.data.total} reseñas`
              : undefined
          }
          tabla={
            satisfaccion.data && {
              columnas: ['Calificación', 'Reseñas'],
              filas: satisfaccion.data.distribucion.map((d) => [`${d.calificacion} ★`, d.cantidad]),
            }
          }
          vacio={!!satisfaccion.data && satisfaccion.data.total === 0}
          vacioTexto="Aún no hay reseñas de clientes."
        >
          {satisfaccion.isPending ? (
            <Skeleton className="h-64 w-full" />
          ) : satisfaccion.isError ? (
            <EmptyState title="Error al cargar" description="No pudimos obtener estos datos." />
          ) : (
            <>
              <div className="flex items-center gap-3">
                <span className="text-heading">{satisfaccion.data.promedio ?? '—'}</span>
                {satisfaccion.data.promedio != null && (
                  <Rating value={satisfaccion.data.promedio} size="sm" />
                )}
              </div>
              <div style={{ height: 220 }} className="mt-2">
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart
                    data={satisfaccion.data.distribucion.map((d) => ({
                      ...d,
                      etiqueta: `${d.calificacion} ★`,
                    }))}
                    margin={{ top: 8, right: 8, left: -16 }}
                  >
                    <CartesianGrid stroke={COLOR_REJILLA} vertical={false} />
                    <XAxis dataKey="etiqueta" tick={EJE} tickLine={false} />
                    <YAxis allowDecimals={false} tick={EJE} tickLine={false} axisLine={false} />
                    <Tooltip cursor={{ fill: '#F1F1F1' }} content={<TooltipAustero />} />
                    <Bar
                      isAnimationActive={false}
                      dataKey="cantidad"
                      name="Reseñas"
                      fill={COLOR_A}
                      maxBarSize={32}
                    />
                  </BarChart>
                </ResponsiveContainer>
              </div>
            </>
          )}
        </ChartCard>
      </div>

      <section className="space-y-4">
        <h2 className="text-body font-bold text-carbon">Finanzas</h2>
        {finanzas.data && (
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
            <StatCard
              label="Ingresos"
              value={formatCOP(finanzas.data.totalIngresos)}
              helper="Abonos recibidos"
            />
            <StatCard
              label="Gastos"
              value={formatCOP(finanzas.data.totalGastos)}
              helper="Compras de materiales"
            />
            <StatCard
              label="Balance"
              value={formatCOP(finanzas.data.balance)}
              tone={finanzas.data.balance < 0 ? 'danger' : 'success'}
              helper={
                finanzas.data.balance < 0
                  ? 'Gastaste más de lo que entró'
                  : 'Entró más de lo que salió'
              }
            />
          </div>
        )}
        <ChartCard
          titulo="Ingresos y gastos por día"
          tabla={
            finanzas.data && {
              columnas: ['Día', 'Ingresos', 'Gastos'],
              filas: finanzas.data.dias
                .filter((d) => d.ingresos || d.gastos)
                .map((d) => [corta(d.fecha), formatCOP(d.ingresos), formatCOP(d.gastos)]),
            }
          }
          vacio={!!finanzas.data && finanzas.data.totalIngresos + finanzas.data.totalGastos === 0}
          vacioTexto="No hubo ingresos ni gastos en este periodo."
        >
          {finanzas.isPending ? (
            <Skeleton className="h-64 w-full" />
          ) : finanzas.isError ? (
            <EmptyState title="Error al cargar" description="No pudimos obtener estos datos." />
          ) : (
            <>
              <Leyenda
                items={[
                  { nombre: 'Ingresos', color: COLOR_A },
                  { nombre: 'Gastos', color: COLOR_B },
                ]}
              />
              <div style={{ height: 280 }} className="mt-2">
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart data={finanzas.data.dias} margin={{ top: 8, right: 8, left: 0 }}>
                    <CartesianGrid stroke={COLOR_REJILLA} vertical={false} />
                    <XAxis
                      dataKey="fecha"
                      tickFormatter={corta}
                      tick={EJE}
                      tickLine={false}
                      minTickGap={16}
                    />
                    <YAxis
                      tickFormatter={compactoCOP}
                      tick={EJE}
                      tickLine={false}
                      axisLine={false}
                    />
                    <Tooltip
                      cursor={{ fill: '#F1F1F1' }}
                      content={
                        <TooltipAustero
                          formatoEtiqueta={larga}
                          formatoValor={(v) => formatCOP(v)}
                        />
                      }
                    />
                    <Bar
                      isAnimationActive={false}
                      dataKey="ingresos"
                      name="Ingresos"
                      fill={COLOR_A}
                      maxBarSize={18}
                      stroke="#fff"
                      strokeWidth={1}
                    />
                    <Bar
                      isAnimationActive={false}
                      dataKey="gastos"
                      name="Gastos"
                      fill={COLOR_B}
                      maxBarSize={18}
                      stroke="#fff"
                      strokeWidth={1}
                    />
                  </BarChart>
                </ResponsiveContainer>
              </div>
            </>
          )}
        </ChartCard>
      </section>
    </div>
  )
}
