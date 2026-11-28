import { useId, useState, type ReactNode } from 'react'
import { Table as TableIcon } from 'lucide-react'
import { Card, Table } from '@/components/ui'

// Colores validados para daltonismo (teal y naranja) sobre fondo blanco.
export const COLOR_A = '#0d9488'
export const COLOR_B = '#C2410C'
export const COLOR_EJE = '#6B6B6B'
export const COLOR_REJILLA = '#E5E5E5'

export interface TablaDatos {
  columnas: string[]
  filas: (string | number)[][]
}

interface Props {
  titulo: string
  descripcion?: string
  children: ReactNode
  /** Los mismos datos del gráfico en forma de tabla (accesibilidad). */
  tabla?: TablaDatos
  vacio?: boolean
  vacioTexto?: string
}

export function ChartCard({ titulo, descripcion, children, tabla, vacio, vacioTexto }: Props) {
  const [verTabla, setVerTabla] = useState(false)
  const tablaId = useId()
  return (
    <Card className="space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-2">
        <div>
          <h2 className="text-body font-bold text-carbon">{titulo}</h2>
          {descripcion && <p className="text-body-sm text-ash">{descripcion}</p>}
        </div>
        {tabla && !vacio && (
          <button
            type="button"
            aria-expanded={verTabla}
            aria-controls={tablaId}
            onClick={() => setVerTabla((v) => !v)}
            className="inline-flex items-center gap-1 text-xs font-medium text-ash hover:text-carbon"
          >
            <TableIcon size={14} />
            {verTabla ? 'Ver gráfica' : 'Ver como tabla'}
          </button>
        )}
      </div>
      <div id={tablaId}>
        {vacio ? (
          <p className="py-10 text-center text-body-sm text-ash">
            {vacioTexto ?? 'Todavía no hay datos para mostrar.'}
          </p>
        ) : verTabla && tabla ? (
          <div className="max-h-72 overflow-y-auto">
            <Table className="!min-w-[320px]">
              <Table.Head>
                <tr>
                  {tabla.columnas.map((c, i) => (
                    <Table.Th key={c} align={i === 0 ? 'left' : 'right'}>
                      {c}
                    </Table.Th>
                  ))}
                </tr>
              </Table.Head>
              <Table.Body>
                {tabla.filas.map((fila, i) => (
                  <Table.Row key={i}>
                    {fila.map((v, j) => (
                      <Table.Td key={j} align={j === 0 ? 'left' : 'right'}>
                        {v}
                      </Table.Td>
                    ))}
                  </Table.Row>
                ))}
              </Table.Body>
            </Table>
          </div>
        ) : (
          children
        )}
      </div>
    </Card>
  )
}

interface LeyendaItem {
  nombre: string
  color: string
}

export function Leyenda({ items }: { items: LeyendaItem[] }) {
  return (
    <ul className="flex flex-wrap gap-4 text-xs text-carbon" aria-label="Leyenda">
      {items.map((i) => (
        <li key={i.nombre} className="flex items-center gap-2">
          <span
            aria-hidden="true"
            className="inline-block h-3 w-3"
            style={{ background: i.color }}
          />
          {i.nombre}
        </li>
      ))}
    </ul>
  )
}

interface TooltipProps {
  active?: boolean
  payload?: { name: string; value: number; color: string; payload?: Record<string, unknown> }[]
  label?: string | number
  formatoEtiqueta?: (l: string | number) => string
  formatoValor?: (v: number, nombre: string) => string
}

// Tooltip austero (sin sombras ni esquinas redondeadas), igual que el resto de la app.
export function TooltipAustero({
  active,
  payload,
  label,
  formatoEtiqueta,
  formatoValor,
}: TooltipProps) {
  if (!active || !payload?.length) return null
  return (
    <div className="border border-concrete bg-canvas px-3 py-2 text-xs text-carbon">
      <p className="mb-1 font-bold">{formatoEtiqueta ? formatoEtiqueta(label ?? '') : label}</p>
      {payload.map((p) => (
        <p key={p.name} className="flex items-center gap-2">
          <span
            aria-hidden="true"
            className="inline-block h-2.5 w-2.5"
            style={{ background: p.color }}
          />
          {p.name}: <strong>{formatoValor ? formatoValor(p.value, p.name) : p.value}</strong>
        </p>
      ))}
    </div>
  )
}
