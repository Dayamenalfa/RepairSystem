import { useEffect } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { Alert, Button, Field, Modal, Textarea } from '@/components/ui'
import { useDecidirTecnico } from '@/hooks/useAdminTecnicos'
import { mensajeError } from '@/lib/errores'
import { rechazoTecnicoSchema, type RechazoTecnicoFormValues } from '@/lib/schemas'
import type { TecnicoPendiente } from '@/types'

interface Props {
  tecnico: TecnicoPendiente | null
  onClose: () => void
}

export function RechazoTecnicoModal({ tecnico, onClose }: Props) {
  const {
    register,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm<RechazoTecnicoFormValues>({
    resolver: zodResolver(rechazoTecnicoSchema),
    defaultValues: { motivo: '' },
  })
  const decidir = useDecidirTecnico()

  useEffect(() => {
    if (tecnico) {
      reset({ motivo: '' })
      decidir.reset()
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [tecnico, reset])

  if (!tecnico) return null

  return (
    <Modal open onClose={onClose} size="sm" title="Rechazar técnico">
      <form
        onSubmit={handleSubmit((v) =>
          decidir.mutate(
            { id: tecnico.id, decision: 'RECHAZADO', motivo: v.motivo.trim() },
            { onSuccess: onClose },
          ),
        )}
        className="space-y-4"
        noValidate
      >
        {decidir.isError && <Alert variant="danger">{mensajeError(decidir.error)}</Alert>}
        <p className="text-body-sm text-carbon">
          Vas a rechazar a{' '}
          <strong>
            {tecnico.nombres} {tecnico.apellidos}
          </strong>{' '}
          ({tecnico.nombreTaller}). No podrá iniciar sesión.
        </p>
        <Field label="Motivo" htmlFor="rech-motivo" required error={errors.motivo?.message}>
          <Textarea
            id="rech-motivo"
            {...register('motivo')}
            placeholder="Ej: El certificado no se lee"
          />
        </Field>
        <div className="flex justify-end gap-2 pt-2">
          <Button type="button" variant="secondary" onClick={onClose} disabled={decidir.isPending}>
            Volver
          </Button>
          <Button type="submit" variant="danger" loading={decidir.isPending}>
            Rechazar
          </Button>
        </div>
      </form>
    </Modal>
  )
}
