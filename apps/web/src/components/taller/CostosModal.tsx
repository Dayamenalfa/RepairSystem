import { useEffect } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { Alert, Button, Field, Input, Modal } from '@/components/ui'
import { useAjustarCostos } from '@/hooks/useOrdenes'
import { mensajeError } from '@/lib/errores'
import { costosSchema, type CostosFormValues } from '@/lib/schemas'

interface Props {
  open: boolean
  onClose: () => void
  ordenId: number
  horasEstimadas: number
  costoManoObra: number
}

export function CostosModal({ open, onClose, ordenId, horasEstimadas, costoManoObra }: Props) {
  const {
    register,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm<CostosFormValues>({
    resolver: zodResolver(costosSchema),
    defaultValues: { horasEstimadas: '', costoManoObra: '' },
  })
  const ajustar = useAjustarCostos(ordenId)

  useEffect(() => {
    if (open) {
      reset({ horasEstimadas: String(horasEstimadas), costoManoObra: String(costoManoObra) })
      ajustar.reset()
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [open, horasEstimadas, costoManoObra, reset])

  const onSubmit = (v: CostosFormValues) =>
    ajustar.mutate(
      { horasEstimadas: Number(v.horasEstimadas), costoManoObra: Number(v.costoManoObra) },
      { onSuccess: onClose },
    )

  return (
    <Modal open={open} onClose={onClose} size="sm" title="Horas y mano de obra">
      <form onSubmit={handleSubmit(onSubmit)} className="space-y-4" noValidate>
        {ajustar.isError && <Alert variant="danger">{mensajeError(ajustar.error)}</Alert>}
        <Field
          label="Horas estimadas"
          htmlFor="cos-horas"
          error={errors.horasEstimadas?.message}
          hint="Cambiarlas mueve la fecha de entrega en la agenda"
        >
          <Input id="cos-horas" inputMode="decimal" {...register('horasEstimadas')} />
        </Field>
        <Field label="Mano de obra (COP)" htmlFor="cos-mano" error={errors.costoManoObra?.message}>
          <Input id="cos-mano" inputMode="numeric" {...register('costoManoObra')} />
        </Field>
        <div className="flex justify-end gap-2 pt-2">
          <Button type="button" variant="secondary" onClick={onClose} disabled={ajustar.isPending}>
            Cancelar
          </Button>
          <Button type="submit" loading={ajustar.isPending}>
            Guardar
          </Button>
        </div>
      </form>
    </Modal>
  )
}
