import { BrowserRouter, Route, Routes } from 'react-router-dom'
import { RequireRole } from '@/components/auth/RequireRole'
import { AppShell } from '@/components/layout/AppShell'
import { PublicLayout } from '@/components/layout/PublicLayout'
import { HomePage } from '@/pages/HomePage'
import { PrivacyPage } from '@/pages/PrivacyPage'
import { PlaceholderPage } from '@/pages/PlaceholderPage'
import { UiKitPage } from '@/pages/UiKitPage'
import { LoginPage } from '@/pages/auth/LoginPage'
import { RegisterClientePage } from '@/pages/auth/RegisterClientePage'
import { RegisterTecnicoPage } from '@/pages/auth/RegisterTecnicoPage'
import { RecoverPasswordPage } from '@/pages/auth/RecoverPasswordPage'

// 👇 NUEVAS PÁGINAS DE H4
import { SeguimientoPage } from '@/pages/SeguimientoPage'
import { ClienteInicioPage } from '@/pages/cliente/ClienteInicioPage'
import { ClienteReparacionesPage } from '@/pages/cliente/ClienteReparacionesPage'
import { ClienteReparacionDetallePage } from '@/pages/cliente/ClienteReparacionDetallePage'
import { ClienteDispositivosPage } from '@/pages/cliente/ClienteDispositivosPage'
import { ClienteNotificacionesPage } from '@/pages/cliente/ClienteNotificacionesPage'
import { ClienteCotizarPage } from '@/pages/cliente/ClienteCotizarPage'
import { ClienteDomicilioPage } from '@/pages/cliente/ClienteDomicilioPage'
import { ClienteTiendaPage } from '@/pages/cliente/ClienteTiendaPage'
import { ClienteChatPage } from '@/pages/cliente/ClienteChatPage'
import { ClientePerfilPage } from '@/pages/cliente/ClientePerfilPage'
import { AdminTecnicosPage } from '@/pages/admin/AdminTecnicosPage'
import { TecnicoInicioPage } from '@/pages/taller/TecnicoInicioPage'
import { TecnicoReparacionesPage } from '@/pages/taller/TecnicoReparacionesPage'
import { TecnicoReparacionDetallePage } from '@/pages/taller/TecnicoReparacionDetallePage'
import { TecnicoCalendarioPage } from '@/pages/taller/TecnicoCalendarioPage'
import { TecnicoChatPage } from '@/pages/taller/TecnicoChatPage'
import { TecnicoNoticiasPage } from '@/pages/taller/TecnicoNoticiasPage'
import { TecnicoMaterialesPage } from '@/pages/taller/TecnicoMaterialesPage'
import { TecnicoServiciosPage } from '@/pages/taller/TecnicoServiciosPage'
import { TecnicoCotizacionesPage } from '@/pages/taller/TecnicoCotizacionesPage'
import { TecnicoTiendaPage } from '@/pages/taller/TecnicoTiendaPage'
import { TecnicoConfiguracionPage } from '@/pages/taller/TecnicoConfiguracionPage'
import { TecnicoDomiciliosPage } from '@/pages/taller/TecnicoDomiciliosPage'
import { TecnicoEstadisticasPage } from '@/pages/taller/TecnicoEstadisticasPage'
import { TecnicoResenasPage } from '@/pages/taller/TecnicoResenasPage'

export function App() {
  return (
    <BrowserRouter future={{ v7_startTransition: true, v7_relativeSplatPath: true }}>
      <Routes>
        <Route path="/ui" element={<UiKitPage />} />

        <Route element={<PublicLayout />}>
          <Route path="/" element={<HomePage />} />
          <Route path="/login" element={<LoginPage />} />
          <Route path="/registro" element={<RegisterClientePage />} />
          <Route path="/registro-tecnico" element={<RegisterTecnicoPage />} />
          <Route path="/recuperar-password" element={<RecoverPasswordPage />} />
          <Route path="/privacidad" element={<PrivacyPage />} />

          {/* 👇 Reemplazado el placeholder de seguimiento */}
          <Route path="/seguimiento/:codigo" element={<SeguimientoPage />} />
          <Route path="*" element={<PlaceholderPage title="Página no encontrada" hito="—" />} />
        </Route>

        <Route element={<RequireRole rol="CLIENTE" />}>
          <Route element={<AppShell />}>
            {/* 👇 Reemplazados los placeholders del cliente para H4 */}
            <Route path="/cliente/inicio" element={<ClienteInicioPage />} />
            <Route path="/cliente/reparaciones" element={<ClienteReparacionesPage />} />
            <Route path="/cliente/reparaciones/:id" element={<ClienteReparacionDetallePage />} />
            <Route path="/cliente/dispositivos" element={<ClienteDispositivosPage />} />
            <Route path="/cliente/notificaciones" element={<ClienteNotificacionesPage />} />

            <Route path="/cliente/cotizar" element={<ClienteCotizarPage />} />
            <Route path="/cliente/domicilio" element={<ClienteDomicilioPage />} />
            <Route path="/cliente/tienda" element={<ClienteTiendaPage />} />
            <Route path="/cliente/chat" element={<ClienteChatPage />} />
            <Route path="/cliente/perfil" element={<ClientePerfilPage />} />
          </Route>
        </Route>

        <Route element={<RequireRole rol="TECNICO" />}>
          <Route element={<AppShell />}>
            <Route path="/taller/inicio" element={<TecnicoInicioPage />} />
            <Route path="/taller/reparaciones" element={<TecnicoReparacionesPage />} />
            <Route path="/taller/reparaciones/:id" element={<TecnicoReparacionDetallePage />} />
            <Route path="/taller/calendario" element={<TecnicoCalendarioPage />} />
            <Route path="/taller/chat" element={<TecnicoChatPage />} />
            <Route path="/taller/noticias" element={<TecnicoNoticiasPage />} />
            <Route path="/taller/materiales" element={<TecnicoMaterialesPage />} />
            <Route path="/taller/servicios" element={<TecnicoServiciosPage />} />
            <Route path="/taller/cotizaciones" element={<TecnicoCotizacionesPage />} />
            <Route path="/taller/tienda" element={<TecnicoTiendaPage />} />
            <Route path="/taller/configuracion" element={<TecnicoConfiguracionPage />} />
            <Route path="/taller/domicilios" element={<TecnicoDomiciliosPage />} />
            <Route path="/taller/estadisticas" element={<TecnicoEstadisticasPage />} />
            <Route path="/taller/resenas" element={<TecnicoResenasPage />} />
            <Route path="/taller/notificaciones" element={<ClienteNotificacionesPage />} />
          </Route>
        </Route>

        <Route element={<RequireRole rol="ADMIN" />}>
          <Route element={<AppShell />}>
            <Route path="/admin/tecnicos" element={<AdminTecnicosPage />} />
          </Route>
        </Route>
      </Routes>
    </BrowserRouter>
  )
}
