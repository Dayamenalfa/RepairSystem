import { useEffect } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { Alert, Button, Field, Input, Modal, Textarea } from '@/components/ui'
import { useComprarMaterial } from '@/hooks/useMateriales'
import { mensajeError } from '@/lib/errores'
import { formatCOP } from '@/lib/formatters'
import { compraSchema, type CompraFormValues } from '@/lib/schemas'
import type { Material } from '@/types'

interface Props {
  material: Material | null
  onClose: () => void
}

export function CompraMaterialModal({ material, onClose }: Props) {
  const {
    register,
    handleSubmit,
    reset,
    watch,
    formState: { errors },
  } = useForm<CompraFormValues>({
    resolver: zodResolver(compraSchema),
    defaultValues: { cantidad: '', costoTotal: '', notas: '' },
  })
  const comprar = useComprarMaterial()

  useEffect(() => {
    if (material) {
      reset({ cantidad: '', costoTotal: '', notas: '' })
      comprar.reset()
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [material, reset])

  if (!material) return null

  const cant = Number(watch('cantidad'))
  const total = Number(watch('costoTotal'))
  const unitario = cant > 0 && total > 0 ? total / cant : null

  return (
    <Modal open onClose={onClose} size="sm" title={`Registrar compra · ${material.nombre}`}>
      <form
        onSubmit={handleSubmit((v) =>
          comprar.mutate(
            {
              id: material.id,
              data: {
                cantidad: Number(v.cantidad),
                costoTotal: Number(v.costoTotal),
                notas: v.notas.trim() || undefined,
              },
            },
            { onSuccess: onClose },
          ),
        )}
        className="space-y-4"
        noValidate
      >
        {comprar.isError && <Alert variant="danger">{mensajeError(comprar.error)}</Alert>}
        <p className="text-body-sm text-ash">
          Stock actual: <strong className="text-carbon">{material.stock}</strong> · costo unitario
          actual: {formatCOP(material.costoUnitario)}
        </p>
        <Field
          label="Cantidad comprada"
          htmlFor="cm-cant"
          required
          error={errors.cantidad?.message}
        >
          <Input id="cm-cant" inputMode="numeric" {...register('cantidad')} />
        </Field>
        <Field
          label="Costo total (COP)"
          htmlFor="cm-total"
          required
          error={errors.costoTotal?.message}
          hint={unitario ? `Nuevo costo unitario: ${formatCOP(unitario)}` : undefined}
        >
          <Input id="cm-total" inputMode="decimal" {...register('costoTotal')} />
        </Field>
        <Field label="Notas" htmlFor="cm-notas" error={errors.notas?.message}>
          <Textarea id="cm-notas" {...register('notas')} className="min-h-16" />
        </Field>
        <div className="flex justify-end gap-2 pt-2">
          <Button type="button" variant="secondary" onClick={onClose} disabled={comprar.isPending}>
            Cancelar
          </Button>
          <Button type="submit" loading={comprar.isPending}>
            Registrar compra
          </Button>
        </div>
      </form>
    </Modal>
  )
}
