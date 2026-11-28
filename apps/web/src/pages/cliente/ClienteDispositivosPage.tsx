import { useState } from 'react'
import { Plus, Pencil, Trash2 } from 'lucide-react'
import { Button, Card, EmptyState, Skeleton, ConfirmModal } from '@/components/ui'
import { useDispositivos, useEliminarDispositivo } from '@/hooks/useDispositivos'
import type { Dispositivo } from '@/types'
import { DispositivoFormModal } from '@/components/cliente/DispositivoFormModal'

export function ClienteDispositivosPage() {
  const { data: dispositivos, isPending, isError } = useDispositivos()
  const eliminar = useEliminarDispositivo()

  const [modalOpen, setModalOpen] = useState(false)
  const [dispositivoAEditar, setDispositivoAEditar] = useState<Dispositivo | null>(null)
  const [idAEliminar, setIdAEliminar] = useState<number | null>(null)

  const handleAbrirCrear = () => {
    setDispositivoAEditar(null)
    setModalOpen(true)
  }
  const handleAbrirEditar = (d: Dispositivo) => {
    setDispositivoAEditar(d)
    setModalOpen(true)
  }

  const handleEliminar = () => {
    if (idAEliminar) {
      eliminar.mutate(idAEliminar, { onSettled: () => setIdAEliminar(null) })
    }
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row justify-between items-start sm:items-center gap-4 border-b border-concrete pb-4">
        <div>
          <h1 className="text-heading">Mis dispositivos</h1>
          <p className="text-body-sm text-ash mt-1">Equipos registrados a tu nombre.</p>
        </div>
        <Button onClick={handleAbrirCrear}>
          <Plus size={18} className="mr-2" /> Agregar dispositivo
        </Button>
      </div>

      {isPending ? (
        <Skeleton className="h-40 w-full" />
      ) : isError ? (
        <EmptyState title="Error al cargar" description="No pudimos obtener tus dispositivos." />
      ) : !dispositivos?.length ? (
        <EmptyState
          title="No tienes dispositivos"
          description="Agrega uno para poder cotizar reparaciones."
        />
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
          {dispositivos.map((d) => (
            <Card key={d.id} className="p-6 flex flex-col justify-between h-full">
              <div>
                <div className="flex justify-between items-start mb-2">
                  <span className="text-xs font-bold text-ash uppercase tracking-wider">
                    {d.tipo}
                  </span>
                  <div className="flex gap-2">
                    <button
                      onClick={() => handleAbrirEditar(d)}
                      className="text-ash hover:text-carbon p-1"
                      aria-label="Editar"
                    >
                      <Pencil size={16} />
                    </button>
                    <button
                      onClick={() => setIdAEliminar(d.id)}
                      className="text-ash hover:text-status-danger p-1"
                      aria-label="Eliminar"
                    >
                      <Trash2 size={16} />
                    </button>
                  </div>
                </div>
                <h2 className="text-body font-bold text-carbon">
                  {d.marca} {d.modelo}
                </h2>
                {d.serial && (
                  <p className="text-body-sm text-ash mt-1 font-mono">S/N: {d.serial}</p>
                )}
                {d.descripcion && (
                  <p className="text-body-sm text-ash mt-2 line-clamp-2">{d.descripcion}</p>
                )}
              </div>
            </Card>
          ))}
        </div>
      )}

      <DispositivoFormModal
        isOpen={modalOpen}
        onClose={() => setModalOpen(false)}
        dispositivoAEditar={dispositivoAEditar}
      />

      <ConfirmModal
        open={!!idAEliminar}
        onClose={() => setIdAEliminar(null)}
        onConfirm={handleEliminar}
        title="Eliminar dispositivo"
        message="¿Estás seguro de eliminar este dispositivo? Si tiene reparaciones, no podrá borrarse."
        confirmLabel="Eliminar"
        confirmVariant="danger"
        loading={eliminar.isPending}
      />
    </div>
  )
}
