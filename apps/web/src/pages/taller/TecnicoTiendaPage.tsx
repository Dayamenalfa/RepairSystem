import { useState } from 'react'
import { ExternalLink, Pencil, Plus, Search, Trash2 } from 'lucide-react'
import {
  Badge,
  Button,
  ConfirmModal,
  EmptyState,
  Field,
  Input,
  Skeleton,
  Table,
} from '@/components/ui'
import { EnlaceFormModal } from '@/components/taller/EnlaceFormModal'
import { useEliminarEnlace, useEnlacesTienda } from '@/hooks/useTienda'
import { CATEGORIAS_TIENDA } from '@/lib/catalogos'
import type { EnlaceTienda } from '@/types'

const categoria = (id: string) => CATEGORIAS_TIENDA.find((c) => c.id === id)?.label ?? id

export function TecnicoTiendaPage() {
  const [q, setQ] = useState('')
  const { data, isPending, isError } = useEnlacesTienda({ q: q.trim() || undefined })
  const [form, setForm] = useState<{ abierto: boolean; enlace: EnlaceTienda | null }>({
    abierto: false,
    enlace: null,
  })
  const [aEliminar, setAEliminar] = useState<EnlaceTienda | null>(null)
  const eliminar = useEliminarEnlace()

  const acciones = (e: EnlaceTienda) => (
    <div className="flex flex-wrap gap-2">
      <a
        href={e.url}
        target="_blank"
        rel="noopener noreferrer"
        className="inline-flex items-center gap-1 border border-carbon px-3 py-1.5 text-xs font-medium text-carbon hover:bg-carbon hover:text-canvas"
      >
        Abrir <ExternalLink size={12} />
        <span className="sr-only"> (se abre en otra pestaña)</span>
      </a>
      <Button
        size="sm"
        variant="secondary"
        leftIcon={<Pencil size={14} />}
        onClick={() => setForm({ abierto: true, enlace: e })}
      >
        Editar
      </Button>
      <Button
        size="sm"
        variant="secondary"
        leftIcon={<Trash2 size={14} />}
        onClick={() => setAEliminar(e)}
      >
        Eliminar
      </Button>
    </div>
  )

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
        <div>
          <h1 className="text-heading">Tienda</h1>
          <p className="mt-1 text-body-sm text-ash">
            Enlaces de repuestos y accesorios que ven tus clientes.
          </p>
        </div>
        <Button
          leftIcon={<Plus size={16} />}
          onClick={() => setForm({ abierto: true, enlace: null })}
        >
          Nuevo enlace
        </Button>
      </div>

      <div className="max-w-sm">
        <Field label="Buscar" htmlFor="ti-q">
          <div className="relative">
            <Search size={16} className="pointer-events-none absolute left-3 top-3.5 text-ash" />
            <Input
              id="ti-q"
              value={q}
              onChange={(e) => setQ(e.target.value)}
              placeholder="Nombre, marca, modelo o tienda"
              className="pl-9"
            />
          </div>
        </Field>
      </div>

      {isPending ? (
        <Skeleton className="h-48 w-full" />
      ) : isError ? (
        <EmptyState title="Error al cargar" description="No pudimos obtener los enlaces." />
      ) : !data.length ? (
        <EmptyState
          title="Sin enlaces"
          description={q ? 'Nada coincide con la búsqueda.' : 'Agrega el primero.'}
        />
      ) : (
        <>
          <div className="hidden md:block">
            <Table>
              <Table.Head>
                <tr>
                  <Table.Th>Producto</Table.Th>
                  <Table.Th>Marca / modelo</Table.Th>
                  <Table.Th>Categoría</Table.Th>
                  <Table.Th>Tienda</Table.Th>
                  <Table.Th align="right">Acciones</Table.Th>
                </tr>
              </Table.Head>
              <Table.Body>
                {data.map((e) => (
                  <Table.Row key={e.id}>
                    <Table.Td className="font-bold">{e.nombre}</Table.Td>
                    <Table.Td>
                      {e.marca}
                      {e.modelo ? (
                        ` ${e.modelo}`
                      ) : (
                        <span className="text-ash"> · toda la marca</span>
                      )}
                    </Table.Td>
                    <Table.Td>
                      <Badge>{categoria(e.categoria)}</Badge>
                    </Table.Td>
                    <Table.Td>{e.tienda}</Table.Td>
                    <Table.Td align="right">
                      <div className="flex justify-end">{acciones(e)}</div>
                    </Table.Td>
                  </Table.Row>
                ))}
              </Table.Body>
            </Table>
          </div>
          <ul className="space-y-3 md:hidden">
            {data.map((e) => (
              <li key={e.id} className="space-y-3 border border-concrete p-4">
                <div className="flex items-start justify-between gap-2">
                  <p className="font-bold text-carbon">{e.nombre}</p>
                  <Badge>{categoria(e.categoria)}</Badge>
                </div>
                <p className="text-body-sm text-ash">
                  {e.marca} {e.modelo ?? '(toda la marca)'} · {e.tienda}
                </p>
                {acciones(e)}
              </li>
            ))}
          </ul>
        </>
      )}

      <EnlaceFormModal
        open={form.abierto}
        enlace={form.enlace}
        onClose={() => setForm({ abierto: false, enlace: null })}
      />
      <ConfirmModal
        open={!!aEliminar}
        onClose={() => setAEliminar(null)}
        title="Eliminar enlace"
        message={`"${aEliminar?.nombre ?? ''}" dejará de verse en la tienda de tus clientes.`}
        confirmLabel="Eliminar"
        confirmVariant="danger"
        loading={eliminar.isPending}
        onConfirm={() =>
          aEliminar && eliminar.mutate(aEliminar.id, { onSuccess: () => setAEliminar(null) })
        }
      />
    </div>
  )
}
