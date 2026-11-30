import { useEffect, useState } from 'react'
import { Controller, useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { Alert, Button, Card, Field, Input, Skeleton } from '@/components/ui'
import { useConfiguracionTaller, useGuardarConfiguracion } from '@/hooks/useConfiguracionTaller'
import { mensajeError } from '@/lib/errores'
import { configuracionSchema, type ConfiguracionFormValues } from '@/lib/schemas'
import { cn } from '@/lib/cn'
import type { ConfiguracionTaller, DiaLaboral } from '@/types'

const DIAS: { id: DiaLaboral; label: string }[] = [
  { id: 'LUN', label: 'Lun' },
  { id: 'MAR', label: 'Mar' },
  { id: 'MIE', label: 'Mié' },
  { id: 'JUE', label: 'Jue' },
  { id: 'VIE', label: 'Vie' },
  { id: 'SAB', label: 'Sáb' },
  { id: 'DOM', label: 'Dom' },
]

const aFormulario = (c: ConfiguracionTaller): ConfiguracionFormValues => ({
  tarifaHora: String(c.tarifaHora ?? 0),
  margenPorcentaje: String(c.margenPorcentaje ?? 0),
  horasPorDia: String(c.horasPorDia),
  horaInicio: c.horaInicio,
  horaFin: c.horaFin,
  diasLaborales: c.diasLaborales,
  telefonoWhatsapp: c.telefonoWhatsapp ?? '',
  mensajeriaNombre: c.mensajeriaNombre ?? '',
  mensajeriaWhatsapp: c.mensajeriaWhatsapp ?? '',
  direccionTaller: c.direccionTaller ?? '',
  garantiaDiasPorDefecto: String(c.garantiaDiasPorDefecto),
})

export function TecnicoConfiguracionPage() {
  const { data, isPending, isError } = useConfiguracionTaller()
  const guardar = useGuardarConfiguracion()
  const [guardado, setGuardado] = useState(false)
  const {
    register,
    control,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm<ConfiguracionFormValues>({ resolver: zodResolver(configuracionSchema) })

  useEffect(() => {
    if (data) reset(aFormulario(data))
  }, [data, reset])

  const onSubmit = (v: ConfiguracionFormValues) => {
    setGuardado(false)
    guardar.mutate(
      {
        tarifaHora: Number(v.tarifaHora),
        margenPorcentaje: Number(v.margenPorcentaje),
        horasPorDia: Number(v.horasPorDia),
        horaInicio: v.horaInicio,
        horaFin: v.horaFin,
        diasLaborales: v.diasLaborales as DiaLaboral[],
        telefonoWhatsapp: v.telefonoWhatsapp.trim() || undefined,
        mensajeriaNombre: v.mensajeriaNombre.trim() || undefined,
        mensajeriaWhatsapp: v.mensajeriaWhatsapp.trim() || undefined,
        direccionTaller: v.direccionTaller.trim() || undefined,
        garantiaDiasPorDefecto: Number(v.garantiaDiasPorDefecto),
      },
      { onSuccess: () => setGuardado(true) },
    )
  }

  return (
    <div className="max-w-3xl space-y-6">
      <div>
        <h1 className="text-heading">Configuración del taller</h1>
        <p className="mt-1 text-body-sm text-ash">
          Estos datos alimentan las cotizaciones, el calendario y los domicilios.
        </p>
      </div>

      {isPending ? (
        <Skeleton className="h-96 w-full" />
      ) : isError ? (
        <Alert variant="danger">No pudimos cargar la configuración.</Alert>
      ) : (
        <form onSubmit={handleSubmit(onSubmit)} className="space-y-6" noValidate>
          {guardar.isError && <Alert variant="danger">{mensajeError(guardar.error)}</Alert>}
          {guardado && <Alert variant="success">Configuración guardada.</Alert>}
          {Number(data?.tarifaHora ?? 0) === 0 && (
            <Alert variant="warning" title="Falta la tarifa por hora">
              Con tarifa 0 las cotizaciones no se calculan solas y pasan a revisión manual.
            </Alert>
          )}

          <Card className="space-y-4">
            <h2 className="text-body font-bold">Precios</h2>
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
              <Field
                label="Tarifa por hora (COP)"
                htmlFor="cf-tarifa"
                required
                error={errors.tarifaHora?.message}
              >
                <Input id="cf-tarifa" inputMode="decimal" {...register('tarifaHora')} />
              </Field>
              <Field
                label="Margen (%)"
                htmlFor="cf-margen"
                required
                error={errors.margenPorcentaje?.message}
              >
                <Input id="cf-margen" inputMode="decimal" {...register('margenPorcentaje')} />
              </Field>
              <Field
                label="Garantía por defecto (días)"
                htmlFor="cf-garantia"
                required
                error={errors.garantiaDiasPorDefecto?.message}
              >
                <Input
                  id="cf-garantia"
                  inputMode="numeric"
                  {...register('garantiaDiasPorDefecto')}
                />
              </Field>
            </div>
          </Card>

          <Card className="space-y-4">
            <h2 className="text-body font-bold">Jornada de trabajo</h2>
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
              <Field
                label="Hora de inicio"
                htmlFor="cf-ini"
                required
                error={errors.horaInicio?.message}
              >
                <Input id="cf-ini" type="time" {...register('horaInicio')} />
              </Field>
              <Field label="Hora de fin" htmlFor="cf-fin" required error={errors.horaFin?.message}>
                <Input id="cf-fin" type="time" {...register('horaFin')} />
              </Field>
              <Field
                label="Horas de trabajo por día"
                htmlFor="cf-hpd"
                required
                error={errors.horasPorDia?.message}
              >
                <Input id="cf-hpd" inputMode="decimal" {...register('horasPorDia')} />
              </Field>
            </div>
            <Controller
              control={control}
              name="diasLaborales"
              render={({ field }) => (
                <fieldset>
                  <legend className="mb-2 text-body-sm font-bold text-carbon">
                    Días laborales
                  </legend>
                  <div className="flex flex-wrap gap-2">
                    {DIAS.map((d) => {
                      const activo = field.value?.includes(d.id)
                      return (
                        <button
                          key={d.id}
                          type="button"
                          aria-pressed={activo}
                          onClick={() =>
                            field.onChange(
                              activo
                                ? field.value.filter((x) => x !== d.id)
                                : [...(field.value ?? []), d.id],
                            )
                          }
                          className={cn(
                            'min-w-14 border px-3 py-2 text-body-sm',
                            activo
                              ? 'border-carbon bg-carbon text-canvas'
                              : 'border-concrete bg-canvas text-carbon hover:border-carbon',
                          )}
                        >
                          {d.label}
                        </button>
                      )
                    })}
                  </div>
                  {errors.diasLaborales && (
                    <p className="mt-1 text-xs text-status-danger">
                      {errors.diasLaborales.message}
                    </p>
                  )}
                </fieldset>
              )}
            />
          </Card>

          <Card className="space-y-4">
            <h2 className="text-body font-bold">Contacto y domicilios</h2>
            <Field
              label="WhatsApp del taller"
              htmlFor="cf-wa"
              hint="Con indicativo, solo dígitos. Ej: 573007654321"
              error={errors.telefonoWhatsapp?.message}
            >
              <Input id="cf-wa" inputMode="tel" {...register('telefonoWhatsapp')} />
            </Field>
            <Field
              label="Dirección del taller"
              htmlFor="cf-dir"
              hint="Va en el mensaje de WhatsApp: la mensajería la usa para saber a dónde llevar o de dónde recoger el equipo."
              error={errors.direccionTaller?.message}
            >
              <Input id="cf-dir" autoComplete="street-address" {...register('direccionTaller')} />
            </Field>
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
              <Field
                label="Mensajería (nombre)"
                htmlFor="cf-mn"
                error={errors.mensajeriaNombre?.message}
              >
                <Input id="cf-mn" {...register('mensajeriaNombre')} />
              </Field>
              <Field
                label="WhatsApp de la mensajería"
                htmlFor="cf-mw"
                hint="A este número se envían las solicitudes de domicilio."
                error={errors.mensajeriaWhatsapp?.message}
              >
                <Input id="cf-mw" inputMode="tel" {...register('mensajeriaWhatsapp')} />
              </Field>
            </div>
          </Card>

          <Button type="submit" loading={guardar.isPending}>
            Guardar configuración
          </Button>
        </form>
      )}
    </div>
  )
}
