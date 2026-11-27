import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { Alert, Button, Field, FileUpload, Input, Select } from '@/components/ui'
import { useSubirFoto } from '@/hooks/useOrdenes'
import { reducirImagen } from '@/lib/imagen'
import { mensajeError } from '@/lib/errores'
import { fotoSchema, type FotoFormValues } from '@/lib/schemas'
import { urlArchivo } from '@/lib/urlArchivo'
import type { FotoOrden } from '@/types'

const MOMENTO_LABEL: Record<FotoOrden['momento'], string> = {
  RECEPCION: 'Recepción',
  PROCESO: 'En proceso',
  ENTREGA: 'Entrega',
}

const MAX_FOTOS = 12

interface Props {
  ordenId: number
  fotos: FotoOrden[]
}

export function FotosOrden({ ordenId, fotos }: Props) {
  const [archivo, setArchivo] = useState<File | null>(null)
  const [errorArchivo, setErrorArchivo] = useState<string | null>(null)
  const subir = useSubirFoto(ordenId)
  const {
    register,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm<FotoFormValues>({
    resolver: zodResolver(fotoSchema),
    defaultValues: { momento: 'PROCESO', descripcion: '' },
  })

  const llena = fotos.length >= MAX_FOTOS

  const onSubmit = async (v: FotoFormValues) => {
    if (!archivo) {
      setErrorArchivo('Selecciona una foto')
      return
    }
    setErrorArchivo(null)
    const reducida = await reducirImagen(archivo)
    subir.mutate(
      { archivo: reducida, momento: v.momento, descripcion: v.descripcion.trim() || undefined },
      {
        onSuccess: () => {
          setArchivo(null)
          reset({ momento: v.momento, descripcion: '' })
        },
      },
    )
  }

  return (
    <div className="space-y-6">
      {fotos.length === 0 ? (
        <p className="text-body-sm text-ash">Aún no hay fotos de esta orden.</p>
      ) : (
        <ul className="grid grid-cols-2 gap-4 sm:grid-cols-3 lg:grid-cols-4">
          {fotos.map((f) => (
            <li key={f.id} className="border border-concrete p-2">
              <a href={urlArchivo(f.url)} target="_blank" rel="noreferrer">
                <img
                  src={urlArchivo(f.url)}
                  alt={f.descripcion || `Foto de ${MOMENTO_LABEL[f.momento].toLowerCase()}`}
                  className="mb-2 h-32 w-full bg-fog object-cover"
                />
              </a>
              <p className="text-xs font-bold text-carbon">{MOMENTO_LABEL[f.momento]}</p>
              {f.descripcion && <p className="text-xs text-ash">{f.descripcion}</p>}
            </li>
          ))}
        </ul>
      )}

      {llena ? (
        <Alert variant="info">Esta orden ya tiene el máximo de {MAX_FOTOS} fotos.</Alert>
      ) : (
        <form
          onSubmit={handleSubmit(onSubmit)}
          className="space-y-4 border-t border-concrete pt-6"
          noValidate
        >
          <h3 className="text-body-sm font-bold text-carbon">Agregar foto</h3>
          {subir.isError && <Alert variant="danger">{mensajeError(subir.error)}</Alert>}
          <FileUpload
            label="Foto del equipo"
            accept="image/jpeg,image/png"
            maxSizeMB={8}
            value={archivo}
            onChange={(f) => {
              setArchivo(f)
              setErrorArchivo(null)
            }}
            error={errorArchivo ?? undefined}
            hint="Se reduce a 1600 px antes de subirla"
          />
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <Field label="Momento" htmlFor="foto-momento" error={errors.momento?.message}>
              <Select id="foto-momento" {...register('momento')}>
                <option value="RECEPCION">Recepción</option>
                <option value="PROCESO">En proceso</option>
                <option value="ENTREGA">Entrega</option>
              </Select>
            </Field>
            <Field
              label="Descripción (opcional)"
              htmlFor="foto-desc"
              error={errors.descripcion?.message}
            >
              <Input id="foto-desc" {...register('descripcion')} />
            </Field>
          </div>
          <div className="flex justify-end">
            <Button type="submit" loading={subir.isPending}>
              Subir foto
            </Button>
          </div>
        </form>
      )}
    </div>
  )
}
