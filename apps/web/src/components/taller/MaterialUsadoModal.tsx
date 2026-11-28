import { useEffect } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { Alert, Button, Field, Input, Modal, Select } from '@/components/ui'
import { useMateriales } from '@/hooks/useMateriales'
import { useUsarMaterial } from '@/hooks/useOrdenes'
import { formatCOP } from '@/lib/formatters'
import { mensajeError } from '@/lib/errores'
import { materialUsadoSchema, type MaterialUsadoFormValues } from '@/lib/schemas'

interface Props {
  open: boolean
  onClose: () => void
  ordenId: number
}

export function MaterialUsadoModal({ open, onClose, ordenId }: Props) {
  const {
    register,
    handleSubmit,
    reset,
    watch,
    formState: { errors },
  } = useForm<MaterialUsadoFormValues>({
    resolver: zodResolver(materialUsadoSchema),
    defaultValues: { materialId: '', cantidad: '1' },
  })
  const materiales = useMateriales()
  const usar = useUsarMaterial(ordenId)
  const elegido = materiales.data?.content.find((m) => String(m.id) === watch('materialId'))

  useEffect(() => {
    if (open) {
      reset({ materialId: '', cantidad: '1' })
      usar.reset()
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [open, reset])

  const onSubmit = (v: MaterialUsadoFormValues) =>
    usar.mutate(
      { materialId: Number(v.materialId), cantidad: Number(v.cantidad) },
      { onSuccess: onClose },
    )

  return (
    <Modal open={open} onClose={onClose} size="sm" title="Agregar material usado">
      <form onSubmit={handleSubmit(onSubmit)} className="space-y-4" noValidate>
        {usar.isError && <Alert variant="danger">{mensajeError(usar.error)}</Alert>}
        <Field label="Material" htmlFor="mat-id" required error={errors.materialId?.message}>
          <Select id="mat-id" {...register('materialId')}>
            <option value="">
              {materiales.isPending ? 'Cargando…' : 'Selecciona un material'}
            </option>
            {materiales.data?.content
              .filter((m) => m.activo)
              .map((m) => (
                <option key={m.id} value={m.id} disabled={m.stock === 0}>
                  {m.nombre} · {m.stock} en stock
                </option>
              ))}
          </Select>
        </Field>
        <Field
          label="Cantidad"
          htmlFor="mat-cant"
          required
          error={errors.cantidad?.message}
          hint={
            elegido
              ? `${formatCOP(elegido.costoUnitario)} por ${elegido.unidad} · quedan ${elegido.stock}`
              : undefined
          }
        >
          <Input id="mat-cant" inputMode="numeric" {...register('cantidad')} />
        </Field>
        <div className="flex justify-end gap-2 pt-2">
          <Button type="button" variant="secondary" onClick={onClose} disabled={usar.isPending}>
            Cancelar
          </Button>
          <Button type="submit" loading={usar.isPending}>
            Agregar
          </Button>
        </div>
      </form>
    </Modal>
  )
}
