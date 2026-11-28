import { useState } from 'react'
import { ExternalLink } from 'lucide-react'
import {
  Alert,
  Button,
  Card,
  DomicilioStatusBadge,
  EmptyState,
  Pagination,
  Skeleton,
} from '@/components/ui'
import { useCambiarEstadoDomicilio, useDomicilios } from '@/hooks/useDomicilios'
import { formatFecha } from '@/lib/formatters'
import { mensajeError } from '@/lib/errores'
import type { SolicitudDomicilio } from '@/types'

// Cada paso del técnico: PENDIENTE → CONFIRMADA → RECOGIDA (o ENTREGADA).
function siguientePaso(d: SolicitudDomicilio) {
  if (d.estado === 'PENDIENTE') return { estado: 'CONFIRMADA' as const, texto: 'Confirmar' }
  if (d.estado === 'CONFIRMADA')
    return d.tipo === 'RECOGIDA'
      ? { estado: 'RECOGIDA' as const, texto: 'Marcar como recogido' }
      : { estado: 'ENTREGADA' as const, texto: 'Marcar como entregado' }
  return null
}

export function TecnicoDomiciliosPage() {
  const [pagina, setPagina] = useState(0)
  const { data, isPending, isError } = useDomicilios(pagina)
  const cambiar = useCambiarEstadoDomicilio()

  return (
    <div className="max-w-4xl space-y-6">
      <div>
        <h1 className="text-heading">Domicilios</h1>
        <p className="mt-1 text-body-sm text-ash">
          Solicitudes de recogida y entrega de tus clientes.
        </p>
      </div>

      {cambiar.isError && <Alert variant="danger">{mensajeError(cambiar.error)}</Alert>}

      {isPending ? (
        <Skeleton className="h-40 w-full" />
      ) : isError ? (
        <EmptyState title="Error al cargar" description="No pudimos obtener las solicitudes." />
      ) : !data.content.length ? (
        <EmptyState
          title="Sin solicitudes"
          description="Cuando un cliente pida un domicilio aparecerá aquí."
        />
      ) : (
        <>
          <ul className="space-y-4">
            {data.content.map((d) => {
              const paso = siguientePaso(d)
              return (
                <li key={d.id}>
                  <Card className="space-y-3">
                    <div className="flex flex-wrap items-start justify-between gap-2">
                      <div>
                        <p className="font-bold text-carbon">
                          {d.tipo === 'RECOGIDA' ? 'Recogida' : 'Entrega'} · {d.clienteNombre}
                          {d.codigoSeguimiento && (
                            <span className="ml-2 font-mono text-xs font-normal text-ash">
                              {d.codigoSeguimiento}
                            </span>
                          )}
                        </p>
                        <p className="text-body-sm text-carbon">
                          {d.direccion}
                          {d.barrio ? `, ${d.barrio}` : ''}
                        </p>
                      </div>
                      <DomicilioStatusBadge estado={d.estado} />
                    </div>
                    <p className="text-xs text-ash">
                      Tel. {d.clienteTelefono || '—'}
                      {d.fechaPreferida ? ` · ${formatFecha(d.fechaPreferida)}` : ''}
                      {d.ventanaHoraria ? ` · ${d.ventanaHoraria}` : ''}
                    </p>
                    {d.referencias && (
                      <p className="text-xs text-ash">Referencias: {d.referencias}</p>
                    )}
                    {d.estado === 'CANCELADA' && d.motivoCancelacion && (
                      <p className="text-xs text-ash">
                        Cancelada por el cliente: {d.motivoCancelacion}
                      </p>
                    )}
                    <div className="flex flex-wrap gap-2">
                      {paso && (
                        <Button
                          size="sm"
                          loading={cambiar.isPending && cambiar.variables?.id === d.id}
                          onClick={() => cambiar.mutate({ id: d.id, estado: paso.estado })}
                        >
                          {paso.texto}
                        </Button>
                      )}
                      <a
                        href={d.whatsappUrl}
                        target="_blank"
                        rel="noopener noreferrer"
                        className="inline-flex items-center gap-2 border border-carbon px-3 py-1.5 text-xs font-medium text-carbon hover:bg-carbon hover:text-canvas"
                      >
                        WhatsApp <ExternalLink size={12} />
                        <span className="sr-only"> (se abre en otra pestaña)</span>
                      </a>
                    </div>
                  </Card>
                </li>
              )
            })}
          </ul>
          <Pagination
            page={data.page}
            totalPages={data.totalPages}
            totalElements={data.totalElements}
            onChange={setPagina}
          />
        </>
      )}
    </div>
  )
}
