import { useEffect } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { Alert, Button, Field, Input, Modal, Select, Textarea } from '@/components/ui'
import { useGuardarNoticia } from '@/hooks/useNoticias'
import { mensajeError } from '@/lib/errores'
import { noticiaSchema, type NoticiaFormValues } from '@/lib/schemas'
import { TIPOS_NOTICIA } from '@/lib/catalogos'
import type { Noticia } from '@/types'

interface Props {
  open: boolean
  onClose: () => void
  noticia?: Noticia | null
}

const VACIO: NoticiaFormValues = {
  titulo: '',
  texto: '',
  tipo: 'NOVEDAD',
  enlace: '',
  imagenUrl: '',
  vigenteHasta: '',
}

export function NoticiaFormModal({ open, onClose, noticia }: Props) {
  const {
    register,
    handleSubmit,
    reset,
    watch,
    formState: { errors },
  } = useForm<NoticiaFormValues>({ resolver: zodResolver(noticiaSchema), defaultValues: VACIO })
  const guardar = useGuardarNoticia()

  useEffect(() => {
    if (!open) return
    guardar.reset()
    reset(
      noticia
        ? {
            titulo: noticia.titulo,
            texto: noticia.texto,
            tipo: noticia.tipo,
            enlace: noticia.enlace ?? '',
            imagenUrl: noticia.imagenUrl ?? '',
            vigenteHasta: noticia.vigenteHasta?.slice(0, 10) ?? '',
          }
        : VACIO,
    )
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [open, noticia, reset])

  const onSubmit = (v: NoticiaFormValues) =>
    guardar.mutate(
      {
        id: noticia?.id,
        data: {
          titulo: v.titulo.trim(),
          texto: v.texto.trim(),
          tipo: v.tipo,
          enlace: v.enlace.trim() || undefined,
          imagenUrl: v.imagenUrl.trim() || undefined,
          // Vence al final del día elegido (hora de Colombia).
          vigenteHasta: v.vigenteHasta ? `${v.vigenteHasta}T23:59:59-05:00` : undefined,
        },
      },
      { onSuccess: onClose },
    )

  return (
    <Modal open={open} onClose={onClose} title={noticia ? 'Editar noticia' : 'Nueva noticia'}>
      <form onSubmit={handleSubmit(onSubmit)} className="space-y-4" noValidate>
        {guardar.isError && <Alert variant="danger">{mensajeError(guardar.error)}</Alert>}
        {!noticia && (
          <p className="text-xs text-ash">
            Al publicarla, todos los clientes reciben una notificación.
          </p>
        )}
        <Field label="Título" htmlFor="nf-titulo" required error={errors.titulo?.message}>
          <Input id="nf-titulo" {...register('titulo')} />
        </Field>
        <Field
          label="Texto"
          htmlFor="nf-texto"
          required
          error={errors.texto?.message}
          hint={`${watch('texto').length}/1000`}
        >
          <Textarea id="nf-texto" {...register('texto')} className="min-h-28" />
        </Field>
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          <Field label="Tipo" htmlFor="nf-tipo">
            <Select id="nf-tipo" {...register('tipo')}>
              {TIPOS_NOTICIA.map((t) => (
                <option key={t.id} value={t.id}>
                  {t.label}
                </option>
              ))}
            </Select>
          </Field>
          <Field
            label="Vigente hasta"
            htmlFor="nf-vigente"
            hint="Vacío = no vence"
            error={errors.vigenteHasta?.message}
          >
            <Input id="nf-vigente" type="date" {...register('vigenteHasta')} />
          </Field>
        </div>
        <Field label="Enlace (opcional)" htmlFor="nf-enlace" error={errors.enlace?.message}>
          <Input id="nf-enlace" inputMode="url" placeholder="https://…" {...register('enlace')} />
        </Field>
        <Field
          label="Imagen (opcional)"
          htmlFor="nf-img"
          hint="Enlace a una imagen. Si lo dejas vacío se usa una por tipo."
          error={errors.imagenUrl?.message}
        >
          <Input id="nf-img" inputMode="url" placeholder="https://…" {...register('imagenUrl')} />
        </Field>
        <div className="flex justify-end gap-2 pt-2">
          <Button type="button" variant="secondary" onClick={onClose} disabled={guardar.isPending}>
            Cancelar
          </Button>
          <Button type="submit" loading={guardar.isPending}>
            {noticia ? 'Guardar' : 'Publicar'}
          </Button>
        </div>
      </form>
    </Modal>
  )
}
