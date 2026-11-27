import { useEffect } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { Alert, Button, Checkbox, Field, Input, Modal } from '@/components/ui'
import { useGuardarMaterial } from '@/hooks/useMateriales'
import { mensajeError } from '@/lib/errores'
import { materialSchema, type MaterialFormValues } from '@/lib/schemas'
import type { Material } from '@/types'

interface Props {
  open: boolean
  onClose: () => void
  /** Si viene un material se edita; si no, se crea uno nuevo. */
  material?: Material | null
}

const VACIO: MaterialFormValues = {
  nombre: '',
  categoria: '',
  unidad: 'unidad',
  costoUnitario: '',
  stock: '0',
  stockMinimo: '1',
  activo: true,
}

export function MaterialFormModal({ open, onClose, material }: Props) {
  const {
    register,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm<MaterialFormValues>({ resolver: zodResolver(materialSchema), defaultValues: VACIO })
  const guardar = useGuardarMaterial()

  useEffect(() => {
    if (!open) return
    guardar.reset()
    reset(
      material
        ? {
            nombre: material.nombre,
            categoria: material.categoria,
            unidad: material.unidad,
            costoUnitario: String(material.costoUnitario),
            stock: String(material.stock),
            stockMinimo: String(material.stockMinimo),
            activo: material.activo,
          }
        : VACIO,
    )
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [open, material, reset])

  const onSubmit = (v: MaterialFormValues) =>
    guardar.mutate(
      {
        id: material?.id,
        data: {
          nombre: v.nombre.trim(),
          categoria: v.categoria.trim(),
          unidad: v.unidad.trim() || undefined,
          costoUnitario: Number(v.costoUnitario),
          // El stock solo se usa al crear: después cambia con compras y con el uso en órdenes.
          stock: material ? undefined : Number(v.stock || 0),
          stockMinimo: Number(v.stockMinimo),
          activo: v.activo,
        },
      },
      { onSuccess: onClose },
    )

  return (
    <Modal
      open={open}
      onClose={onClose}
      size="sm"
      title={material ? 'Editar material' : 'Nuevo material'}
    >
      <form onSubmit={handleSubmit(onSubmit)} className="space-y-4" noValidate>
        {guardar.isError && <Alert variant="danger">{mensajeError(guardar.error)}</Alert>}
        <Field label="Nombre" htmlFor="mf-nombre" required error={errors.nombre?.message}>
          <Input id="mf-nombre" {...register('nombre')} />
        </Field>
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          <Field label="Categoría" htmlFor="mf-cat" required error={errors.categoria?.message}>
            <Input id="mf-cat" {...register('categoria')} placeholder="Pantallas, baterías…" />
          </Field>
          <Field label="Unidad" htmlFor="mf-unidad" error={errors.unidad?.message}>
            <Input id="mf-unidad" {...register('unidad')} />
          </Field>
        </div>
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          <Field
            label="Costo unitario (COP)"
            htmlFor="mf-costo"
            required
            error={errors.costoUnitario?.message}
          >
            <Input id="mf-costo" inputMode="decimal" {...register('costoUnitario')} />
          </Field>
          <Field
            label="Stock mínimo"
            htmlFor="mf-min"
            required
            hint="Avisamos cuando baje de aquí."
            error={errors.stockMinimo?.message}
          >
            <Input id="mf-min" inputMode="numeric" {...register('stockMinimo')} />
          </Field>
        </div>
        {material ? (
          <p className="text-xs text-ash">
            El stock actual ({material.stock}) cambia con compras y con el uso en reparaciones.
          </p>
        ) : (
          <Field label="Stock inicial" htmlFor="mf-stock" error={errors.stock?.message}>
            <Input id="mf-stock" inputMode="numeric" {...register('stock')} />
          </Field>
        )}
        <Checkbox label="Material activo" {...register('activo')} />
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
