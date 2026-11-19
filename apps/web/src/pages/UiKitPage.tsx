import { useState } from 'react'
import { Bell, Home, Star, Upload, Wrench } from 'lucide-react'
import { formatCOP, formatDate, formatDateTime } from '@/lib/format'
import {
  Avatar,
  Badge,
  Button,
  Card,
  Checkbox,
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
  const [certificado, setCertificado] = useState<File | null>(null)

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

  return (
    <main className="mx-auto max-w-page px-6 py-section">
      <p className="border border-status-warning bg-status-warning-bg px-4 py-2 text-body-sm text-status-warning">
        Página temporal de revisión del kit UI. Se eliminará en un hito posterior.
      </p>

      <h1 className="mt-8 text-display-sm text-carbon md:text-display">Kit UI</h1>
      <p className="mt-2 text-body text-ash">
        Vista previa de todos los componentes del sistema de diseño. Cambia a 375px y 1280px para
        verificar el comportamiento responsivo.
      </p>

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
            <h3 className="text-body font-semibold text-carbon">Orden RS-2026-0004</h3>
            <p className="mt-1 text-body-sm text-ash">iPhone 13 · María Suárez</p>
            <div className="mt-3 flex items-center gap-2">
              <OrderStatusBadge estado="EN_REPARACION" />
              <PriorityBadge prioridad="URGENTE" />
            </div>
            <p className="mt-3 text-body-sm text-carbon">
              Total: <span className="font-semibold">{formatCOP(720000)}</span>
            </p>
            <p className="text-xs text-ash">
              Ingreso: {formatDate('2026-11-11T16:00:00-05:00')} ·{' '}
              {formatDateTime('2026-11-11T16:00:00-05:00')}
            </p>
          </Card>
          <Card>
            <h3 className="text-body font-semibold text-carbon">Calificación</h3>
            <div className="mt-2">
              <Rating value={rating} onChange={setRating} />
              <p className="mt-1 text-xs text-ash">Valor actual: {rating} de 5</p>
            </div>
            <div className="mt-4">
              <Rating value={4.5} />
              <p className="mt-1 text-xs text-ash">Solo lectura</p>
            </div>
          </Card>
        </div>
      </Section>

      <Section title="Timeline">
        <Card>
          <Timeline pasos={pasos} />
        </Card>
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
          <div className="flex items-start">
            <Button leftIcon={<Upload size={16} />} onClick={() => setModalOpen(true)}>
              Abrir modal de ejemplo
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
      </Section>

      <p className="border-t border-concrete pt-6 text-xs text-ash">
        Fin del kit. Si algo no coincide con el estándar, anótalo en el reporte de revisión.
      </p>
    </main>
  )
}
