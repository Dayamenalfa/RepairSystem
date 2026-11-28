import { useState } from 'react'
import { Bell, Home, Star, Upload, Wrench } from 'lucide-react'
import { formatCOP, formatDate, formatDateTime } from '@/lib/format'
import {
  Alert,
  Avatar,
  Badge,
  Button,
  Card,
  Checkbox,
  ConfirmModal,
  CotizacionStatusBadge,
  DomicilioStatusBadge,
  EmptyState,
  Field,
  FileUpload,
  Input,
  Modal,
  OrderStatusBadge,
  Pagination,
  PriorityBadge,
  Rating,
  Select,
  Skeleton,
  SkeletonText,
  Spinner,
  StatCard,
  StockBadge,
  Table,
  Tabs,
  Textarea,
  Timeline,
} from '@/components/ui'
import type {
  EstadoCotizacion,
  EstadoDomicilio,
  EstadoOrden,
  PasoLineaTiempo,
  Prioridad,
} from '@/types'

function Section({ title, children }: { title: string; children: React.ReactNode }) {
  return (
    <section className="border-t border-concrete py-10">
      <h2 className="text-heading text-carbon">{title}</h2>
      <div className="mt-6">{children}</div>
    </section>
  )
}

export function UiKitPage() {
  const [tab, setTab] = useState<'en-proceso' | 'terminadas'>('en-proceso')
  const [page, setPage] = useState(0)
  const [rating, setRating] = useState(4)
  const [modalOpen, setModalOpen] = useState(false)
  const [confirmOpen, setConfirmOpen] = useState(false)
  const [certificado, setCertificado] = useState<File | null>(null)
  const [alertVisible, setAlertVisible] = useState(true)

  const estados: EstadoOrden[] = [
    'RECIBIDO',
    'EN_DIAGNOSTICO',
    'ESPERANDO_APROBACION',
    'EN_REPARACION',
    'REPARADO',
    'ENTREGADO',
    'CANCELADO',
  ]
  const prioridades: Prioridad[] = ['BAJA', 'NORMAL', 'ALTA', 'URGENTE']
  const cotizaciones: EstadoCotizacion[] = [
    'PENDIENTE_REVISION',
    'COTIZADA',
    'APROBADA',
    'RECHAZADA',
    'VENCIDA',
  ]
  const domicilios: EstadoDomicilio[] = [
    'PENDIENTE',
    'CONFIRMADA',
    'RECOGIDA',
    'ENTREGADA',
    'CANCELADA',
  ]

  const pasos: PasoLineaTiempo[] = [
    { estado: 'RECIBIDO', fecha: '2026-11-12T09:00:00-05:00', nota: 'Equipo recibido en taller' },
    { estado: 'EN_DIAGNOSTICO', fecha: '2026-11-12T14:00:00-05:00' },
    { estado: 'EN_REPARACION', fecha: '2026-11-13T10:00:00-05:00', nota: 'Cambio de pantalla' },
    { estado: 'REPARADO', fecha: '2026-11-14T16:00:00-05:00' },
  ]

  const tableData = [
    {
      id: 1,
      cliente: 'Andrés Pérez',
      dispositivo: 'Samsung Galaxy S22',
      estado: 'EN_REPARACION',
      total: 160000,
    },
    {
      id: 2,
      cliente: 'María Suárez',
      dispositivo: 'iPhone 13',
      estado: 'ENTREGADO',
      total: 720000,
    },
    {
      id: 3,
      cliente: 'Jhon Rodríguez',
      dispositivo: 'Nintendo Switch',
      estado: 'RECIBIDO',
      total: 170000,
    },
  ]
  const tableCols = ['ID', 'Cliente', 'Dispositivo', 'Estado', 'Total']
  // Anchos fijos para table-fixed
  const colWidths = ['w-16', 'w-1/4', 'w-1/3', 'w-1/6', 'w-24']

  return (
    <main className="mx-auto max-w-page px-6 py-section">
      {alertVisible && (
        <Alert
          variant="warning"
          title="Página temporal de revisión"
          onClose={() => setAlertVisible(false)}
        >
          Este kit se revisa visualmente. Se eliminará en un hito posterior.
        </Alert>
      )}

      <h1 className="mt-8 text-display-sm text-carbon md:text-display">Kit UI</h1>
      <p className="mt-2 text-body text-ash">
        Vista previa de todos los componentes del sistema de diseño. Cambia a 375px y 1280px para
        verificar el comportamiento responsivo.
      </p>

      <Section title="Alertas">
        <div className="flex flex-col gap-4">
          <Alert variant="info" title="Información">
            Este es un mensaje informativo.
          </Alert>
          <Alert variant="success" title="Éxito">
            La operación se completó correctamente.
          </Alert>
          <Alert variant="warning" title="Advertencia">
            Ten en cuenta este aviso antes de continuar.
          </Alert>
          <Alert variant="danger" title="Peligro">
            Ocurrió un error que requiere atención.
          </Alert>
          <Alert variant="info" title="Con cierre" onClose={() => {}}>
            Este mensaje se puede cerrar.
          </Alert>
        </div>
      </Section>

      <Section title="Botones">
        <div className="flex flex-wrap items-center gap-3">
          <Button variant="primary">Primario</Button>
          <Button variant="secondary">Secundario</Button>
          <Button variant="ghost">Ghost</Button>
          <Button variant="danger">Peligro</Button>
          <Button variant="primary" disabled>
            Deshabilitado
          </Button>
          <Button variant="primary" loading>
            Cargando
          </Button>
        </div>
        <div className="mt-4 flex flex-wrap items-center gap-3">
          <Button size="sm">Pequeño</Button>
          <Button size="md">Mediano</Button>
          <Button size="lg">Grande</Button>
          <Button leftIcon={<Home size={16} />}>Con ícono</Button>
        </div>
      </Section>

      <Section title="Formularios">
        <div className="grid gap-4 md:grid-cols-2">
          <Field label="Correo" htmlFor="f-email" hint="Te enviaremos el código de recuperación.">
            <Input id="f-email" type="email" placeholder="correo@example.com" />
          </Field>
          <Field label="Contraseña" htmlFor="f-pass" required>
            <Input id="f-pass" type="password" placeholder="••••••••" />
          </Field>
          <Field label="Campo con error" htmlFor="f-error" error="El correo no es válido.">
            <Input id="f-error" invalid defaultValue="no-es-un-correo" />
          </Field>
          <Field label="Tipo de dispositivo" htmlFor="f-tipo">
            <Select id="f-tipo" defaultValue="CELULAR">
              <option value="CELULAR">Celular</option>
              <option value="PORTATIL">Portátil</option>
              <option value="TABLET">Tablet</option>
            </Select>
          </Field>
          <Field label="Descripción del problema" htmlFor="f-desc" className="md:col-span-2">
            <Textarea id="f-desc" placeholder="Cuéntanos qué le pasa al dispositivo" />
          </Field>
          <div className="md:col-span-2">
            <Checkbox
              label="Acepto el tratamiento de datos personales"
              hint="Puedes revocar este consentimiento en cualquier momento."
            />
          </div>
        </div>
      </Section>

      <Section title="Badges de estado">
        <div className="flex flex-col gap-4">
          <div className="flex flex-wrap gap-2">
            {estados.map((e) => (
              <OrderStatusBadge key={e} estado={e} />
            ))}
          </div>
          <div className="flex flex-wrap gap-2">
            {prioridades.map((p) => (
              <PriorityBadge key={p} prioridad={p} />
            ))}
          </div>
          <div className="flex flex-wrap gap-2">
            {cotizaciones.map((c) => (
              <CotizacionStatusBadge key={c} estado={c} />
            ))}
          </div>
          <div className="flex flex-wrap gap-2">
            {domicilios.map((d) => (
              <DomicilioStatusBadge key={d} estado={d} />
            ))}
          </div>
          <div className="flex flex-wrap items-center gap-2">
            <StockBadge stock={0} stockMinimo={2} />
            <StockBadge stock={1} stockMinimo={3} />
            <StockBadge stock={10} stockMinimo={3} />
            <Badge variant="neutral">Neutral</Badge>
            <Badge variant="info">Info</Badge>
            <Badge variant="success">Éxito</Badge>
            <Badge variant="warning">Advertencia</Badge>
            <Badge variant="danger">Peligro</Badge>
          </div>
        </div>
      </Section>

      <Section title="Avatares">
        <div className="flex items-center gap-4">
          <Avatar nombres="Andrés" apellidos="Pérez" size="sm" />
          <Avatar nombres="María" apellidos="Suárez" size="md" />
          <Avatar nombres="Luis" apellidos="Martínez" size="lg" />
          <Avatar nombres="Admin" size="md" />
        </div>
      </Section>

      <Section title="Tarjetas y datos">
        <div className="grid gap-4 md:grid-cols-3">
          <StatCard
            label="Órdenes en proceso"
            value="8"
            helper="2 urgentes"
            icon={<Wrench size={20} />}
          />
          <StatCard label="Entregas de hoy" value="3" tone="success" icon={<Home size={20} />} />
          <StatCard
            label="Alertas de stock"
            value="2"
            helper="Materiales bajo el mínimo"
            tone="warning"
            icon={<Bell size={20} />}
          />
        </div>
        <div className="mt-6 grid gap-4 md:grid-cols-2">
          <Card>
            <h3 className="text-body font-bold text-carbon">Orden RS-2026-0004</h3>
            <p className="mt-1 text-body-sm text-ash">iPhone 13 · María Suárez</p>
            <div className="mt-3 flex items-center gap-2">
              <OrderStatusBadge estado="EN_REPARACION" />
              <PriorityBadge prioridad="URGENTE" />
            </div>
            <p className="mt-3 text-body-sm text-carbon">
              Total: <span className="font-bold">{formatCOP(720000)}</span>
            </p>
            <p className="text-xs text-ash">
              Ingreso: {formatDate('2026-11-11T16:00:00-05:00')} ·{' '}
              {formatDateTime('2026-11-11T16:00:00-05:00')}
            </p>
          </Card>
          <Card>
            <h3 className="text-body font-bold text-carbon">Calificación</h3>
            <div className="mt-2">
              <Rating value={rating} onChange={setRating} />
              <p className="mt-1 text-xs text-ash">Valor actual: {rating} de 5</p>
            </div>
            <div className="mt-4">
              <Rating value={4.5} />
              <p className="mt-1 text-xs text-ash">Solo lectura (media estrella y número)</p>
            </div>
          </Card>
        </div>
      </Section>

      <Section title="Timeline">
        <Card>
          <Timeline pasos={pasos} />
        </Card>
      </Section>

      <Section title="Tablas">
        <div className="flex flex-col gap-6">
          <div>
            <h3 className="mb-2 text-body-sm font-bold">Con datos</h3>
            <Table>
              <Table.Head>
                <Table.Row>
                  {tableCols.map((col, i) => (
                    <Table.Th
                      key={col}
                      className={colWidths[i]}
                      align={col === 'Total' ? 'right' : 'left'}
                    >
                      {col}
                    </Table.Th>
                  ))}
                </Table.Row>
              </Table.Head>
              <Table.Body>
                {tableData.map((row) => (
                  <Table.Row key={row.id}>
                    <Table.Td>{row.id}</Table.Td>
                    <Table.Td>{row.cliente}</Table.Td>
                    <Table.Td className="truncate">{row.dispositivo}</Table.Td>
                    <Table.Td>
                      <OrderStatusBadge estado={row.estado as EstadoOrden} />
                    </Table.Td>
                    <Table.Td align="right">{formatCOP(row.total)}</Table.Td>
                  </Table.Row>
                ))}
              </Table.Body>
            </Table>
          </div>
          <div>
            <h3 className="mb-2 text-body-sm font-bold">Vacío</h3>
            <Table>
              <Table.Head>
                <Table.Row>
                  {tableCols.map((col, i) => (
                    <Table.Th
                      key={col}
                      className={colWidths[i]}
                      align={col === 'Total' ? 'right' : 'left'}
                    >
                      {col}
                    </Table.Th>
                  ))}
                </Table.Row>
              </Table.Head>
              <Table.Body>
                <Table.Empty cols={tableCols.length}>
                  <EmptyState
                    borderless
                    title="Sin resultados"
                    description="No hay órdenes para mostrar."
                  />
                </Table.Empty>
              </Table.Body>
            </Table>
          </div>
          <div>
            <h3 className="mb-2 text-body-sm font-bold">Cargando</h3>
            <Table>
              <Table.Head>
                <Table.Row>
                  {tableCols.map((col, i) => (
                    <Table.Th
                      key={col}
                      className={colWidths[i]}
                      align={col === 'Total' ? 'right' : 'left'}
                    >
                      {col}
                    </Table.Th>
                  ))}
                </Table.Row>
              </Table.Head>
              <Table.Body>
                <Table.Skeleton cols={tableCols.length} rows={3} />
              </Table.Body>
            </Table>
          </div>
        </div>
      </Section>

      <Section title="Tabs y paginación">
        <Tabs
          tabs={[
            { id: 'en-proceso', label: 'En proceso', count: 5 },
            { id: 'terminadas', label: 'Terminadas', count: 12 },
          ]}
          active={tab}
          onChange={setTab}
        />
        <p className="mt-2 text-body-sm text-ash">Tab activa: {tab}</p>
        <div className="mt-6">
          <Pagination page={page} totalPages={5} totalElements={47} onChange={setPage} />
        </div>
      </Section>

      <Section title="Carga y vacío">
        <div className="grid gap-6 md:grid-cols-3">
          <div className="flex items-center gap-3">
            <Spinner size="sm" />
            <Spinner size="md" />
            <Spinner size="lg" />
          </div>
          <div>
            <Skeleton className="h-10 w-full" />
            <SkeletonText lines={3} className="mt-2" />
          </div>
          <EmptyState
            icon={<Star size={32} />}
            title="Sin reseñas por ahora"
            description="Cuando tus clientes califiquen el servicio verás los comentarios aquí."
          />
        </div>
      </Section>

      <Section title="Archivos y modales">
        <div className="grid gap-6 md:grid-cols-2">
          <FileUpload
            label="Certificado"
            value={certificado}
            onChange={setCertificado}
            hint="Se revisará por el equipo administrador."
          />
          <div className="flex flex-wrap items-start gap-3">
            <Button leftIcon={<Upload size={16} />} onClick={() => setModalOpen(true)}>
              Abrir modal de ejemplo
            </Button>
            <Button variant="danger" onClick={() => setConfirmOpen(true)}>
              Abrir ConfirmModal
            </Button>
          </div>
        </div>
        <Modal
          open={modalOpen}
          onClose={() => setModalOpen(false)}
          title="Registrar recepción"
          footer={
            <>
              <Button variant="secondary" onClick={() => setModalOpen(false)}>
                Cancelar
              </Button>
              <Button onClick={() => setModalOpen(false)}>Registrar</Button>
            </>
          }
        >
          <div className="flex flex-col gap-3">
            <Field label="Cliente" htmlFor="m-cliente">
              <Input id="m-cliente" placeholder="Buscar por nombre o documento" />
            </Field>
            <Field label="Falla reportada" htmlFor="m-falla">
              <Textarea id="m-falla" placeholder="Describe el problema" />
            </Field>
          </div>
        </Modal>
        <ConfirmModal
          open={confirmOpen}
          onClose={() => setConfirmOpen(false)}
          onConfirm={() => {
            setConfirmOpen(false)
          }}
          title="Eliminar material"
          message="¿Estás seguro de que deseas eliminar este material del inventario? Esta acción no se puede deshacer."
          confirmLabel="Eliminar"
          confirmVariant="danger"
        />
      </Section>

      <p className="border-t border-concrete pt-6 text-xs text-ash">
        Fin del kit. Si algo no coincide con el estándar, anótalo en el reporte de revisión.
      </p>
    </main>
  )
}
