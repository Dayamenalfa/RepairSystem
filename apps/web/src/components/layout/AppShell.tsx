import { useState } from 'react'
import { Link, NavLink, Outlet, useNavigate } from 'react-router-dom'
import {
  Bell,
  Calendar,
  Calculator,
  DollarSign,
  Home,
  LogOut,
  Menu,
  MessageSquare,
  Newspaper,
  Package,
  Settings,
  ShoppingBag,
  Smartphone,
  Star,
  Truck,
  User,
  Users,
  Wrench,
  X,
} from 'lucide-react'
import type { ReactNode } from 'react'
import { useAuth } from '@/contexts/AuthContext'
import { cn } from '@/lib/cn'
import { Avatar } from '@/components/ui/Avatar'

interface MenuItem {
  to: string
  label: string
  icon: ReactNode
}

const menuByRol: Record<'CLIENTE' | 'TECNICO' | 'ADMIN', MenuItem[]> = {
  CLIENTE: [
    { to: '/cliente/inicio', label: 'Inicio', icon: <Home size={18} /> },
    { to: '/cliente/reparaciones', label: 'Mis reparaciones', icon: <Wrench size={18} /> },
    { to: '/cliente/dispositivos', label: 'Mis dispositivos', icon: <Smartphone size={18} /> },
    { to: '/cliente/cotizar', label: 'Cotizar', icon: <Calculator size={18} /> },
    { to: '/cliente/domicilio', label: 'Domicilio', icon: <Truck size={18} /> },
    { to: '/cliente/tienda', label: 'Tienda', icon: <ShoppingBag size={18} /> },
    { to: '/cliente/chat', label: 'Chat', icon: <MessageSquare size={18} /> },
    { to: '/cliente/notificaciones', label: 'Notificaciones', icon: <Bell size={18} /> },
    { to: '/cliente/perfil', label: 'Mi perfil', icon: <User size={18} /> },
  ],
  TECNICO: [
    { to: '/taller/inicio', label: 'Inicio', icon: <Home size={18} /> },
    { to: '/taller/reparaciones', label: 'Reparaciones', icon: <Wrench size={18} /> },
    { to: '/taller/calendario', label: 'Calendario', icon: <Calendar size={18} /> },
    { to: '/taller/chat', label: 'Chat', icon: <MessageSquare size={18} /> },
    { to: '/taller/noticias', label: 'Noticias', icon: <Newspaper size={18} /> },
    { to: '/taller/materiales', label: 'Materiales', icon: <Package size={18} /> },
    { to: '/taller/servicios', label: 'Servicios', icon: <Settings size={18} /> },
    { to: '/taller/configuracion', label: 'Configuración', icon: <Settings size={18} /> },
    { to: '/taller/domicilios', label: 'Domicilios', icon: <Truck size={18} /> },
    { to: '/taller/estadisticas', label: 'Estadísticas', icon: <DollarSign size={18} /> },
    { to: '/taller/resenas', label: 'Reseñas', icon: <Star size={18} /> },
    { to: '/taller/notificaciones', label: 'Notificaciones', icon: <Bell size={18} /> },
  ],
  ADMIN: [{ to: '/admin/tecnicos', label: 'Verificar técnicos', icon: <Users size={18} /> }],
}

function SidebarContent({
  items,
  onNavigate,
  onClose,
}: {
  items: MenuItem[]
  onNavigate?: () => void
  onClose?: () => void
}) {
  return (
    <>
      <div className="flex items-center justify-between border-b border-canvas/20 px-6 py-5">
        <Link to="/" className="text-body font-semibold text-canvas">
          RepairSystem
        </Link>
        {onClose && (
          <button
            type="button"
            onClick={onClose}
            aria-label="Cerrar menú"
            className="text-canvas hover:opacity-80 md:hidden"
          >
            <X size={20} />
          </button>
        )}
      </div>
      <nav className="flex-1 overflow-y-auto py-4">
        <ul className="flex flex-col">
          {items.map((item) => (
            <li key={item.to}>
              <NavLink
                to={item.to}
                onClick={onNavigate}
                className={({ isActive }) =>
                  cn(
                    'flex items-center gap-3 border-l-2 px-6 py-3 text-body-sm',
                    isActive
                      ? 'border-canvas bg-canvas/10 text-canvas'
                      : 'border-transparent text-canvas/80 hover:text-canvas',
                  )
                }
              >
                {item.icon}
                {item.label}
              </NavLink>
            </li>
          ))}
        </ul>
      </nav>
    </>
  )
}

export function AppShell() {
  const { usuario, logout } = useAuth()
  const navigate = useNavigate()
  const [menuOpen, setMenuOpen] = useState(false)

  if (!usuario) return null

  const items = menuByRol[usuario.rol]
  const notificationsLink =
    usuario.rol === 'CLIENTE'
      ? '/cliente/notificaciones'
      : usuario.rol === 'TECNICO'
        ? '/taller/notificaciones'
        : '/admin/tecnicos'

  async function handleLogout() {
    await logout()
    navigate('/login', { replace: true })
  }

  return (
    <div className="min-h-screen bg-canvas text-carbon md:flex">
      <aside className="hidden w-60 shrink-0 flex-col bg-carbon md:flex">
        <SidebarContent items={items} />
      </aside>

      {menuOpen && (
        <div className="fixed inset-0 z-40 md:hidden">
          <div
            className="absolute inset-0 bg-carbon/60"
            onClick={() => setMenuOpen(false)}
            aria-hidden="true"
          />
          <aside className="absolute inset-y-0 left-0 flex w-64 flex-col bg-carbon text-canvas">
            <SidebarContent
              items={items}
              onNavigate={() => setMenuOpen(false)}
              onClose={() => setMenuOpen(false)}
            />
          </aside>
        </div>
      )}

      <div className="flex min-w-0 flex-1 flex-col">
        <header className="flex items-center justify-between border-b border-concrete bg-canvas px-4 py-3 md:px-6">
          <button
            type="button"
            onClick={() => setMenuOpen(true)}
            aria-label="Abrir menú"
            className="text-carbon hover:text-ash md:hidden"
          >
            <Menu size={22} />
          </button>
          <div className="flex items-center gap-3">
            <Link
              to={notificationsLink}
              className="text-carbon hover:text-ash"
              aria-label="Notificaciones"
            >
              <Bell size={20} />
            </Link>
            <div className="flex items-center gap-2">
              <Avatar nombres={usuario.nombres} apellidos={usuario.apellidos} size="sm" />
              <span className="hidden text-body-sm text-carbon md:inline">
                {usuario.nombres} {usuario.apellidos}
              </span>
            </div>
            <button
              type="button"
              onClick={handleLogout}
              aria-label="Cerrar sesión"
              className="text-carbon hover:text-ash"
            >
              <LogOut size={18} />
            </button>
          </div>
        </header>
        <main className="flex-1 px-4 py-section md:px-6">
          <div className="mx-auto max-w-page">
            <Outlet />
          </div>
        </main>
      </div>
    </div>
  )
}
