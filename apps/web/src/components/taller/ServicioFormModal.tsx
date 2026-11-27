import { useEffect } from 'react'
import { useFieldArray, useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { Plus, Trash2 } from 'lucide-react'
import { Alert, Button, Checkbox, Field, Input, Modal, Select } from '@/components/ui'
import { useMateriales } from '@/hooks/useMateriales'
import { useGuardarServicio } from '@/hooks/useServicios'
import { mensajeError } from '@/lib/errores'
import { formatCOP } from '@/lib/formatters'
import { servicioSchema, type ServicioFormValues } from '@/lib/schemas'
import { TIPOS_DISPOSITIVO } from '@/lib/catalogos'
import type { ServicioCatalogo } from '@/types'

interface Props {
  open: boolean
  onClose: () => void
  servicio?: ServicioCatalogo | null
}

const VACIO: ServicioFormValues = {
  tipoDispositivo: 'CELULAR',
  marca: '',
  modelo: '',
  problema: '',
  horasEstimadas: '',
  materiales: [],
  activo: true,
}

export function ServicioFormModal({ open, onClose, servicio }: Props) {
  const {
    register,
    control,
    handleSubmit,
    reset,
    watch,
    formState: { errors },
  } = useForm<ServicioFormValues>({ resolver: zodResolver(servicioSchema), defaultValues: VACIO })
  const { fields, append, remove } = useFieldArray({ control, name: 'materiales' })
  const guardar = useGuardarServicio()
  const materiales = useMateriales()

  useEffect(() => {
    if (!open) return
    guardar.reset()
    reset(
      servicio
        ? {
            tipoDispositivo: servicio.tipoDispositivo,
            marca: servicio.marca,
            modelo: servicio.modelo ?? '',
            problema: servicio.problema,
            horasEstimadas: String(servicio.horasEstimadas),
            materiales: servicio.materiales.map((m) => ({
              materialId: String(m.materialId),
              cantidad: String(m.cantidad),
            })),
            activo: servicio.activo,
          }
        : VACIO,
    )
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [open, servicio, reset])

  const lista = watch('materiales')
  const costoMateriales = lista.reduce((suma, fila) => {
    const m = materiales.data?.content.find((x) => String(x.id) === fila.materialId)
    return suma + (m ? m.costoUnitario * (Number(fila.cantidad) || 0) : 0)
  }, 0)

  const onSubmit = (v: ServicioFormValues) => {
    const ids = v.materiales.map((m) => m.materialId)
    if (new Set(ids).size !== ids.length) return // se avisa debajo de la lista
    guardar.mutate(
      {
        id: servicio?.id,
        data: {
          tipoDispositivo: v.tipoDispositivo,
          marca: v.marca.trim(),
          modelo: v.modelo.trim() || undefined,
          problema: v.problema.trim(),
          horasEstimadas: Number(v.horasEstimadas),
          materiales: v.materiales.map((m) => ({
            materialId: Number(m.materialId),
            cantidad: Number(m.cantidad),
          })),
          activo: v.activo,
        },
      },
      { onSuccess: onClose },
    )
  }

  const hayRepetidos =
    new Set(lista.map((m) => m.materialId).filter(Boolean)).size !==
    lista.map((m) => m.materialId).filter(Boolean).length

  return (
    <Modal
      open={open}
      onClose={onClose}
      title={servicio ? 'Editar servicio' : 'Nuevo servicio'}
      size="md"
    >
      <form onSubmit={handleSubmit(onSubmit)} className="space-y-4" noValidate>
        {guardar.isError && <Alert variant="danger">{mensajeError(guardar.error)}</Alert>}
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
          <Field label="Tipo de equipo" htmlFor="sf-tipo">
            <Select id="sf-tipo" {...register('tipoDispositivo')}>
              {TIPOS_DISPOSITIVO.map((t) => (
                <option key={t.id} value={t.id}>
                  {t.label}
                </option>
              ))}
            </Select>
          </Field>
          <Field label="Marca" htmlFor="sf-marca" required error={errors.marca?.message}>
            <Input id="sf-marca" {...register('marca')} />
          </Field>
          <Field
            label="Modelo"
            htmlFor="sf-modelo"
            hint="Vacío = cualquier modelo de la marca"
            error={errors.modelo?.message}
          >
            <Input id="sf-modelo" {...register('modelo')} />
          </Field>
        </div>
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
          <div className="sm:col-span-2">
            <Field label="Problema" htmlFor="sf-problema" required error={errors.problema?.message}>
              <Input id="sf-problema" {...register('problema')} placeholder="Cambio de pantalla" />
            </Field>
          </div>
          <Field
            label="Horas estimadas"
            htmlFor="sf-horas"
            required
            error={errors.horasEstimadas?.message}
          >
            <Input id="sf-horas" inputMode="decimal" {...register('horasEstimadas')} />
          </Field>
        </div>

        <fieldset className="space-y-3 border border-concrete p-4">
          <legend className="px-1 text-body-sm font-bold text-carbon">Materiales que usa</legend>
          {fields.length === 0 && (
            <p className="text-body-sm text-ash">Sin materiales: solo se cobra mano de obra.</p>
          )}
          {fields.map((f, i) => (
            <div key={f.id} className="flex flex-col gap-2 sm:flex-row sm:items-start">
              <div className="flex-1">
                <label htmlFor={`sf-mat-${i}`} className="sr-only">
                  Material {i + 1}
                </label>
                <Select id={`sf-mat-${i}`} {...register(`materiales.${i}.materialId`)}>
                  <option value="">Selecciona un material</option>
                  {materiales.data?.content
                    .filter((m) => m.activo)
                    .map((m) => (
                      <option key={m.id} value={m.id}>
                        {m.nombre} · {formatCOP(m.costoUnitario)}
                      </option>
                    ))}
                </Select>
                {errors.materiales?.[i]?.materialId && (
                  <p className="mt-1 text-xs text-status-danger">
                    {errors.materiales[i]?.materialId?.message}
                  </p>
                )}
              </div>
              <div className="sm:w-28">
                <label htmlFor={`sf-cant-${i}`} className="sr-only">
                  Cantidad {i + 1}
                </label>
                <Input
                  id={`sf-cant-${i}`}
                  inputMode="numeric"
                  placeholder="Cant."
                  {...register(`materiales.${i}.cantidad`)}
                />
                {errors.materiales?.[i]?.cantidad && (
                  <p className="mt-1 text-xs text-status-danger">
                    {errors.materiales[i]?.cantidad?.message}
                  </p>
                )}
              </div>
              <Button
                type="button"
                variant="secondary"
                aria-label={`Quitar material ${i + 1}`}
                onClick={() => remove(i)}
              >
                <Trash2 size={16} />
              </Button>
            </div>
          ))}
          {hayRepetidos && (
            <p className="text-xs text-status-danger">Hay materiales repetidos: deja uno solo.</p>
          )}
          <div className="flex flex-wrap items-center justify-between gap-2">
            <Button
              type="button"
              size="sm"
              variant="secondary"
              leftIcon={<Plus size={14} />}
              onClick={() => append({ materialId: '', cantidad: '1' })}
            >
              Agregar material
            </Button>
            <p className="text-body-sm text-ash">
              Costo de materiales:{' '}
              <strong className="text-carbon">{formatCOP(costoMateriales)}</strong>
            </p>
          </div>
        </fieldset>

        <Checkbox label="Servicio activo (se ofrece al cotizar)" {...register('activo')} />
        <div className="flex justify-end gap-2 pt-2">
          <Button type="button" variant="secondary" onClick={onClose} disabled={guardar.isPending}>
            Cancelar
          </Button>
          <Button type="submit" loading={guardar.isPending} disabled={hayRepetidos}>
            Guardar
          </Button>
        </div>
      </form>
    </Modal>
  )
}
