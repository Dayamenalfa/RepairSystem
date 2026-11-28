import { useEffect } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { Alert, Button, Field, Input, Modal, Select } from '@/components/ui'
import { useGuardarEnlace } from '@/hooks/useTienda'
import { mensajeError } from '@/lib/errores'
import { enlaceTiendaSchema, type EnlaceTiendaFormValues } from '@/lib/schemas'
import { CATEGORIAS_TIENDA } from '@/lib/catalogos'
import type { EnlaceTienda } from '@/types'

interface Props {
  open: boolean
  onClose: () => void
  enlace?: EnlaceTienda | null
}

const VACIO: EnlaceTiendaFormValues = {
  marca: '',
  modelo: '',
  categoria: 'OTROS',
  nombre: '',
  url: '',
  tienda: '',
}

export function EnlaceFormModal({ open, onClose, enlace }: Props) {
  const {
    register,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm<EnlaceTiendaFormValues>({
    resolver: zodResolver(enlaceTiendaSchema),
    defaultValues: VACIO,
  })
  const guardar = useGuardarEnlace()

  useEffect(() => {
    if (!open) return
    guardar.reset()
    reset(
      enlace
        ? {
            marca: enlace.marca,
            modelo: enlace.modelo ?? '',
            categoria: enlace.categoria,
            nombre: enlace.nombre,
            url: enlace.url,
            tienda: enlace.tienda,
          }
        : VACIO,
    )
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [open, enlace, reset])

  return (
    <Modal
      open={open}
      onClose={onClose}
      size="sm"
      title={enlace ? 'Editar enlace' : 'Nuevo enlace'}
    >
      <form
        onSubmit={handleSubmit((v) =>
          guardar.mutate(
            {
              id: enlace?.id,
              data: {
                marca: v.marca.trim(),
                modelo: v.modelo.trim() || undefined,
                categoria: v.categoria,
                nombre: v.nombre.trim(),
                url: v.url.trim(),
                tienda: v.tienda.trim(),
              },
            },
            { onSuccess: onClose },
          ),
        )}
        className="space-y-4"
        noValidate
      >
        {guardar.isError && <Alert variant="danger">{mensajeError(guardar.error)}</Alert>}
        <Field
          label="Nombre del producto"
          htmlFor="ef-nombre"
          required
          error={errors.nombre?.message}
        >
          <Input id="ef-nombre" {...register('nombre')} />
        </Field>
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          <Field label="Marca" htmlFor="ef-marca" required error={errors.marca?.message}>
            <Input id="ef-marca" {...register('marca')} />
          </Field>
          <Field
            label="Modelo"
            htmlFor="ef-modelo"
            hint="Vacío = sirve para toda la marca"
            error={errors.modelo?.message}
          >
            <Input id="ef-modelo" {...register('modelo')} />
          </Field>
        </div>
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          <Field label="Categoría" htmlFor="ef-cat">
            <Select id="ef-cat" {...register('categoria')}>
              {CATEGORIAS_TIENDA.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.label}
                </option>
              ))}
            </Select>
          </Field>
          <Field label="Tienda" htmlFor="ef-tienda" required error={errors.tienda?.message}>
            <Input id="ef-tienda" {...register('tienda')} />
          </Field>
        </div>
        <Field label="Enlace" htmlFor="ef-url" required error={errors.url?.message}>
          <Input id="ef-url" inputMode="url" placeholder="https://…" {...register('url')} />
        </Field>
        <div className="flex justify-end gap-2 pt-2">
          <Button type="button" variant="secondary" onClick={onClose} disabled={guardar.isPending}>
            Cancelar
          </Button>
          <Button type="submit" loading={guardar.isPending}>
            Guardar
          </Button>
        </div>
      </form>
    </Modal>
  )
}
