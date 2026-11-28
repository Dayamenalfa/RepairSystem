import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import {
  Alert,
  Button,
  Card,
  ConfirmModal,
  EmptyState,
  Field,
  Input,
  Pagination,
  Select,
  Skeleton,
  Textarea,
} from '@/components/ui'
import { CotizacionCard } from '@/components/cotizar/CotizacionCard'
import { useDispositivos } from '@/hooks/useDispositivos'
import {
  useCotizaciones,
  useCrearCotizacion,
  useOpcionesCatalogo,
  useResponderCotizacion,
} from '@/hooks/useCotizaciones'
import { mensajeError } from '@/lib/errores'
import { cotizacionSchema, type CotizacionFormValues } from '@/lib/schemas'
import { cn } from '@/lib/cn'
import type { Cotizacion, TipoDispositivo } from '@/types'

const TIPOS: { id: TipoDispositivo; label: string }[] = [
  { id: 'CELULAR', label: 'Celular' },
  { id: 'PORTATIL', label: 'Portátil' },
  { id: 'TABLET', label: 'Tablet' },
  { id: 'CONSOLA', label: 'Consola' },
  { id: 'TELEVISOR', label: 'Televisor' },
  { id: 'CONTROL', label: 'Control' },
  { id: 'OTRO', label: 'Otro' },
]

const PASOS = ['Equipo', 'Problema', 'Revisar']

const VACIO: CotizacionFormValues = {
  dispositivoId: '',
  tipoDispositivo: 'CELULAR',
  marca: '',
  modelo: '',
  problema: '',
  descripcion: '',
}

