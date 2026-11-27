import { useEffect } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { Alert, Button, Field, Modal, Textarea } from '@/components/ui'
import { useCambiarEstadoDomicilio } from '@/hooks/useDomicilios'
import { mensajeError } from '@/lib/errores'
import { cancelarDomicilioSchema, type CancelarDomicilioFormValues } from '@/lib/schemas'
import type { SolicitudDomicilio } from '@/types'

interface Props {
  solicitud: SolicitudDomicilio | null
  onClose: () => void
}

export function CancelarDomicilioModal({ solicitud, onClose }: Props) {
  const {
    register,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm<CancelarDomicilioFormValues>({
    resolver: zodResolver(cancelarDomicilioSchema),
    defaultValues: { motivo: '' },
  })
  const cambiar = useCambiarEstadoDomicilio()

  useEffect(() => {
    if (solicitud) {
      reset({ motivo: '' })
      cambiar.reset()
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [solicitud, reset])

  if (!solicitud) return null

  return (
    <Modal open onClose={onClose} size="sm" title="Cancelar solicitud">
      <form
        onSubmit={handleSubmit((v) =>
          cambiar.mutate(
            { id: solicitud.id, estado: 'CANCELADA', motivo: v.motivo.trim() },
            { onSuccess: onClose },
          ),
        )}
        className="space-y-4"
        noValidate
      >
        {cambiar.isError && <Alert variant="danger">{mensajeError(cambiar.error)}</Alert>}
        <Field label="Motivo" htmlFor="canc-motivo" required error={errors.motivo?.message}>
          <Textarea id="canc-motivo" {...register('motivo')} className="min-h-20" />
        </Field>
        <div className="flex justify-end gap-2 pt-2">
          <Button type="button" variant="secondary" onClick={onClose} disabled={cambiar.isPending}>
            Volver
          </Button>
          <Button type="submit" variant="danger" loading={cambiar.isPending}>
            Cancelar solicitud
          </Button>
        </div>
      </form>
    </Modal>
  )
}
