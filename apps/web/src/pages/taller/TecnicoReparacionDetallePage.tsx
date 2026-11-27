import { useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { ArrowLeft, Pencil, Plus } from 'lucide-react'
import {
  Alert,
  Button,
  Card,
  EmptyState,
  OrderStatusBadge,
  Select,
  Skeleton,
  Table,
  Timeline,
} from '@/components/ui'
import { CambiarEstadoModal } from '@/components/taller/CambiarEstadoModal'
import { CostosModal } from '@/components/taller/CostosModal'
import { FotosOrden } from '@/components/taller/FotosOrden'
import { MaterialUsadoModal } from '@/components/taller/MaterialUsadoModal'
import { PagoModal } from '@/components/taller/PagoModal'
import { useCambiarPrioridad, useOrdenDetalle } from '@/hooks/useOrdenes'
import { mensajeError } from '@/lib/errores'
import { formatCOP, formatFecha } from '@/lib/formatters'
import {
  ESTADO_LABEL,
  PRIORIDADES,
  PRIORIDAD_LABEL,
  TRANSICIONES,
  ordenCerrada,
} from '@/lib/ordenEstados'
import type { EstadoOrden, Prioridad } from '@/types'

function Seccion({
  titulo,
  accion,
  children,
}: {
  titulo: string
  accion?: React.ReactNode
  children: React.ReactNode
}) {
  return (
    <Card>
      <div className="mb-4 flex items-center justify-between gap-2 border-b border-concrete pb-2">
        <h2 className="text-body font-bold text-carbon">{titulo}</h2>
        {accion}
      </div>
      {children}
    </Card>
  )
}

export function TecnicoReparacionDetallePage() {
  const { id } = useParams()
  const ordenId = Number(id)
  const { data: orden, isPending, isError } = useOrdenDetalle(ordenId)
  const prioridad = useCambiarPrioridad(ordenId)

  const [destino, setDestino] = useState<EstadoOrden | null>(null)
  const [costosOpen, setCostosOpen] = useState(false)
  const [materialOpen, setMaterialOpen] = useState(false)
  const [pagoOpen, setPagoOpen] = useState(false)

  if (isPending) return <Skeleton className="h-96 w-full" />
  if (isError || !orden)
    return <EmptyState title="No encontrada" description="La orden no existe." />

  const cerrada = ordenCerrada(orden.estado)
  const siguientes = TRANSICIONES[orden.estado]
  const avanzar = siguientes.filter((s) => s !== 'CANCELADO')
  const puedeCancelar = siguientes.includes('CANCELADO')
  const abonado = orden.total - orden.saldoPendiente

  return (
    <div className="max-w-6xl space-y-8">
      <div>
        <Link
          to="/taller/reparaciones"
          className="mb-4 inline-flex items-center text-body-sm text-ash hover:text-carbon"
        >
          <ArrowLeft size={16} className="mr-1" /> Volver a reparaciones
        </Link>
        <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-start">
          <div>
            <h1 className="mb-1 text-heading">
              {orden.dispositivo.marca} {orden.dispositivo.modelo}
            </h1>
            <p className="font-mono text-body-sm text-ash">{orden.codigoSeguimiento}</p>
            <p className="mt-1 text-body-sm text-carbon">{orden.clienteNombre}</p>
          </div>
          <div className="flex flex-col gap-3 sm:items-end">
            <OrderStatusBadge estado={orden.estado} />
            <div className="flex items-center gap-2">
              <label htmlFor="det-prioridad" className="text-body-sm text-ash">
                Prioridad
              </label>
              <div className="w-36">
                <Select
                  id="det-prioridad"
                  value={orden.prioridad}
                  disabled={cerrada || prioridad.isPending}
                  onChange={(e) => prioridad.mutate(e.target.value as Prioridad)}
                >
                  {PRIORIDADES.map((p) => (
                    <option key={p} value={p}>
                      {PRIORIDAD_LABEL[p]}
                    </option>
                  ))}
                </Select>
              </div>
            </div>
          </div>
        </div>
        {prioridad.isError && (
          <Alert variant="danger" className="mt-4">
            {mensajeError(prioridad.error)}
          </Alert>
        )}
      </div>

      {orden.estado === 'ESPERANDO_APROBACION' && (
        <Alert variant="warning" title="Esperando la respuesta del cliente">
          El cliente debe aprobar o rechazar el costo antes de pasar a reparación.
        </Alert>
      )}

      {!cerrada && (
        <Card>
          <h2 className="mb-3 text-body font-bold text-carbon">Cambiar estado</h2>
          <div className="flex flex-wrap gap-2">
            {avanzar.map((s) => (
              <Button key={s} variant="primary" size="sm" onClick={() => setDestino(s)}>
                Pasar a «{ESTADO_LABEL[s]}»
              </Button>
            ))}
            {puedeCancelar && (
              <Button variant="danger" size="sm" onClick={() => setDestino('CANCELADO')}>
                Cancelar orden
              </Button>
            )}
          </div>
        </Card>
      )}

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-3">
        <div className="space-y-6 lg:col-span-2">
          <Seccion titulo="Equipo y falla">
            <dl className="grid grid-cols-1 gap-4 text-body-sm sm:grid-cols-3">
              <div>
                <dt className="text-ash">Tipo</dt>
                <dd className="font-bold text-carbon">{orden.dispositivo.tipo}</dd>
              </div>
              <div>
                <dt className="text-ash">Serial</dt>
                <dd className="font-mono font-bold text-carbon">
                  {orden.dispositivo.serial || '—'}
                </dd>
              </div>
              <div>
                <dt className="text-ash">Garantía</dt>
                <dd className="font-bold text-carbon">{orden.garantiaDias} días</dd>
              </div>
              <div className="sm:col-span-3">
                <dt className="text-ash">Falla reportada</dt>
                <dd className="mt-1 text-carbon">{orden.fallaReportada}</dd>
              </div>
              <div className="sm:col-span-3">
                <dt className="text-ash">Diagnóstico</dt>
                <dd className="mt-1 text-carbon">
                  {orden.diagnostico || 'Aún sin diagnóstico. Se agrega al cambiar de estado.'}
                </dd>
              </div>
            </dl>
          </Seccion>

          <Seccion
            titulo="Materiales usados"
            accion={
              !cerrada && (
                <Button
                  variant="secondary"
                  size="sm"
                  leftIcon={<Plus size={14} />}
                  onClick={() => setMaterialOpen(true)}
                >
                  Agregar
                </Button>
              )
            }
          >
            {!orden.materiales.length ? (
              <p className="text-body-sm text-ash">Todavía no se han usado materiales.</p>
            ) : (
              <Table className="!min-w-[420px]">
                <Table.Head>
                  <tr>
                    <Table.Th>Material</Table.Th>
                    <Table.Th align="right">Cant.</Table.Th>
                    <Table.Th align="right">Unitario</Table.Th>
                    <Table.Th align="right">Subtotal</Table.Th>
                  </tr>
                </Table.Head>
                <Table.Body>
                  {orden.materiales.map((m) => (
                    <Table.Row key={m.materialId}>
                      <Table.Td>{m.nombre}</Table.Td>
                      <Table.Td align="right">{m.cantidad}</Table.Td>
                      <Table.Td align="right">{formatCOP(m.costoUnitario)}</Table.Td>
                      <Table.Td align="right" className="font-bold">
                        {formatCOP(m.cantidad * m.costoUnitario)}
                      </Table.Td>
                    </Table.Row>
                  ))}
                </Table.Body>
              </Table>
            )}
          </Seccion>

          <Seccion titulo="Fotos">
            <FotosOrden ordenId={orden.id} fotos={orden.fotos} />
          </Seccion>
        </div>

        <div className="space-y-6">
          <Seccion
            titulo="Costos"
            accion={
              !cerrada && (
                <Button
                  variant="ghost"
                  size="sm"
                  leftIcon={<Pencil size={14} />}
                  onClick={() => setCostosOpen(true)}
                >
                  Editar
                </Button>
              )
            }
          >
            <div className="space-y-2 text-body-sm">
              <div className="flex justify-between text-ash">
                <span>Horas estimadas</span>
                <span>{orden.horasEstimadas} h</span>
              </div>
              <div className="flex justify-between text-ash">
                <span>Mano de obra</span>
                <span>{formatCOP(orden.costoManoObra)}</span>
              </div>
              <div className="flex justify-between text-ash">
                <span>Materiales</span>
                <span>{formatCOP(orden.costoMateriales)}</span>
              </div>
              <div className="flex justify-between border-t border-concrete pt-2 font-bold text-carbon">
                <span>Total</span>
                <span>{formatCOP(orden.total)}</span>
              </div>
              <div className="flex justify-between font-bold text-status-success">
                <span>Abonado</span>
                <span>{formatCOP(abonado)}</span>
              </div>
              <div className="flex justify-between font-bold text-status-danger">
                <span>Saldo pendiente</span>
                <span>{formatCOP(orden.saldoPendiente)}</span>
              </div>
              <div className="flex justify-between gap-4 pt-2 text-ash">
                <span>Entrega estimada</span>
                <span>{formatFecha(orden.fechaEntregaEstimada)}</span>
              </div>
            </div>
          </Seccion>

          <Seccion
            titulo="Abonos"
            accion={
              orden.estado !== 'CANCELADO' &&
              orden.saldoPendiente > 0 && (
                <Button
                  variant="secondary"
                  size="sm"
                  leftIcon={<Plus size={14} />}
                  onClick={() => setPagoOpen(true)}
                >
                  Abono
                </Button>
              )
            }
          >
            {!orden.pagos.length ? (
              <p className="text-body-sm text-ash">Sin abonos registrados.</p>
            ) : (
              <ul className="space-y-2">
                {orden.pagos.map((p) => (
                  <li key={p.id} className="flex justify-between gap-2 text-body-sm">
                    <span className="text-ash">
                      {formatFecha(p.fecha)} ·{' '}
                      {p.metodo === 'EFECTIVO' ? 'Efectivo' : 'Transferencia'}
                    </span>
                    <span className="font-bold text-carbon">{formatCOP(p.monto)}</span>
                  </li>
                ))}
              </ul>
            )}
          </Seccion>

          <Seccion titulo="Línea de tiempo">
            <Timeline pasos={orden.lineaTiempo} />
          </Seccion>
        </div>
      </div>

      <CambiarEstadoModal
        ordenId={orden.id}
        destino={destino}
        diagnosticoActual={orden.diagnostico}
        onClose={() => setDestino(null)}
      />
      <CostosModal
        open={costosOpen}
        onClose={() => setCostosOpen(false)}
        ordenId={orden.id}
        horasEstimadas={orden.horasEstimadas}
        costoManoObra={orden.costoManoObra}
      />
      <MaterialUsadoModal
        open={materialOpen}
        onClose={() => setMaterialOpen(false)}
        ordenId={orden.id}
      />
      <PagoModal
        open={pagoOpen}
        onClose={() => setPagoOpen(false)}
        ordenId={orden.id}
        saldoPendiente={orden.saldoPendiente}
      />
    </div>
  )
}
