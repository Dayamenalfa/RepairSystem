import { useEffect } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { Alert, Button, Field, Input, Modal } from '@/components/ui'
import { useConfiguracionTaller } from '@/hooks/useConfiguracionTaller'
import { useAjustarCotizacion } from '@/hooks/useCotizaciones'
import { mensajeError } from '@/lib/errores'
import { formatCOP } from '@/lib/formatters'
import { ajusteCotizacionSchema, type AjusteCotizacionFormValues } from '@/lib/schemas'
import type { Cotizacion } from '@/types'

interface Props {
  cotizacion: Cotizacion | null
  onClose: () => void
}

export function AjusteCotizacionModal({ cotizacion, onClose }: Props) {
  const config = useConfiguracionTaller()
  const ajustar = useAjustarCotizacion()
  const {
    register,
    handleSubmit,
    reset,
    watch,
    formState: { errors },
  } = useForm<AjusteCotizacionFormValues>({
    resolver: zodResolver(ajusteCotizacionSchema),
    defaultValues: {
      horasEstimadas: '',
      costoMateriales: '0',
      costoManoObra: '',
      margenPorcentaje: '20',
    },
  })

  useEffect(() => {
    if (!cotizacion) return
    ajustar.reset()
    const pendiente = cotizacion.estado === 'PENDIENTE_REVISION'
    reset({
      horasEstimadas: cotizacion.horasEstimadas ? String(cotizacion.horasEstimadas) : '',
      costoMateriales: String(cotizacion.costoMateriales),
      // En una cotización nueva se deja vacío para que use horas × tarifa.
      costoManoObra: pendiente ? '' : String(cotizacion.costoManoObra),
      margenPorcentaje: String(
        pendiente || !cotizacion.margenPorcentaje
          ? (config.data?.margenPorcentaje ?? 20)
          : cotizacion.margenPorcentaje,
      ),
    })
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [cotizacion, reset])

  if (!cotizacion) return null

  const tarifa = config.data?.tarifaHora ?? 0
  const horas = Number(watch('horasEstimadas')) || 0
  const materiales = Number(watch('costoMateriales')) || 0
  const manoTexto = watch('costoManoObra')
  const mano = manoTexto.trim() !== '' ? Number(manoTexto) || 0 : horas * tarifa
  const margen = Number(watch('margenPorcentaje')) || 0
  const total = Math.round((materiales + mano) * (1 + margen / 100))
  const sinPrecioDeMano = manoTexto.trim() === '' && tarifa === 0

  const onSubmit = (v: AjusteCotizacionFormValues) =>
    ajustar.mutate(
      {
        id: cotizacion.id,
        data: {
          horasEstimadas: Number(v.horasEstimadas),
          costoMateriales: Number(v.costoMateriales),
          costoManoObra: v.costoManoObra.trim() === '' ? undefined : Number(v.costoManoObra),
          margenPorcentaje: Number(v.margenPorcentaje),
        },
      },
      { onSuccess: onClose },
    )

  return (
    <Modal open onClose={onClose} size="sm" title="Cotizar a mano">
      <form onSubmit={handleSubmit(onSubmit)} className="space-y-4" noValidate>
        {ajustar.isError && <Alert variant="danger">{mensajeError(ajustar.error)}</Alert>}
        <p className="text-body-sm text-ash">
          {cotizacion.clienteNombre} · {cotizacion.marca} {cotizacion.modelo}: {cotizacion.problema}
        </p>
        <Field
          label="Horas estimadas"
          htmlFor="ac-horas"
          required
          error={errors.horasEstimadas?.message}
        >
          <Input id="ac-horas" inputMode="decimal" {...register('horasEstimadas')} />
        </Field>
        <Field
          label="Materiales (COP)"
          htmlFor="ac-mat"
          required
          error={errors.costoMateriales?.message}
        >
          <Input id="ac-mat" inputMode="decimal" {...register('costoMateriales')} />
        </Field>
        <Field
          label="Mano de obra (COP)"
          htmlFor="ac-mano"
          hint={`Vacío = horas × tarifa (${formatCOP(tarifa)}/h)`}
          error={errors.costoManoObra?.message}
        >
          <Input id="ac-mano" inputMode="decimal" {...register('costoManoObra')} />
        </Field>
        <Field
          label="Margen (%)"
          htmlFor="ac-margen"
          required
          error={errors.margenPorcentaje?.message}
        >
          <Input id="ac-margen" inputMode="decimal" {...register('margenPorcentaje')} />
        </Field>
        {sinPrecioDeMano && (
          <Alert variant="warning">
            Tu tarifa por hora es 0: escribe la mano de obra o configura la tarifa.
          </Alert>
        )}
        <p className="flex justify-between border-t border-concrete pt-3 font-bold text-carbon">
          <span>Total para el cliente</span>
          <span>{formatCOP(total)}</span>
        </p>
        <p className="text-xs text-ash">
          Al guardar, la cotización queda lista para el cliente y vale 7 días.
        </p>
        <div className="flex justify-end gap-2 pt-2">
          <Button type="button" variant="secondary" onClick={onClose} disabled={ajustar.isPending}>
            Cancelar
          </Button>
          <Button type="submit" loading={ajustar.isPending}>
            Enviar cotización
          </Button>
        </div>
      </form>
    </Modal>
  )
}
