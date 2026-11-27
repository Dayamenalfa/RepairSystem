import { useEffect } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { Alert, Button, Field, Input, Modal, Select, Textarea } from '@/components/ui'
import { useCrearDomicilio } from '@/hooks/useDomicilios'
import { useOrdenes } from '@/hooks/useOrdenes'
import { mensajeError } from '@/lib/errores'
import { domicilioSchema, type DomicilioFormValues } from '@/lib/schemas'
import type { SolicitudDomicilio } from '@/types'

interface Props {
  open: boolean
  onClose: () => void
  onCreada: (solicitud: SolicitudDomicilio) => void
}

const VACIO: DomicilioFormValues = {
  tipo: 'RECOGIDA',
  ordenId: '',
  direccion: '',
  barrio: '',
  referencias: '',
  ventanaHoraria: '',
  fechaPreferida: '',
}

export function DomicilioFormModal({ open, onClose, onCreada }: Props) {
  const {
    register,
    handleSubmit,
    reset,
    watch,
    setValue,
    setError,
    formState: { errors },
  } = useForm<DomicilioFormValues>({ resolver: zodResolver(domicilioSchema), defaultValues: VACIO })
  const crear = useCrearDomicilio()
  const { data: ordenes } = useOrdenes({ size: 100 })
  const tipo = watch('tipo')

  useEffect(() => {
    if (open) {
      reset(VACIO)
      crear.reset()
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [open, reset])

  // "Entrega" solo para órdenes REPARADO; "Recogida" para órdenes RECIBIDO o sin orden.
  const elegibles =
    ordenes?.content.filter((o) =>
      tipo === 'ENTREGA' ? o.estado === 'REPARADO' : o.estado === 'RECIBIDO',
    ) ?? []

  const onSubmit = (v: DomicilioFormValues) => {
    if (v.tipo === 'ENTREGA' && !v.ordenId) {
      setError('ordenId', { message: 'Elige la orden que quieres recibir' })
      return
    }
    crear.mutate(
      {
        tipo: v.tipo,
        ordenId: v.ordenId ? Number(v.ordenId) : undefined,
        direccion: v.direccion.trim(),
        barrio: v.barrio.trim() || undefined,
        referencias: v.referencias.trim() || undefined,
        ventanaHoraria: v.ventanaHoraria.trim() || undefined,
        fechaPreferida: v.fechaPreferida || undefined,
      },
      { onSuccess: onCreada },
    )
  }

  return (
    <Modal open={open} onClose={onClose} title="Nueva solicitud de domicilio">
      <form onSubmit={handleSubmit(onSubmit)} className="space-y-4" noValidate>
        {crear.isError && <Alert variant="danger">{mensajeError(crear.error)}</Alert>}
        <Field label="¿Qué necesitas?" htmlFor="dom-tipo">
          <Select id="dom-tipo" {...register('tipo', { onChange: () => setValue('ordenId', '') })}>
            <option value="RECOGIDA">Que recojan mi equipo</option>
            <option value="ENTREGA">Que me entreguen mi equipo reparado</option>
          </Select>
        </Field>
        <Field
          label={tipo === 'ENTREGA' ? 'Orden a entregar' : 'Orden (opcional)'}
          htmlFor="dom-orden"
          required={tipo === 'ENTREGA'}
          error={errors.ordenId?.message}
          hint={
            tipo === 'ENTREGA' && ordenes && elegibles.length === 0
              ? 'Aún no tienes equipos reparados listos para entregar.'
              : undefined
          }
        >
          <Select id="dom-orden" {...register('ordenId')}>
            <option value="">
              {tipo === 'ENTREGA' ? 'Selecciona una orden' : 'Sin orden todavía'}
            </option>
            {elegibles.map((o) => (
              <option key={o.id} value={o.id}>
                {o.codigoSeguimiento} · {o.dispositivo.marca} {o.dispositivo.modelo}
              </option>
            ))}
          </Select>
        </Field>
        <Field label="Dirección" htmlFor="dom-dir" required error={errors.direccion?.message}>
          <Input id="dom-dir" {...register('direccion')} placeholder="Calle 15 # 12-34" />
        </Field>
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          <Field label="Barrio" htmlFor="dom-barrio" error={errors.barrio?.message}>
            <Input id="dom-barrio" {...register('barrio')} />
          </Field>
          <Field label="Horario" htmlFor="dom-hora" error={errors.ventanaHoraria?.message}>
            <Input id="dom-hora" {...register('ventanaHoraria')} placeholder="Ej: 14:00 - 17:00" />
          </Field>
        </div>
        <Field label="Referencias" htmlFor="dom-ref" error={errors.referencias?.message}>
          <Textarea
            id="dom-ref"
            {...register('referencias')}
            className="min-h-20"
            placeholder="Casa esquinera, portón negro…"
          />
        </Field>
        <Field label="Fecha preferida" htmlFor="dom-fecha" error={errors.fechaPreferida?.message}>
          <Input id="dom-fecha" type="date" {...register('fechaPreferida')} />
        </Field>
        <div className="flex justify-end gap-2 pt-2">
          <Button type="button" variant="secondary" onClick={onClose} disabled={crear.isPending}>
            Cancelar
          </Button>
          <Button type="submit" loading={crear.isPending}>
            Crear solicitud
          </Button>
        </div>
      </form>
    </Modal>
  )
}
