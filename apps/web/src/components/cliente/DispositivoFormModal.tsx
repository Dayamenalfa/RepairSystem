import { useEffect } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { Button, Field, Input, Modal, Select, Textarea } from '@/components/ui'
import { dispositivoSchema, type DispositivoFormValues } from '@/lib/schemas'
import type { Dispositivo } from '@/types'
import { useCrearDispositivo, useActualizarDispositivo } from '@/hooks/useDispositivos'

interface Props {
  isOpen: boolean
  onClose: () => void
  dispositivoAEditar?: Dispositivo | null
}

export function DispositivoFormModal({ isOpen, onClose, dispositivoAEditar }: Props) {
  const {
    register,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm<DispositivoFormValues>({
    resolver: zodResolver(dispositivoSchema),
    defaultValues: { tipo: 'CELULAR', marca: '', modelo: '', serial: '', descripcion: '' },
  })

  const crear = useCrearDispositivo()
  const actualizar = useActualizarDispositivo()
  const isPending = crear.isPending || actualizar.isPending

  useEffect(() => {
    if (isOpen) {
      if (dispositivoAEditar) reset(dispositivoAEditar)
      else reset({ tipo: 'CELULAR', marca: '', modelo: '', serial: '', descripcion: '' })
    }
  }, [isOpen, dispositivoAEditar, reset])

  const onSubmit = (data: DispositivoFormValues) => {
    if (dispositivoAEditar) {
      actualizar.mutate({ id: dispositivoAEditar.id, data }, { onSuccess: onClose })
    } else {
      crear.mutate(data, { onSuccess: onClose })
    }
  }

  return (
    <Modal
      open={isOpen}
      onClose={onClose}
      title={dispositivoAEditar ? 'Editar dispositivo' : 'Agregar dispositivo'}
    >
      <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
        <Field label="Tipo de dispositivo" error={errors.tipo?.message}>
          <Select {...register('tipo')} autoComplete="off">
            <option value="CELULAR">Celular</option>
            <option value="PORTATIL">Portátil</option>
            <option value="TABLET">Tablet</option>
            <option value="CONSOLA">Consola</option>
            <option value="TELEVISOR">Televisor</option>
            <option value="CONTROL">Control</option>
            <option value="OTRO">Otro</option>
          </Select>
        </Field>
        <Field label="Marca" error={errors.marca?.message}>
          <Input {...register('marca')} placeholder="Ej: Samsung" autoComplete="off" />
        </Field>
        <Field label="Modelo" error={errors.modelo?.message}>
          <Input {...register('modelo')} placeholder="Ej: Galaxy S22" autoComplete="off" />
        </Field>
        <Field label="Serial (opcional)" error={errors.serial?.message}>
          <Input {...register('serial')} placeholder="Número de serie" autoComplete="off" />
        </Field>
        <Field label="Descripción (opcional)" error={errors.descripcion?.message}>
          <Textarea
            {...register('descripcion')}
            placeholder="Detalles adicionales, color, estado..."
            autoComplete="off"
          />
        </Field>
        <div className="flex justify-end gap-2 pt-4">
          <Button type="button" variant="secondary" onClick={onClose} disabled={isPending}>
            Cancelar
          </Button>
          <Button type="submit" disabled={isPending}>
            {isPending ? 'Guardando...' : 'Guardar'}
          </Button>
        </div>
      </form>
    </Modal>
  )
}
