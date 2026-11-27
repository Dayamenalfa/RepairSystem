import { useState } from 'react'
import { PackagePlus, Pencil, Plus, Search } from 'lucide-react'
import {
  Alert,
  Badge,
  Button,
  EmptyState,
  Field,
  Input,
  Skeleton,
  StockBadge,
  Table,
} from '@/components/ui'
import { CompraMaterialModal } from '@/components/taller/CompraMaterialModal'
import { MaterialFormModal } from '@/components/taller/MaterialFormModal'
import { useAlertasMateriales, useMateriales } from '@/hooks/useMateriales'
import { formatCOP } from '@/lib/formatters'
import type { Material } from '@/types'

export function TecnicoMaterialesPage() {
  const [q, setQ] = useState('')
  const { data, isPending, isError } = useMateriales(q.trim())
  const alertas = useAlertasMateriales()
  const [form, setForm] = useState<{ abierto: boolean; material: Material | null }>({
    abierto: false,
    material: null,
  })
  const [compra, setCompra] = useState<Material | null>(null)

  const abrir = (material: Material | null) => setForm({ abierto: true, material })

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
        <div>
          <h1 className="text-heading">Inventario de materiales</h1>
          <p className="mt-1 text-body-sm text-ash">
            Repuestos y consumibles. El stock baja solo al usarlos en una reparación.
          </p>
        </div>
        <Button leftIcon={<Plus size={16} />} onClick={() => abrir(null)}>
          Nuevo material
        </Button>
      </div>

      {!!alertas.data?.length && (
        <Alert variant="warning" title="Hay que reponer stock">
          {alertas.data.map((m) => `${m.nombre} (${m.stock})`).join(' · ')}
        </Alert>
      )}

      <div className="max-w-sm">
        <Field label="Buscar" htmlFor="mat-q">
          <div className="relative">
            <Search size={16} className="pointer-events-none absolute left-3 top-3.5 text-ash" />
            <Input
              id="mat-q"
              value={q}
              onChange={(e) => setQ(e.target.value)}
              placeholder="Nombre o categoría"
              className="pl-9"
            />
          </div>
        </Field>
      </div>

      {isPending ? (
        <Skeleton className="h-48 w-full" />
      ) : isError ? (
        <EmptyState title="Error al cargar" description="No pudimos obtener el inventario." />
      ) : !data.content.length ? (
        <EmptyState
          title="Sin materiales"
          description={q ? 'Ningún material coincide con la búsqueda.' : 'Crea el primer material.'}
        />
      ) : (
        <>
          {/* Escritorio: tabla */}
          <div className="hidden md:block">
            <Table>
              <Table.Head>
                <tr>
                  <Table.Th>Material</Table.Th>
                  <Table.Th>Categoría</Table.Th>
                  <Table.Th align="right">Costo unit.</Table.Th>
                  <Table.Th align="right">Stock</Table.Th>
                  <Table.Th>Estado</Table.Th>
                  <Table.Th align="right">Acciones</Table.Th>
                </tr>
              </Table.Head>
              <Table.Body>
                {data.content.map((m) => (
                  <Table.Row key={m.id}>
                    <Table.Td>
                      <span className="font-bold">{m.nombre}</span>
                      {!m.activo && <Badge className="ml-2">Inactivo</Badge>}
                    </Table.Td>
                    <Table.Td>{m.categoria}</Table.Td>
                    <Table.Td align="right">{formatCOP(m.costoUnitario)}</Table.Td>
                    <Table.Td align="right">
                      {m.stock} <span className="text-xs text-ash">/ mín. {m.stockMinimo}</span>
                    </Table.Td>
                    <Table.Td>
                      <StockBadge stock={m.stock} stockMinimo={m.stockMinimo} />
                    </Table.Td>
                    <Table.Td align="right">
                      <div className="flex justify-end gap-2">
                        <Button
                          size="sm"
                          variant="secondary"
                          leftIcon={<PackagePlus size={14} />}
                          onClick={() => setCompra(m)}
                        >
                          Compra
                        </Button>
                        <Button
                          size="sm"
                          variant="secondary"
                          leftIcon={<Pencil size={14} />}
                          onClick={() => abrir(m)}
                        >
                          Editar
                        </Button>
                      </div>
                    </Table.Td>
                  </Table.Row>
                ))}
              </Table.Body>
            </Table>
          </div>

          {/* Celular: tarjetas */}
          <ul className="space-y-3 md:hidden">
            {data.content.map((m) => (
              <li key={m.id} className="space-y-3 border border-concrete p-4">
                <div className="flex items-start justify-between gap-2">
                  <div>
                    <p className="font-bold text-carbon">{m.nombre}</p>
                    <p className="text-xs text-ash">{m.categoria}</p>
                  </div>
                  <StockBadge stock={m.stock} stockMinimo={m.stockMinimo} />
                </div>
                <p className="text-body-sm text-carbon">
                  {m.stock} en stock <span className="text-ash">(mín. {m.stockMinimo})</span> ·{' '}
                  {formatCOP(m.costoUnitario)} c/u
                  {!m.activo && ' · Inactivo'}
                </p>
                <div className="flex gap-2">
                  <Button size="sm" variant="secondary" onClick={() => setCompra(m)}>
                    Compra
                  </Button>
                  <Button size="sm" variant="secondary" onClick={() => abrir(m)}>
                    Editar
                  </Button>
                </div>
              </li>
            ))}
          </ul>
        </>
      )}

      <MaterialFormModal
        open={form.abierto}
        material={form.material}
        onClose={() => setForm({ abierto: false, material: null })}
      />
      <CompraMaterialModal material={compra} onClose={() => setCompra(null)} />
    </div>
  )
}