export function ClienteCotizarPage() {
  const [paso, setPaso] = useState(0)
  const [resultado, setResultado] = useState<Cotizacion | null>(null)
  const [pagina, setPagina] = useState(0)
  const [confirmar, setConfirmar] = useState<{
    id: number
    accion: 'APROBAR' | 'RECHAZAR'
  } | null>(null)

  const { data: dispositivos } = useDispositivos()
  const { data: opciones } = useOpcionesCatalogo()
  const lista = useCotizaciones(pagina)
  const crear = useCrearCotizacion()
  const responder = useResponderCotizacion()

  const {
    register,
    handleSubmit,
    reset,
    watch,
    getValues,
    setError,
    trigger,
    formState: { errors },
  } = useForm<CotizacionFormValues>({
    resolver: zodResolver(cotizacionSchema),
    defaultValues: VACIO,
  })

  const dispositivoId = watch('dispositivoId')
  const marca = watch('marca')
  const propio = dispositivos?.find((d) => String(d.id) === dispositivoId)
  const modelosSugeridos = opciones?.modelosPorMarca[marca] ?? []

  async function siguiente() {
    if (paso === 0 && !propio) {
      // Con otro equipo, la marca y el modelo son obligatorios.
      const v = getValues()
      let falta = false
      if (!v.marca.trim()) {
        setError('marca', { message: 'Escribe la marca' })
        falta = true
      }
      if (!v.modelo.trim()) {
        setError('modelo', { message: 'Escribe el modelo' })
        falta = true
      }
      if (falta) return
    }
    if (paso === 1 && !(await trigger('problema'))) return
    setPaso((p) => p + 1)
  }

  const enviar = (v: CotizacionFormValues) =>
    crear.mutate(
      propio
        ? {
            dispositivoId: propio.id,
            problema: v.problema.trim(),
            descripcion: v.descripcion.trim() || undefined,
          }
        : {
            tipoDispositivo: v.tipoDispositivo as TipoDispositivo,
            marca: v.marca.trim(),
            modelo: v.modelo.trim(),
            problema: v.problema.trim(),
            descripcion: v.descripcion.trim() || undefined,
          },
      {
        onSuccess: (c) => {
          setResultado(c)
          reset(VACIO)
          setPaso(0)
        },
      },
    )

  return (
    <div className="max-w-4xl space-y-10">
      <div>
        <h1 className="text-heading">Cotizar una reparación</h1>
        <p className="mt-1 text-body-sm text-ash">
          Cuéntanos qué le pasa a tu equipo y te damos un precio estimado.
        </p>
      </div>

      {resultado ? (
        <section className="space-y-4" aria-live="polite">
          {resultado.estado === 'COTIZADA' && (
            <Alert variant="success" title="Tu cotización está lista">
              Revisa el detalle y decide si la apruebas.
            </Alert>
          )}
          {resultado.estado === 'PENDIENTE_REVISION' && (
            <Alert variant="info" title="Solicitud enviada">
              No encontramos un precio automático para este caso, así que el técnico la revisará.
            </Alert>
          )}
          {resultado.estado === 'APROBADA' && (
            <Alert variant="success" title="Cotización aprobada">
              Creamos tu reparación. Puedes seguirla desde “Mis reparaciones”.
            </Alert>
          )}
          {resultado.estado === 'RECHAZADA' && (
            <Alert variant="info" title="Cotización rechazada">
              No pasa nada: puedes pedir otra cuando quieras.
            </Alert>
          )}
          <CotizacionCard
            cotizacion={resultado}
            detallada
            onAprobar={() => setConfirmar({ id: resultado.id, accion: 'APROBAR' })}
            onRechazar={() => setConfirmar({ id: resultado.id, accion: 'RECHAZAR' })}
          />
          <Button variant="secondary" onClick={() => setResultado(null)}>
            Hacer otra cotización
          </Button>
        </section>
      ) : (
        <Card>
          <ol className="mb-6 flex gap-2" aria-label="Pasos">
            {PASOS.map((nombre, i) => (
              <li
                key={nombre}
                aria-current={i === paso ? 'step' : undefined}
                className={cn(
                  'flex-1 border-b-2 pb-2 text-body-sm',
                  i === paso
                    ? 'border-accent font-bold text-carbon'
                    : i < paso
                      ? 'border-carbon text-carbon'
                      : 'border-concrete text-ash',
                )}
              >
                {i + 1}. {nombre}
              </li>
            ))}
          </ol>

          <form onSubmit={handleSubmit(enviar)} className="space-y-4" noValidate>
            {crear.isError && <Alert variant="danger">{mensajeError(crear.error)}</Alert>}

            {paso === 0 && (
              <>
                <Field label="¿Qué equipo es?" htmlFor="cot-disp">
                  <Select id="cot-disp" {...register('dispositivoId')}>
                    <option value="">Otro equipo (lo escribo)</option>
                    {dispositivos?.map((d) => (
                      <option key={d.id} value={d.id}>
                        {d.marca} {d.modelo}
                      </option>
                    ))}
                  </Select>
                </Field>
                {!propio && (
                  <>
                    <Field label="Tipo de equipo" htmlFor="cot-tipo">
                      <Select id="cot-tipo" {...register('tipoDispositivo')}>
                        {TIPOS.map((t) => (
                          <option key={t.id} value={t.id}>
                            {t.label}
                          </option>
                        ))}
                      </Select>
                    </Field>
                    <Field
                      label="Marca"
                      htmlFor="cot-marca"
                      required
                      error={errors.marca?.message}
                      hint="Elige de la lista o escribe la tuya"
                    >
                      <Input
                        id="cot-marca"
                        list="cot-marcas"
                        autoComplete="off"
                        {...register('marca')}
                        placeholder="Ej: Samsung"
                      />
                      <datalist id="cot-marcas">
                        {opciones?.marcas.map((m) => (
                          <option key={m} value={m} />
                        ))}
                      </datalist>
                    </Field>
                    <Field
                      label="Modelo"
                      htmlFor="cot-modelo"
                      required
                      error={errors.modelo?.message}
                    >
                      <Input
                        id="cot-modelo"
                        list="cot-modelos"
                        autoComplete="off"
                        {...register('modelo')}
                        placeholder="Ej: Galaxy S22"
                      />
                      <datalist id="cot-modelos">
                        {modelosSugeridos.map((m) => (
                          <option key={m} value={m} />
                        ))}
                      </datalist>
                    </Field>
                  </>
                )}
              </>
            )}

            {paso === 1 && (
              <>
                <Field
                  label="Problema o mantenimiento"
                  htmlFor="cot-problema"
                  required
                  error={errors.problema?.message}
                  hint="Elige de la lista o descríbelo con tus palabras"
                >
                  <Input
                    id="cot-problema"
                    list="cot-problemas"
                    autoComplete="off"
                    {...register('problema')}
                    placeholder="Ej: Cambio de pantalla"
                  />
                  <datalist id="cot-problemas">
                    {opciones?.problemas.map((p) => (
                      <option key={p} value={p} />
                    ))}
                  </datalist>
                </Field>
                <Field
                  label="Descripción (opcional)"
                  htmlFor="cot-desc"
                  error={errors.descripcion?.message}
                >
                  <Textarea
                    id="cot-desc"
                    {...register('descripcion')}
                    placeholder="Cuándo empezó, golpes, humedad, etc."
                  />
                </Field>
              </>
            )}

            {paso === 2 && (
              <div className="space-y-3 text-body-sm">
                <p className="text-ash">Revisa los datos antes de enviar.</p>
                <dl className="space-y-2 border border-concrete p-4">
                  <div>
                    <dt className="text-ash">Equipo</dt>
                    <dd className="font-bold text-carbon">
                      {propio
                        ? `${propio.marca} ${propio.modelo}`
                        : `${watch('marca')} ${watch('modelo')}`}
                    </dd>
                  </div>
                  <div>
                    <dt className="text-ash">Problema</dt>
                    <dd className="font-bold text-carbon">{watch('problema')}</dd>
                  </div>
                  {watch('descripcion') && (
                    <div>
                      <dt className="text-ash">Descripción</dt>
                      <dd className="text-carbon">{watch('descripcion')}</dd>
                    </div>
                  )}
                </dl>
              </div>
            )}

            <div className="flex justify-between gap-2 pt-2">
              <Button
                type="button"
                variant="secondary"
                onClick={() => setPaso((p) => p - 1)}
                disabled={paso === 0 || crear.isPending}
              >
                Atrás
              </Button>
              {paso < 2 ? (
                <Button key="siguiente" type="button" onClick={siguiente}>
                  Siguiente
                </Button>
              ) : (
                <Button key="pedir" type="submit" loading={crear.isPending}>
                  Pedir cotización
                </Button>
              )}
            </div>
          </form>
        </Card>
      )}

      <section className="space-y-4">
        <h2 className="text-heading">Mis cotizaciones</h2>
        {lista.isPending ? (
          <Skeleton className="h-32 w-full" />
        ) : lista.isError ? (
          <EmptyState title="Error al cargar" description="No pudimos obtener tus cotizaciones." />
        ) : !lista.data?.content.length ? (
          <EmptyState
            title="Aún no tienes cotizaciones"
            description="Cuando pidas una, aparecerá aquí."
          />
        ) : (
          <>
            <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
              {lista.data.content.map((c) => (
                <CotizacionCard
                  key={c.id}
                  cotizacion={c}
                  onAprobar={() => setConfirmar({ id: c.id, accion: 'APROBAR' })}
                  onRechazar={() => setConfirmar({ id: c.id, accion: 'RECHAZAR' })}
                />
              ))}
            </div>
            <Pagination
              page={lista.data.page}
              totalPages={lista.data.totalPages}
              totalElements={lista.data.totalElements}
              onChange={setPagina}
            />
          </>
        )}
      </section>

      <ConfirmModal
        open={!!confirmar}
        onClose={() => {
          setConfirmar(null)
          responder.reset()
        }}
        title={confirmar?.accion === 'APROBAR' ? 'Aprobar cotización' : 'Rechazar cotización'}
        message={
          responder.isError
            ? mensajeError(responder.error)
            : confirmar?.accion === 'APROBAR'
              ? 'Al aprobar, se crea tu orden de reparación con este precio.'
              : 'Si la rechazas, no se crea ninguna orden.'
        }
        confirmLabel={confirmar?.accion === 'APROBAR' ? 'Aprobar' : 'Rechazar'}
        confirmVariant={confirmar?.accion === 'APROBAR' ? 'primary' : 'danger'}
        loading={responder.isPending}
        onConfirm={() =>
          confirmar &&
          responder.mutate(confirmar, {
            onSuccess: (c) => {
              setConfirmar(null)
              setResultado((r) => (r && r.id === c.id ? c : r))
            },
          })
        }
      />
    </div>
  )
}
