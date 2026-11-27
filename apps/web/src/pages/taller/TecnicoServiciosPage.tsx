import { useState } from 'react'
import { Pencil, Plus, Power } from 'lucide-react'
import { Badge, Button, ConfirmModal, EmptyState, Skeleton, Table } from '@/components/ui'
import { ServicioFormModal } from '@/components/taller/ServicioFormModal'
import { useDesactivarServicio, useGuardarServicio, useServicios } from '@/hooks/useServicios'
import { formatCOP } from '@/lib/formatters'
import { etiquetaTipo } from '@/lib/catalogos'
import type { ServicioCatalogo } from '@/types'

export function TecnicoServiciosPage() {
  const { data, isPending, isError } = useServicios()
  const [form, setForm] = useState<{ abierto: boolean; servicio: ServicioCatalogo | null }>({
    abierto: false,
    servicio: null,
  })
  const [aDesactivar, setADesactivar] = useState<ServicioCatalogo | null>(null)
  const desactivar = useDesactivarServicio()
  const reactivar = useGuardarServicio()

  const reactivarServicio = (s: ServicioCatalogo) =>
    reactivar.mutate({
      id: s.id,
      data: {
        tipoDispositivo: s.tipoDispositivo,
        marca: s.marca,
        modelo: s.modelo,
        problema: s.problema,
        horasEstimadas: s.horasEstimadas,
        materiales: s.materiales.map((m) => ({ materialId: m.materialId, cantidad: m.cantidad })),
        activo: true,
      },
    })

  const equipo = (s: ServicioCatalogo) =>
    `${etiquetaTipo(s.tipoDispositivo)} · ${s.marca} ${s.modelo ?? '(cualquier modelo)'}`

  const acciones = (s: ServicioCatalogo) => (
    <div className="flex flex-wrap gap-2">
      <Button
        size="sm"
        variant="secondary"
        leftIcon={<Pencil size={14} />}
        onClick={() => setForm({ abierto: true, servicio: s })}
      >
        Editar
      </Button>
      {s.activo ? (
        <Button
          size="sm"
          variant="secondary"
          leftIcon={<Power size={14} />}
          onClick={() => setADesactivar(s)}
        >
          Desactivar
        </Button>
      ) : (
        <Button
          size="sm"
          variant="secondary"
          leftIcon={<Power size={14} />}
          loading={reactivar.isPending}
          onClick={() => reactivarServicio(s)}
        >
          Reactivar
        </Button>
      )}
    </div>
  )

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
        <div>
          <h1 className="text-heading">Catálogo de servicios</h1>
          <p className="mt-1 text-body-sm text-ash">
            Con estos servicios las cotizaciones se calculan solas: tarifa × horas + materiales +
            margen.
          </p>
        </div>
        <Button
          leftIcon={<Plus size={16} />}
          onClick={() => setForm({ abierto: true, servicio: null })}
        >
          Nuevo servicio
        </Button>
      </div>

      {isPending ? (
        <Skeleton className="h-48 w-full" />
      ) : isError ? (
        <EmptyState title="Error al cargar" description="No pudimos obtener el catálogo." />
      ) : !data.length ? (
        <EmptyState
          title="Aún no hay servicios"
          description="Crea el primero para que los clientes reciban cotizaciones automáticas."
        />
      ) : (
        <>
          <div className="hidden md:block">
            <Table>
              <Table.Head>
                <tr>
                  <Table.Th>Equipo</Table.Th>
                  <Table.Th>Problema</Table.Th>
                  <Table.Th align="right">Horas</Table.Th>
                  <Table.Th align="right">Materiales</Table.Th>
                  <Table.Th>Estado</Table.Th>
                  <Table.Th align="right">Acciones</Table.Th>
                </tr>
              </Table.Head>
              <Table.Body>
                {data.map((s) => (
                  <Table.Row key={s.id}>
                    <Table.Td>{equipo(s)}</Table.Td>
                    <Table.Td className="font-bold">{s.problema}</Table.Td>
                    <Table.Td align="right">{s.horasEstimadas}</Table.Td>
                    <Table.Td align="right">{formatCOP(s.costoMateriales)}</Table.Td>
                    <Table.Td>
                      <Badge variant={s.activo ? 'success' : 'neutral'}>
                        {s.activo ? 'Activo' : 'Inactivo'}
                      </Badge>
                    </Table.Td>
                    <Table.Td align="right">
                      <div className="flex justify-end">{acciones(s)}</div>
                    </Table.Td>
                  </Table.Row>
                ))}
              </Table.Body>
            </Table>
          </div>
          <ul className="space-y-3 md:hidden">
            {data.map((s) => (
              <li key={s.id} className="space-y-3 border border-concrete p-4">
                <div className="flex items-start justify-between gap-2">
                  <div>
                    <p className="font-bold text-carbon">{s.problema}</p>
                    <p className="text-xs text-ash">{equipo(s)}</p>
                  </div>
                  <Badge variant={s.activo ? 'success' : 'neutral'}>
                    {s.activo ? 'Activo' : 'Inactivo'}
                  </Badge>
                </div>
                <p className="text-body-sm text-carbon">
                  {s.horasEstimadas} h · materiales {formatCOP(s.costoMateriales)}
                </p>
                {acciones(s)}
              </li>
            ))}
          </ul>
        </>
      )}

      <ServicioFormModal
        open={form.abierto}
        servicio={form.servicio}
        onClose={() => setForm({ abierto: false, servicio: null })}
      />
      <ConfirmModal
        open={!!aDesactivar}
        onClose={() => setADesactivar(null)}
        title="Desactivar servicio"
        message={`"${aDesactivar?.problema ?? ''}" dejará de calcular cotizaciones automáticas. Las cotizaciones ya hechas no se pierden y puedes reactivarlo cuando quieras.`}
        confirmLabel="Desactivar"
        confirmVariant="danger"
        loading={desactivar.isPending}
        onConfirm={() =>
          aDesactivar &&
          desactivar.mutate(aDesactivar.id, { onSuccess: () => setADesactivar(null) })
        }
      />
    </div>
  )
}
