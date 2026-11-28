import { useEffect, useMemo, useState } from 'react'
import { ExternalLink } from 'lucide-react'
import { Badge, Card, EmptyState, Field, Input, Select, Skeleton, Tabs } from '@/components/ui'
import { useEnlacesTienda, useMarcasTienda } from '@/hooks/useTienda'
import type { CategoriaTienda } from '@/types'

const CATEGORIAS: Record<CategoriaTienda, string> = {
  CONTROLES: 'Controles',
  CABLES: 'Cables',
  CABEZALES: 'Cabezales',
  KITS_LIMPIEZA: 'Kits de limpieza',
  PANTALLAS: 'Pantallas',
  BATERIAS: 'Baterías',
  OTROS: 'Otros',
}

export function ClienteTiendaPage() {
  const marcas = useMarcasTienda()
  const [marca, setMarca] = useState('')
  const [modelo, setModelo] = useState('')
  const [categoria, setCategoria] = useState('')
  const [q, setQ] = useState('')

  // Al cargar, se abre la primera marca.
  useEffect(() => {
    if (!marca && marcas.data?.length) setMarca(marcas.data[0].marca)
  }, [marca, marcas.data])

  // Los modelos disponibles salen de todos los enlaces de la marca.
  const deLaMarca = useEnlacesTienda({ marca }, !!marca)
  const modelos = useMemo(
    () =>
      [...new Set((deLaMarca.data ?? []).map((e) => e.modelo).filter(Boolean))].sort() as string[],
    [deLaMarca.data],
  )

  const enlaces = useEnlacesTienda(
    {
      marca,
      modelo: modelo || undefined,
      categoria: categoria || undefined,
      q: q.trim() || undefined,
    },
    !!marca,
  )

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-heading">Tienda</h1>
        <p className="mt-1 text-body-sm text-ash">
          Repuestos y accesorios recomendados por el taller. Los enlaces se abren en la tienda.
        </p>
      </div>

      {marcas.isPending ? (
        <Skeleton className="h-64 w-full" />
      ) : marcas.isError ? (
        <EmptyState title="Error al cargar" description="No pudimos obtener la tienda." />
      ) : !marcas.data?.length ? (
        <EmptyState
          title="La tienda está vacía"
          description="El taller aún no ha publicado enlaces."
        />
      ) : (
        <>
          <Tabs
            tabs={marcas.data.map((m) => ({ id: m.marca, label: m.marca, count: m.cantidad }))}
            active={marca}
            onChange={(id) => {
              setMarca(id)
              setModelo('')
              setCategoria('')
              setQ('')
            }}
          />

          <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
            <Field label="Buscar" htmlFor="t-q">
              <Input
                id="t-q"
                value={q}
                onChange={(e) => setQ(e.target.value)}
                placeholder="Nombre, modelo o tienda"
              />
            </Field>
            <Field label="Modelo" htmlFor="t-modelo">
              <Select id="t-modelo" value={modelo} onChange={(e) => setModelo(e.target.value)}>
                <option value="">Todos</option>
                {modelos.map((m) => (
                  <option key={m} value={m}>
                    {m}
                  </option>
                ))}
              </Select>
            </Field>
            <Field label="Categoría" htmlFor="t-cat">
              <Select id="t-cat" value={categoria} onChange={(e) => setCategoria(e.target.value)}>
                <option value="">Todas</option>
                {(Object.keys(CATEGORIAS) as CategoriaTienda[]).map((c) => (
                  <option key={c} value={c}>
                    {CATEGORIAS[c]}
                  </option>
                ))}
              </Select>
            </Field>
          </div>

          {enlaces.isPending ? (
            <Skeleton className="h-40 w-full" />
          ) : enlaces.isError ? (
            <EmptyState title="Error al cargar" description="No pudimos obtener los enlaces." />
          ) : !enlaces.data?.length ? (
            <EmptyState
              title="Sin resultados"
              description="Prueba con otro modelo, categoría o búsqueda."
            />
          ) : (
            <ul className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
              {enlaces.data.map((e) => (
                <li key={e.id}>
                  <Card className="flex h-full flex-col gap-3">
                    <div className="flex flex-wrap items-center gap-2">
                      <Badge>{CATEGORIAS[e.categoria]}</Badge>
                      {e.modelo && <span className="text-xs text-ash">{e.modelo}</span>}
                    </div>
                    <p className="font-bold text-carbon">{e.nombre}</p>
                    <p className="text-body-sm text-ash">{e.tienda}</p>
                    <a
                      href={e.url}
                      target="_blank"
                      rel="noopener noreferrer"
                      className="mt-auto inline-flex items-center gap-2 text-body-sm font-bold text-accent hover:underline"
                    >
                      Ver en la tienda <ExternalLink size={14} />
                      <span className="sr-only"> (se abre en otra pestaña)</span>
                    </a>
                  </Card>
                </li>
              ))}
            </ul>
          )}
        </>
      )}
    </div>
  )
}
