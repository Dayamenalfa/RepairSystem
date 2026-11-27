import { useState } from 'react'
import { ExternalLink, Plus } from 'lucide-react'
import {
  Alert,
  Button,
  Card,
  DomicilioStatusBadge,
  EmptyState,
  Pagination,
  Skeleton,
} from '@/components/ui'
import { CancelarDomicilioModal } from '@/components/cliente/CancelarDomicilioModal'
import { DomicilioFormModal } from '@/components/cliente/DomicilioFormModal'
import { useDomicilios } from '@/hooks/useDomicilios'
import { formatFecha } from '@/lib/formatters'
import type { SolicitudDomicilio } from '@/types'

export function ClienteDomicilioPage() {
  const [pagina, setPagina] = useState(0)
  const [formOpen, setFormOpen] = useState(false)
  const [nueva, setNueva] = useState<SolicitudDomicilio | null>(null)
  const [cancelar, setCancelar] = useState<SolicitudDomicilio | null>(null)
  const { data, isPending, isError } = useDomicilios(pagina)

  return (
    <div className="max-w-4xl space-y-6">
      <div className="flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
        <div>
          <h1 className="text-heading">Domicilio</h1>
          <p className="mt-1 text-body-sm text-ash">
            Pide que recojan tu equipo o que te lo entreguen reparado.
          </p>
        </div>
        <Button leftIcon={<Plus size={16} />} onClick={() => setFormOpen(true)}>
          Nueva solicitud
        </Button>
      </div>

      {nueva && (
        <Alert variant="success" title="Solicitud creada" onClose={() => setNueva(null)}>
          <p className="mb-3">
            Para agilizar, envíala por WhatsApp a la mensajería. El mensaje ya queda escrito.
          </p>
          <a
            href={nueva.whatsappUrl}
            target="_blank"
            rel="noopener noreferrer"
            className="inline-flex items-center gap-2 border border-accent bg-accent px-4 py-2 text-body-sm font-medium text-canvas hover:bg-accent-hover"
          >
            Enviar por WhatsApp <ExternalLink size={14} />
          </a>
        </Alert>
      )}

      {isPending ? (
        <Skeleton className="h-40 w-full" />
      ) : isError ? (
        <EmptyState title="Error al cargar" description="No pudimos obtener tus solicitudes." />
      ) : !data?.content.length ? (
        <EmptyState
          title="Aún no tienes solicitudes"
          description="Crea una para coordinar la recogida o la entrega de tu equipo."
        />
      ) : (
        <>
          <div className="grid grid-cols-1 gap-4">
            {data.content.map((d) => {
              const activa = d.estado === 'PENDIENTE' || d.estado === 'CONFIRMADA'
              return (
                <Card key={d.id} className="space-y-3">
                  <div className="flex flex-wrap items-start justify-between gap-2">
                    <div>
                      <p className="font-bold text-carbon">
                        {d.tipo === 'RECOGIDA' ? 'Recogida' : 'Entrega'}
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
                    {d.fechaPreferida
                      ? `Fecha preferida: ${formatFecha(d.fechaPreferida)}`
                      : 'Sin fecha preferida'}
                    {d.ventanaHoraria ? ` · ${d.ventanaHoraria}` : ''}
                  </p>
                  {d.referencias && (
                    <p className="text-xs text-ash">Referencias: {d.referencias}</p>
                  )}
                  {d.estado === 'CANCELADA' && d.motivoCancelacion && (
                    <p className="text-xs text-ash">Motivo: {d.motivoCancelacion}</p>
                  )}
                  {activa && (
                    <div className="flex flex-wrap gap-2">
                      <a
                        href={d.whatsappUrl}
                        target="_blank"
                        rel="noopener noreferrer"
                        className="inline-flex items-center gap-2 border border-carbon px-3 py-1.5 text-xs font-medium text-carbon hover:bg-carbon hover:text-canvas"
                      >
                        Enviar por WhatsApp <ExternalLink size={12} />
                      </a>
                      <Button size="sm" variant="secondary" onClick={() => setCancelar(d)}>
                        Cancelar
                      </Button>
                    </div>
                  )}
                </Card>
              )
            })}
          </div>
          <Pagination
            page={data.page}
            totalPages={data.totalPages}
            totalElements={data.totalElements}
            onChange={setPagina}
          />
        </>
      )}

      <DomicilioFormModal
        open={formOpen}
        onClose={() => setFormOpen(false)}
        onCreada={(s) => {
          setFormOpen(false)
          setNueva(s)
        }}
      />
      <CancelarDomicilioModal solicitud={cancelar} onClose={() => setCancelar(null)} />
    </div>
  )
}
