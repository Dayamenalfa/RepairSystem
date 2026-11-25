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
          <Route
            path="/seguimiento/:codigo"
            element={<PlaceholderPage title="Seguimiento de reparación" hito="H4" />}
          />
          <Route path="*" element={<PlaceholderPage title="Página no encontrada" hito="—" />} />
        </Route>

        <Route element={<RequireRole rol="CLIENTE" />}>
          <Route element={<AppShell />}>
            <Route
              path="/cliente/inicio"
              element={<PlaceholderPage title="Inicio — Cliente" hito="H4" />}
            />
            {/* ... Las demás rutas de cliente se mantienen igual ... */}
            <Route
              path="/cliente/reparaciones"
              element={<PlaceholderPage title="Mis reparaciones" hito="H4" />}
            />
            <Route
              path="/cliente/reparaciones/:id"
              element={<PlaceholderPage title="Detalle de reparación" hito="H4" />}
            />
            <Route
              path="/cliente/dispositivos"
              element={<PlaceholderPage title="Mis dispositivos" hito="H4" />}
            />
            <Route
              path="/cliente/cotizar"
              element={<PlaceholderPage title="Cotizar reparación" hito="H5" />}
            />
            <Route
              path="/cliente/domicilio"
              element={<PlaceholderPage title="Recogida y entrega a domicilio" hito="H5" />}
            />
            <Route path="/cliente/tienda" element={<PlaceholderPage title="Tienda" hito="H5" />} />
            <Route
              path="/cliente/chat"
              element={<PlaceholderPage title="Chat con el técnico" hito="H5" />}
            />
            <Route
              path="/cliente/notificaciones"
              element={<PlaceholderPage title="Notificaciones" hito="H4" />}
            />
            <Route
              path="/cliente/perfil"
              element={<PlaceholderPage title="Mi perfil" hito="H4" />}
            />
          </Route>
        </Route>

        <Route element={<RequireRole rol="TECNICO" />}>
          <Route element={<AppShell />}>
            <Route
              path="/taller/inicio"
              element={<PlaceholderPage title="Inicio — Taller" hito="H6" />}
            />
            {/* ... Las demás rutas de taller se mantienen igual ... */}
            <Route
              path="/taller/reparaciones"
              element={<PlaceholderPage title="Reparaciones" hito="H6" />}
            />
            <Route
              path="/taller/reparaciones/:id"
              element={<PlaceholderPage title="Detalle de reparación" hito="H6" />}
            />
            <Route
              path="/taller/calendario"
              element={<PlaceholderPage title="Calendario" hito="H6" />}
            />
            <Route
              path="/taller/chat"
              element={<PlaceholderPage title="Chat con clientes" hito="H7" />}
            />
            <Route
              path="/taller/noticias"
              element={<PlaceholderPage title="Noticias y promociones" hito="H7" />}
            />
            <Route
              path="/taller/materiales"
              element={<PlaceholderPage title="Inventario de materiales" hito="H7" />}
            />
            <Route
              path="/taller/servicios"
              element={<PlaceholderPage title="Catálogo de servicios" hito="H7" />}
            />
            <Route
              path="/taller/configuracion"
              element={<PlaceholderPage title="Configuración del taller" hito="H7" />}
            />
            <Route
              path="/taller/domicilios"
              element={<PlaceholderPage title="Domicilios" hito="H7" />}
            />
            <Route
              path="/taller/estadisticas"
              element={<PlaceholderPage title="Estadísticas" hito="H8" />}
            />
            <Route path="/taller/resenas" element={<PlaceholderPage title="Reseñas" hito="H8" />} />
            <Route
              path="/taller/notificaciones"
              element={<PlaceholderPage title="Notificaciones" hito="H7" />}
            />
          </Route>
        </Route>

        <Route element={<RequireRole rol="ADMIN" />}>
          <Route element={<AppShell />}>
            <Route
              path="/admin/tecnicos"
              element={<PlaceholderPage title="Verificación de técnicos" hito="H8" />}
            />
          </Route>
        </Route>
      </Routes>
    </BrowserRouter>
  )
}
