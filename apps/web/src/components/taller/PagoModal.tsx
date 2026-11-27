import { useEffect } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { Alert, Button, Field, Input, Modal, Select, Textarea } from '@/components/ui'
import { useRegistrarPago } from '@/hooks/useOrdenes'
import { formatCOP } from '@/lib/formatters'
import { mensajeError } from '@/lib/errores'
import { pagoSchema, type PagoFormValues } from '@/lib/schemas'

interface Props {
  open: boolean
  onClose: () => void
  ordenId: number
  saldoPendiente: number
}

export function PagoModal({ open, onClose, ordenId, saldoPendiente }: Props) {
  const {
    register,
    handleSubmit,
    reset,
    setError,
    formState: { errors },
  } = useForm<PagoFormValues>({
    resolver: zodResolver(pagoSchema),
    defaultValues: { monto: '', metodo: 'EFECTIVO', notas: '' },
  })
  const registrar = useRegistrarPago(ordenId)

  useEffect(() => {
    if (open) {
      reset({ monto: '', metodo: 'EFECTIVO', notas: '' })
      registrar.reset()
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [open, reset])

  const onSubmit = (v: PagoFormValues) => {
    if (Number(v.monto) > saldoPendiente) {
      setError('monto', {
        message: `El abono no puede superar el saldo (${formatCOP(saldoPendiente)})`,
      })
      return
    }
    registrar.mutate(
      { monto: Number(v.monto), metodo: v.metodo, notas: v.notas.trim() || undefined },
      { onSuccess: onClose },
    )
  }

  return (
    <Modal open={open} onClose={onClose} size="sm" title="Registrar abono">
      <form onSubmit={handleSubmit(onSubmit)} className="space-y-4" noValidate>
        {registrar.isError && <Alert variant="danger">{mensajeError(registrar.error)}</Alert>}
        <Field
          label="Monto (COP)"
          htmlFor="pag-monto"
          required
          error={errors.monto?.message}
          hint={`Saldo pendiente: ${formatCOP(saldoPendiente)}`}
        >
          <Input id="pag-monto" inputMode="numeric" {...register('monto')} />
        </Field>
        <Field label="Método" htmlFor="pag-metodo" error={errors.metodo?.message}>
          <Select id="pag-metodo" {...register('metodo')}>
            <option value="EFECTIVO">Efectivo</option>
            <option value="TRANSFERENCIA">Transferencia</option>
          </Select>
        </Field>
        <Field label="Notas (opcional)" htmlFor="pag-notas" error={errors.notas?.message}>
          <Textarea id="pag-notas" {...register('notas')} className="min-h-20" />
        </Field>
        <div className="flex justify-end gap-2 pt-2">
          <Button
            type="button"
            variant="secondary"
            onClick={onClose}
            disabled={registrar.isPending}
          >
            Cancelar
          </Button>
          <Button type="submit" loading={registrar.isPending}>
            Registrar abono
          </Button>
        </div>
      </form>
    </Modal>
  )
}
