import { useEffect } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { Alert, Button, Field, Modal, Textarea } from '@/components/ui'
import { useCambiarEstado } from '@/hooks/useOrdenes'
import { ESTADO_LABEL } from '@/lib/ordenEstados'
import { mensajeError } from '@/lib/errores'
import { cambiarEstadoSchema, type CambiarEstadoFormValues } from '@/lib/schemas'
import type { EstadoOrden } from '@/types'

interface Props {
  ordenId: number
  destino: EstadoOrden | null
  diagnosticoActual?: string
  onClose: () => void
}

export function CambiarEstadoModal({ ordenId, destino, diagnosticoActual, onClose }: Props) {
  const {
    register,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm<CambiarEstadoFormValues>({
    resolver: zodResolver(cambiarEstadoSchema),
    defaultValues: { diagnostico: '', nota: '' },
  })
  const cambiar = useCambiarEstado(ordenId)

  useEffect(() => {
    if (destino) {
      reset({ diagnostico: diagnosticoActual ?? '', nota: '' })
      cambiar.reset()
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [destino, reset])

  if (!destino) return null
  const cancelando = destino === 'CANCELADO'
  const pideDiagnostico = destino === 'ESPERANDO_APROBACION' || destino === 'EN_REPARACION'

  const onSubmit = (v: CambiarEstadoFormValues) => {
    cambiar.mutate(
      {
        estado: destino,
        diagnostico: v.diagnostico.trim() || undefined,
        nota: v.nota.trim() || undefined,
      },
      { onSuccess: onClose },
    )
  }

  return (
    <Modal
      open
      onClose={onClose}
      size="sm"
      title={cancelando ? 'Cancelar la orden' : `Pasar a "${ESTADO_LABEL[destino]}"`}
    >
      <form onSubmit={handleSubmit(onSubmit)} className="space-y-4" noValidate>
        {cambiar.isError && <Alert variant="danger">{mensajeError(cambiar.error)}</Alert>}
        {cancelando && (
          <Alert variant="warning">
            Cancelar una orden no se puede deshacer. El cliente verá el motivo en su línea de
            tiempo.
          </Alert>
        )}
        {pideDiagnostico && (
          <Field label="Diagnóstico" htmlFor="est-diag" error={errors.diagnostico?.message}>
            <Textarea
              id="est-diag"
              {...register('diagnostico')}
              placeholder="Qué encontraste y qué se va a hacer"
            />
          </Field>
        )}
        <Field
          label={cancelando ? 'Motivo (opcional)' : 'Nota para el cliente (opcional)'}
          htmlFor="est-nota"
          error={errors.nota?.message}
        >
          <Textarea id="est-nota" {...register('nota')} className="min-h-20" />
        </Field>
        <div className="flex justify-end gap-2 pt-2">
          <Button type="button" variant="secondary" onClick={onClose} disabled={cambiar.isPending}>
            Volver
          </Button>
          <Button
            type="submit"
            variant={cancelando ? 'danger' : 'primary'}
            loading={cambiar.isPending}
          >
            {cancelando ? 'Cancelar orden' : 'Confirmar cambio'}
          </Button>
        </div>
      </form>
    </Modal>
  )
}
