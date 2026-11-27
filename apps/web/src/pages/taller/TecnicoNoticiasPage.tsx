import { useState } from 'react'
import { Pencil, Plus, Trash2 } from 'lucide-react'
import { Badge, Button, Card, ConfirmModal, EmptyState, Skeleton } from '@/components/ui'
import { NoticiaFormModal } from '@/components/taller/NoticiaFormModal'
import { useEliminarNoticia, useNoticias } from '@/hooks/useNoticias'
import { formatFecha } from '@/lib/formatters'
import { TIPOS_NOTICIA } from '@/lib/catalogos'
import type { Noticia } from '@/types'

export function TecnicoNoticiasPage() {
  const { data, isPending, isError } = useNoticias()
  const [form, setForm] = useState<{ abierto: boolean; noticia: Noticia | null }>({
    abierto: false,
    noticia: null,
  })
  const [aEliminar, setAEliminar] = useState<Noticia | null>(null)
  const eliminar = useEliminarNoticia()

  return (
    <div className="max-w-4xl space-y-6">
      <div className="flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
        <div>
          <h1 className="text-heading">Noticias y promociones</h1>
          <p className="mt-1 text-body-sm text-ash">
            Lo que publiques aparece en el inicio de tus clientes.
          </p>
        </div>
        <Button
          leftIcon={<Plus size={16} />}
          onClick={() => setForm({ abierto: true, noticia: null })}
        >
          Nueva noticia
        </Button>
      </div>

      {isPending ? (
        <Skeleton className="h-40 w-full" />
      ) : isError ? (
        <EmptyState title="Error al cargar" description="No pudimos obtener las noticias." />
      ) : !data.length ? (
        <EmptyState
          title="Aún no publicas noticias"
          description="Crea la primera para tus clientes."
        />
      ) : (
        <ul className="space-y-4">
          {data.map((n) => (
            <li key={n.id}>
              <Card className="space-y-3">
                <div className="flex flex-wrap items-start justify-between gap-2">
                  <div>
                    <p className="font-bold text-carbon">{n.titulo}</p>
                    <p className="text-xs text-ash">
                      Publicada el {formatFecha(n.publicadaDesde)}
                      {n.vigenteHasta
                        ? ` · vence el ${formatFecha(n.vigenteHasta)}`
                        : ' · sin vencimiento'}
                    </p>
                  </div>
                  <div className="flex gap-2">
                    <Badge>{TIPOS_NOTICIA.find((t) => t.id === n.tipo)?.label ?? n.tipo}</Badge>
                    <Badge variant={n.vigente ? 'success' : 'neutral'}>
                      {n.vigente ? 'Visible' : 'Vencida'}
                    </Badge>
                  </div>
                </div>
                <p className="whitespace-pre-wrap text-body-sm text-carbon">{n.texto}</p>
                {n.enlace && (
                  <a
                    href={n.enlace}
                    target="_blank"
                    rel="noopener noreferrer"
                    className="break-all text-body-sm font-bold text-accent hover:underline"
                  >
                    {n.enlace}
                  </a>
                )}
                <div className="flex gap-2">
                  <Button
                    size="sm"
                    variant="secondary"
                    leftIcon={<Pencil size={14} />}
                    onClick={() => setForm({ abierto: true, noticia: n })}
                  >
                    Editar
                  </Button>
                  <Button
                    size="sm"
                    variant="secondary"
                    leftIcon={<Trash2 size={14} />}
                    onClick={() => setAEliminar(n)}
                  >
                    Eliminar
                  </Button>
                </div>
              </Card>
            </li>
          ))}
        </ul>
      )}

      <NoticiaFormModal
        open={form.abierto}
        noticia={form.noticia}
        onClose={() => setForm({ abierto: false, noticia: null })}
      />
      <ConfirmModal
        open={!!aEliminar}
        onClose={() => setAEliminar(null)}
        title="Eliminar noticia"
        message={`"${aEliminar?.titulo ?? ''}" dejará de verse para tus clientes.`}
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
