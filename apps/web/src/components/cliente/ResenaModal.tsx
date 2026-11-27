import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { Button, Field, Modal, Rating, Textarea } from '@/components/ui'
import { resenaSchema, type ResenaFormValues } from '@/lib/schemas'
import { useCrearResena } from '@/hooks/useOrdenes'

interface Props {
  isOpen: boolean
  onClose: () => void
  ordenId: number
}

export function ResenaModal({ isOpen, onClose, ordenId }: Props) {
  const {
    register,
    handleSubmit,
    setValue,
    watch,
    formState: { errors },
  } = useForm<ResenaFormValues>({
    resolver: zodResolver(resenaSchema),
    defaultValues: { calificacion: 0, comentario: '' },
  })
  const crear = useCrearResena(ordenId)
  const calificacionActual = watch('calificacion')

  const onSubmit = (data: ResenaFormValues) => {
    crear.mutate(data, { onSuccess: onClose })
  }

  return (
    <Modal open={isOpen} onClose={onClose} title="Dejar una reseña">
      <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
        <Field label="Calificación" error={errors.calificacion?.message}>
          <div className="py-2">
            <Rating value={calificacionActual} onChange={(val) => setValue('calificacion', val)} />
          </div>
        </Field>
        <Field label="Comentario (opcional)" error={errors.comentario?.message}>
          <Textarea
            {...register('comentario')}
            placeholder="Cuéntanos cómo fue tu experiencia..."
          />
        </Field>
        <div className="flex justify-end gap-2 pt-4">
          <Button type="button" variant="secondary" onClick={onClose} disabled={crear.isPending}>
            Cancelar
          </Button>
          <Button type="submit" disabled={crear.isPending || calificacionActual === 0}>
            {crear.isPending ? 'Enviando...' : 'Enviar reseña'}
          </Button>
        </div>
      </form>
    </Modal>
  )
}
