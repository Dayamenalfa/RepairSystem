import { useEffect, useState } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { Alert, Button, Field, Input, Modal, Select, Textarea } from '@/components/ui'
import { useClientes, useDispositivosDeCliente } from '@/hooks/useClientes'
import { useCrearOrden } from '@/hooks/useOrdenes'
import { PRIORIDADES, PRIORIDAD_LABEL } from '@/lib/ordenEstados'
import { mensajeError } from '@/lib/errores'
import { recepcionSchema, type RecepcionFormValues } from '@/lib/schemas'
import type { OrdenDetalle } from '@/types'

interface Props {
  open: boolean
  onClose: () => void
  onCreada?: (orden: OrdenDetalle) => void
}

const VACIO: RecepcionFormValues = {
  clienteId: '',
  dispositivoId: '',
  fallaReportada: '',
  prioridad: 'NORMAL',
  horasEstimadas: '',
}

// Registro de recepción: el técnico busca al cliente, elige uno de sus dispositivos
// y describe la falla (RF-006). Las fotos se agregan después, en el detalle de la orden.
export function RecepcionModal({ open, onClose, onCreada }: Props) {
  const [busqueda, setBusqueda] = useState('')
  const {
    register,
    handleSubmit,
    reset,
    watch,
    setValue,
    formState: { errors },
  } = useForm<RecepcionFormValues>({ resolver: zodResolver(recepcionSchema), defaultValues: VACIO })

  const clienteId = watch('clienteId')
  const clientes = useClientes(busqueda)
  const dispositivos = useDispositivosDeCliente(clienteId ? Number(clienteId) : null)
  const crear = useCrearOrden()

  useEffect(() => {
    if (open) {
      reset(VACIO)
      setBusqueda('')
      crear.reset()
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [open, reset])

  const onSubmit = (v: RecepcionFormValues) => {
    crear.mutate(
      {
        clienteId: Number(v.clienteId),
        dispositivoId: Number(v.dispositivoId),
        fallaReportada: v.fallaReportada.trim(),
        prioridad: v.prioridad,
        horasEstimadas: v.horasEstimadas === '' ? undefined : Number(v.horasEstimadas),
      },
      {
        onSuccess: (orden) => {
          onClose()
          onCreada?.(orden)
        },
      },
    )
  }

  const sinDispositivos = !!clienteId && dispositivos.isSuccess && dispositivos.data.length === 0

  return (
    <Modal open={open} onClose={onClose} title="Registrar recepción">
      <form onSubmit={handleSubmit(onSubmit)} className="space-y-4" noValidate>
        {crear.isError && <Alert variant="danger">{mensajeError(crear.error)}</Alert>}

        <Field label="Buscar cliente" hint="Por nombre, documento o correo" htmlFor="rec-buscar">
          <Input
            id="rec-buscar"
            value={busqueda}
            onChange={(e) => setBusqueda(e.target.value)}
            placeholder="Ej: Andrés, 1065123456 o correo"
            autoComplete="off"
          />
        </Field>
        <Field label="Cliente" htmlFor="rec-cliente" required error={errors.clienteId?.message}>
          <Select
            id="rec-cliente"
            {...register('clienteId', {
              onChange: () => setValue('dispositivoId', ''),
            })}
          >
            <option value="">{clientes.isPending ? 'Cargando…' : 'Selecciona un cliente'}</option>
            {clientes.data?.content.map((c) => (
              <option key={c.id} value={c.id}>
                {c.nombres} {c.apellidos} · {c.documento || c.email}
              </option>
            ))}
          </Select>
        </Field>
        <Field
          label="Dispositivo"
          htmlFor="rec-dispositivo"
          required
          error={errors.dispositivoId?.message}
          hint={
            sinDispositivos
              ? 'Este cliente aún no tiene dispositivos. Pídele que lo registre desde su cuenta.'
              : undefined
          }
        >
          <Select id="rec-dispositivo" {...register('dispositivoId')} disabled={!clienteId}>
            <option value="">
              {!clienteId ? 'Primero elige un cliente' : 'Selecciona el dispositivo'}
            </option>
            {dispositivos.data?.map((d) => (
              <option key={d.id} value={d.id}>
                {d.marca} {d.modelo}
                {d.serial ? ` · ${d.serial}` : ''}
              </option>
            ))}
          </Select>
        </Field>
        <Field
          label="Falla reportada"
          htmlFor="rec-falla"
          required
          error={errors.fallaReportada?.message}
        >
          <Textarea
            id="rec-falla"
            {...register('fallaReportada')}
            placeholder="Qué le pasa al equipo según el cliente"
          />
        </Field>
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          <Field label="Prioridad" htmlFor="rec-prioridad" error={errors.prioridad?.message}>
            <Select id="rec-prioridad" {...register('prioridad')}>
              {PRIORIDADES.map((p) => (
                <option key={p} value={p}>
                  {PRIORIDAD_LABEL[p]}
                </option>
              ))}
            </Select>
          </Field>
          <Field
            label="Horas estimadas (opcional)"
            htmlFor="rec-horas"
            error={errors.horasEstimadas?.message}
            hint="Define cuándo queda en la agenda"
          >
            <Input
              id="rec-horas"
              inputMode="decimal"
              {...register('horasEstimadas')}
              placeholder="Ej: 2.5"
            />
          </Field>
        </div>
        <div className="flex justify-end gap-2 pt-2">
          <Button type="button" variant="secondary" onClick={onClose} disabled={crear.isPending}>
            Cancelar
          </Button>
          <Button type="submit" loading={crear.isPending}>
            Registrar recepción
          </Button>
        </div>
      </form>
    </Modal>
  )
}
