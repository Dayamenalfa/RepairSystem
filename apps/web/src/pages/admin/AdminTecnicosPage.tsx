import { useState } from 'react'
import { Check, FileText, X } from 'lucide-react'
import {
  Alert,
  Badge,
  Button,
  Card,
  ConfirmModal,
  EmptyState,
  Pagination,
  Skeleton,
  Table,
  Tabs,
} from '@/components/ui'
import { RechazoTecnicoModal } from '@/components/admin/RechazoTecnicoModal'
import { useDecidirTecnico, useTecnicosAdmin } from '@/hooks/useAdminTecnicos'
import { adminService } from '@/services/adminService'
import { mensajeError } from '@/lib/errores'
import { formatDateTime } from '@/lib/format'
import type { TecnicoPendiente, Verificacion } from '@/types'

const BADGE: Record<Verificacion, { variant: 'warning' | 'success' | 'danger'; texto: string }> = {
  PENDIENTE: { variant: 'warning', texto: 'Pendiente' },
  APROBADO: { variant: 'success', texto: 'Aprobado' },
  RECHAZADO: { variant: 'danger', texto: 'Rechazado' },
}

export function AdminTecnicosPage() {
  const [tab, setTab] = useState<Verificacion>('PENDIENTE')
  const [page, setPage] = useState(0)
  const [aprobar, setAprobar] = useState<TecnicoPendiente | null>(null)
  const [rechazar, setRechazar] = useState<TecnicoPendiente | null>(null)
  const [errorCert, setErrorCert] = useState<string | null>(null)

  const { data, isPending, isError } = useTecnicosAdmin(tab, page)
  const decidir = useDecidirTecnico()

  async function verCertificado(t: TecnicoPendiente) {
    setErrorCert(null)
    // Se abre la pestaña antes de la descarga para que el navegador no la bloquee.
    const ventana = window.open('', '_blank')
    try {
      const blob = await adminService.certificado(t.id)
      const url = URL.createObjectURL(blob)
      if (ventana) ventana.location.href = url
      else window.location.href = url
    } catch (e) {
      ventana?.close()
      setErrorCert(mensajeError(e, 'No pudimos abrir el certificado.'))
    }
  }

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-heading">Verificar técnicos</h1>
        <p className="mt-1 text-body-sm text-ash">
          Revisa el certificado de cada técnico y aprueba o rechaza su registro.
        </p>
      </div>

      <Tabs
        tabs={[
          { id: 'PENDIENTE', label: 'Pendientes' },
          { id: 'APROBADO', label: 'Aprobados' },
          { id: 'RECHAZADO', label: 'Rechazados' },
        ]}
        active={tab}
        onChange={(id) => {
          setTab(id)
          setPage(0)
        }}
      />

      {errorCert && (
        <Alert variant="danger" onClose={() => setErrorCert(null)}>
          {errorCert}
        </Alert>
      )}
      {decidir.isError && <Alert variant="danger">{mensajeError(decidir.error)}</Alert>}

      {isError ? (
        <EmptyState title="Error al cargar" description="No pudimos obtener los técnicos." />
      ) : (
        <div className="hidden border border-concrete md:block">
          <Table className="border-0">
            <Table.Head>
              <tr>
                <Table.Th>Técnico</Table.Th>
                <Table.Th>Taller</Table.Th>
                <Table.Th>Registro</Table.Th>
                <Table.Th>Estado</Table.Th>
                <Table.Th>Certificado</Table.Th>
                {tab === 'PENDIENTE' && <Table.Th align="right">Decisión</Table.Th>}
              </tr>
            </Table.Head>
            <Table.Body>
              {isPending ? (
                <Table.Skeleton cols={tab === 'PENDIENTE' ? 6 : 5} rows={3} />
              ) : !data?.content.length ? (
                <Table.Empty cols={tab === 'PENDIENTE' ? 6 : 5}>
                  <EmptyState
                    borderless
                    title={
                      tab === 'PENDIENTE' ? 'No hay técnicos por revisar' : 'No hay técnicos aquí'
                    }
                    description={
                      tab === 'PENDIENTE'
                        ? 'Cuando alguien se registre como técnico, aparecerá en esta lista.'
                        : undefined
                    }
                  />
                </Table.Empty>
              ) : (
                data.content.map((t) => (
                  <Table.Row key={t.id}>
                    <Table.Td>
                      <p className="font-bold">
                        {t.nombres} {t.apellidos}
                      </p>
                      <p className="text-xs text-ash">{t.email}</p>
                    </Table.Td>
                    <Table.Td>{t.nombreTaller}</Table.Td>
                    <Table.Td className="whitespace-nowrap">
                      {formatDateTime(t.fechaCarga)}
                    </Table.Td>
                    <Table.Td>
                      <Badge variant={BADGE[t.verificacion].variant}>
                        {BADGE[t.verificacion].texto}
                      </Badge>
                      {t.verificacion === 'RECHAZADO' && t.motivoRechazo && (
                        <p className="mt-1 max-w-48 text-xs text-ash">{t.motivoRechazo}</p>
                      )}
                    </Table.Td>
                    <Table.Td>
                      <Button
                        variant="secondary"
                        size="sm"
                        leftIcon={<FileText size={14} />}
                        onClick={() => verCertificado(t)}
                      >
                        Ver
                      </Button>
                    </Table.Td>
                    {tab === 'PENDIENTE' && (
                      <Table.Td align="right">
                        <div className="flex justify-end gap-2">
                          <Button
                            size="sm"
                            leftIcon={<Check size={14} />}
                            onClick={() => setAprobar(t)}
                          >
                            Aprobar
                          </Button>
                          <Button
                            size="sm"
                            variant="danger"
                            leftIcon={<X size={14} />}
                            onClick={() => setRechazar(t)}
                          >
                            Rechazar
                          </Button>
                        </div>
                      </Table.Td>
                    )}
                  </Table.Row>
                ))
              )}
            </Table.Body>
          </Table>
          {data && (
            <Pagination
              page={data.page}
              totalPages={data.totalPages}
              totalElements={data.totalElements}
              onChange={setPage}
            />
          )}
        </div>
      )}

      {!isError && (
        <div className="space-y-4 md:hidden">
          {isPending ? (
            <Skeleton className="h-40 w-full" />
          ) : !data?.content.length ? (
            <EmptyState
              title={tab === 'PENDIENTE' ? 'No hay técnicos por revisar' : 'No hay técnicos aquí'}
            />
          ) : (
            data.content.map((t) => (
              <Card key={t.id} className="space-y-3">
                <div className="flex items-start justify-between gap-2">
                  <div className="min-w-0">
                    <p className="font-bold text-carbon">
                      {t.nombres} {t.apellidos}
                    </p>
                    <p className="truncate text-xs text-ash">{t.email}</p>
                  </div>
                  <Badge variant={BADGE[t.verificacion].variant}>
                    {BADGE[t.verificacion].texto}
                  </Badge>
                </div>
                <p className="text-body-sm text-carbon">{t.nombreTaller}</p>
                <p className="text-xs text-ash">Registro: {formatDateTime(t.fechaCarga)}</p>
                {t.verificacion === 'RECHAZADO' && t.motivoRechazo && (
                  <p className="text-xs text-ash">Motivo: {t.motivoRechazo}</p>
                )}
                <div className="flex flex-wrap gap-2">
                  <Button
                    variant="secondary"
                    size="sm"
                    leftIcon={<FileText size={14} />}
                    onClick={() => verCertificado(t)}
                  >
                    Ver certificado
                  </Button>
                  {t.verificacion === 'PENDIENTE' && (
                    <>
                      <Button
                        size="sm"
                        leftIcon={<Check size={14} />}
                        onClick={() => setAprobar(t)}
                      >
                        Aprobar
                      </Button>
                      <Button
                        size="sm"
                        variant="danger"
                        leftIcon={<X size={14} />}
                        onClick={() => setRechazar(t)}
                      >
                        Rechazar
                      </Button>
                    </>
                  )}
                </div>
              </Card>
            ))
          )}
          {data && (
            <Pagination
              page={data.page}
              totalPages={data.totalPages}
              totalElements={data.totalElements}
              onChange={setPage}
            />
          )}
        </div>
      )}

      <ConfirmModal
        open={!!aprobar}
        onClose={() => setAprobar(null)}
        title="Aprobar técnico"
        message={
          aprobar
            ? `${aprobar.nombres} ${aprobar.apellidos} (${aprobar.nombreTaller}) podrá iniciar sesión y atender órdenes.`
            : ''
        }
        confirmLabel="Aprobar"
        loading={decidir.isPending}
        onConfirm={() =>
          aprobar &&
          decidir.mutate(
            { id: aprobar.id, decision: 'APROBADO' },
            { onSuccess: () => setAprobar(null) },
          )
        }
      />
      <RechazoTecnicoModal tecnico={rechazar} onClose={() => setRechazar(null)} />
    </div>
  )
}
