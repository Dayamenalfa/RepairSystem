import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { Plus } from 'lucide-react'
import {
  Button,
  EmptyState,
  Field,
  OrderStatusBadge,
  Pagination,
  PriorityBadge,
  ProgressBar,
  Select,
  Table,
} from '@/components/ui'
import { RecepcionModal } from '@/components/taller/RecepcionModal'
import { useClientes } from '@/hooks/useClientes'
import { useOrdenes } from '@/hooks/useOrdenes'
import { ESTADOS_ORDEN, ESTADO_LABEL, PRIORIDADES, PRIORIDAD_LABEL } from '@/lib/ordenEstados'
import { formatShortDate } from '@/lib/format'
import { grupoEstadoLabel } from '@/components/ui'
import type { GrupoEstado } from '@/types'

const TAMANO = 10

export function TecnicoReparacionesPage() {
  const navigate = useNavigate()
  const [grupo, setGrupo] = useState('')
  const [estado, setEstado] = useState('')
  const [prioridad, setPrioridad] = useState('')
  const [clienteId, setClienteId] = useState('')
  const [page, setPage] = useState(0)
  const [recepcionOpen, setRecepcionOpen] = useState(false)

  const clientes = useClientes('', 100)
  const { data, isPending, isError } = useOrdenes({
    grupo: grupo || undefined,
    estado: estado || undefined,
    prioridad: prioridad || undefined,
    clienteId: clienteId ? Number(clienteId) : undefined,
    page,
    size: TAMANO,
  })

  const cambiar = (set: (v: string) => void) => (e: { target: { value: string } }) => {
    set(e.target.value)
    setPage(0)
  }
  const hayFiltros = !!(grupo || estado || prioridad || clienteId)

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
        <div>
          <h1 className="text-heading">Reparaciones</h1>
          <p className="mt-1 text-body-sm text-ash">Todas las órdenes del taller.</p>
        </div>
        <Button leftIcon={<Plus size={16} />} onClick={() => setRecepcionOpen(true)}>
          Registrar recepción
        </Button>
      </div>

      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <Field label="Grupo" htmlFor="f-grupo">
          <Select id="f-grupo" value={grupo} onChange={cambiar(setGrupo)}>
            <option value="">Todos</option>
            {(Object.keys(grupoEstadoLabel) as GrupoEstado[]).map((g) => (
              <option key={g} value={g}>
                {grupoEstadoLabel[g]}
              </option>
            ))}
          </Select>
        </Field>
        <Field label="Estado" htmlFor="f-estado">
          <Select id="f-estado" value={estado} onChange={cambiar(setEstado)}>
            <option value="">Todos</option>
            {ESTADOS_ORDEN.map((s) => (
              <option key={s} value={s}>
                {ESTADO_LABEL[s]}
              </option>
            ))}
          </Select>
        </Field>
        <Field label="Prioridad" htmlFor="f-prioridad">
          <Select id="f-prioridad" value={prioridad} onChange={cambiar(setPrioridad)}>
            <option value="">Todas</option>
            {PRIORIDADES.map((p) => (
              <option key={p} value={p}>
                {PRIORIDAD_LABEL[p]}
              </option>
            ))}
          </Select>
        </Field>
        <Field label="Cliente" htmlFor="f-cliente">
          <Select id="f-cliente" value={clienteId} onChange={cambiar(setClienteId)}>
            <option value="">Todos</option>
            {clientes.data?.content.map((c) => (
              <option key={c.id} value={c.id}>
                {c.nombres} {c.apellidos}
              </option>
            ))}
          </Select>
        </Field>
      </div>
      {hayFiltros && (
        <Button
          variant="ghost"
          size="sm"
          onClick={() => {
            setGrupo('')
            setEstado('')
            setPrioridad('')
            setClienteId('')
            setPage(0)
          }}
        >
          Quitar filtros
        </Button>
      )}

      {isError ? (
        <EmptyState title="Error al cargar" description="No pudimos obtener las reparaciones." />
      ) : (
        <div className="border border-concrete">
          <Table className="border-0">
            <Table.Head>
              <tr>
                <Table.Th>Código</Table.Th>
                <Table.Th>Equipo</Table.Th>
                <Table.Th>Cliente</Table.Th>
                <Table.Th>Estado</Table.Th>
                <Table.Th>Prioridad</Table.Th>
                <Table.Th className="w-40">Progreso</Table.Th>
                <Table.Th>Entrega estimada</Table.Th>
              </tr>
            </Table.Head>
            <Table.Body>
              {isPending ? (
                <Table.Skeleton cols={7} rows={5} />
              ) : !data?.content.length ? (
                <Table.Empty cols={7}>
                  <EmptyState
                    borderless
                    title="No hay órdenes"
                    description={
                      hayFiltros
                        ? 'Ninguna orden coincide con los filtros.'
                        : 'Registra la primera recepción.'
                    }
                  />
                </Table.Empty>
              ) : (
                data.content.map((o) => (
                  <tr
                    key={o.id}
                    className="cursor-pointer transition-colors hover:bg-fog/50"
                    onClick={() => navigate(`/taller/reparaciones/${o.id}`)}
                  >
                    <Table.Td>
                      <Link
                        to={`/taller/reparaciones/${o.id}`}
                        className="whitespace-nowrap font-mono text-xs text-accent hover:underline"
                        onClick={(e) => e.stopPropagation()}
                      >
                        {o.codigoSeguimiento}
                      </Link>
                    </Table.Td>
                    <Table.Td className="font-bold">
                      {o.dispositivo.marca} {o.dispositivo.modelo}
                    </Table.Td>
                    <Table.Td>{o.clienteNombre}</Table.Td>
                    <Table.Td>
                      <OrderStatusBadge estado={o.estado} />
                    </Table.Td>
                    <Table.Td>
                      <PriorityBadge prioridad={o.prioridad} />
                    </Table.Td>
                    <Table.Td>
                      <ProgressBar value={o.progreso} />
                    </Table.Td>
                    <Table.Td className="whitespace-nowrap">
                      {o.fechaEntregaEstimada ? formatShortDate(o.fechaEntregaEstimada) : '—'}
                    </Table.Td>
                  </tr>
                ))
              )}
            </Table.Body>
          </Table>
          {data && (
            <Pagination
              page={data.page}
              totalPages={data.totalPages}
              totalElements={data.totalElements}
              onChange={setPage}
            />
          )}
        </div>
      )}

      <RecepcionModal
        open={recepcionOpen}
        onClose={() => setRecepcionOpen(false)}
        onCreada={(o) => navigate(`/taller/reparaciones/${o.id}`)}
      />
    </div>
  )
}
