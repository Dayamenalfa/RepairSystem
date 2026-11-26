# Arquitectura general — RepairSystem

Vista de conjunto del sistema: qué piezas hay, cómo se comunican y cómo viaja una petición dentro de la API. Los detalles están en los documentos enlazados.

## 1. Vista de contexto

```
 ┌──────────────┐        HTTPS · JSON         ┌────────────────────┐        JDBC        ┌──────────────┐
 │  Navegador   │ ─────────────────────────▶ │  API REST          │ ────────────────▶ │ PostgreSQL 17 │
 │  React + Vite│ ◀───────────────────────── │  Spring Boot 4     │ ◀──────────────── │ (Neon / Docker)│
 │  (apps/web)  │      Authorization: JWT     │  Java 25 (apps/api)│                    └──────────────┘
 └──────────────┘                             └─────────┬──────────┘
                                                        │ HTTP (API de Brevo)
                                                        ▼
                                              Correos de recuperación
```

| Pieza | Tecnología | Dónde vive |
|---|---|---|
| Frontend | React 18, Vite 5, TypeScript, Tailwind 3, React Router, TanStack Query | `apps/web` |
| Backend | Spring Boot 4, Java 25, Maven, Spring Security, JPA, Flyway | `apps/api` |
| Base de datos | PostgreSQL 17 | Docker en local; Neon en producción |
| Correo | API HTTP de Brevo | Solo en producción (D-40) |
| Entrega | GitHub Actions (CI), Docker, Render y Vercel/Netlify | [DEPLOY.md](../standards/DEPLOY.md) |

Los dos lados se comunican **solo** por la API REST descrita en el [contrato](contrato-api.md). Mientras el backend se construía, el frontend trabajó con datos de prueba (mocks) que respetan ese contrato (D-13).

## 2. Capas del backend

```
presentation  →  service  →  repository  →  domain
   (HTTP)        (reglas)     (consultas)    (entidades)
        ╲            │             ╱
         security · config · error
```

| Capa | Paquete (`com.repairsystem.api`) | Responsabilidad |
|---|---|---|
| Presentación | `presentation`, `presentation.dto`, `presentation.error` | Recibe la petición, valida el cuerpo (DTO como `record`) y devuelve la respuesta. No tiene reglas de negocio |
| Servicio | `service` | Reglas de negocio, transacciones, permisos por dato (¿es suyo?), notificaciones |
| Repositorio | `repository` | Interfaces de Spring Data JPA |
| Dominio | `domain` | Entidades y enumeraciones (`OrdenReparacion`, `EstadoOrden`…) |
| Seguridad | `security` | JWT, filtros, límite de peticiones y `SecurityConfig` |
| Configuración | `config` | Almacenamiento, correo y datos iniciales (`DataSeeder`) |

Sin CQRS ni Mediator (D-15): la arquitectura de iQFleet es más compleja de lo que el plazo permite. Por eso los documentos RF listan «Clases del backend» en lugar de «Comandos y Queries».

## 3. Recorrido de una petición

Ejemplo: el técnico cambia el estado de una orden, `PATCH /api/ordenes/7/estado`.

```
Cliente HTTP
   │  PATCH /api/ordenes/7/estado   Authorization: Bearer <JWT>
   ▼
LimitePeticionesFilter      (solo cuenta /api/auth y /api/seguimiento; aquí no aplica)
   ▼
JwtAuthenticationFilter     valida la firma, comprueba que la cuenta siga ACTIVA y carga el usuario
   ▼
SecurityConfig              ¿la ruta exige rol TECNICO? ── no → 403
   ▼
OrdenController             valida el cuerpo (@Valid) ── inválido → 400
   ▼
OrdenService (transacción)  ¿la transición es válida? ── no → 409 · guarda historial
   │                        recalcula la agenda (AgendaService) · crea la notificación (Notificador)
   ▼
OrdenReparacionRepository   UPDATE en PostgreSQL
   ▼
GlobalExceptionHandler      cualquier ApiException sale con el formato de error único
```

## 4. Seguridad

- Sesión sin estado: JWT HS256 de 8 horas con el rol dentro (D-16).
- Roles `CLIENTE`, `TECNICO`, `ADMIN`; se exigen en `SecurityConfig` y los servicios comprueban la propiedad del dato.
- Límite de peticiones por IP en login/registro/recuperación y seguimiento (D-42).
- Archivos validados por contenido real; fotos con nombre aleatorio (D-41).
- Resumen completo: [RNF-001](../requirements/RNF-001-requisitos-no-funcionales.md).

## 5. Datos y archivos

- El esquema lo crean las migraciones de Flyway (`V1` a `V6`); Hibernate solo valida (D-17). Modelo en [modelo-datos.md](modelo-datos.md).
- Los archivos (certificados y fotos) pasan por `AlmacenArchivos`: disco en desarrollo y tabla `archivo_almacenado` en producción (D-43).

## 6. Módulos y requerimientos

| Módulo del backend | RF | Servicio principal |
|---|---|---|
| Autenticación y registro | RF-001, 002, 003, 004, 020 | `AuthService`, `RecuperacionService`, `TecnicoAdminService` |
| Dispositivos y clientes | RF-005 | `DispositivoService`, `ClienteService` |
| Órdenes, fotos y seguimiento | RF-006, 007 | `OrdenService`, `FotoOrdenService` |
| Catálogo y configuración | RF-008 | `ServicioCatalogoService`, `ConfiguracionService` |
| Cotizaciones | RF-009 | `CotizacionService`, `CotizadorPrecio` |
| Domicilios | RF-010 | `DomicilioService` |
| Agenda y calendario | RF-011 | `AgendaService`, `PlanificadorEntrega` |
| Chat | RF-012 | `ChatService` |
| Noticias y tienda | RF-013, 014 | `NoticiaService`, `TiendaService` |
| Reseñas | RF-015 | `ResenaService` |
| Inventario | RF-016 | `MaterialService`, `OrdenMaterialService`, `ProveedorService` |
| Estadísticas | RF-017 | `EstadisticasService` |
| Pagos | RF-018 | `PagoService` |
| Notificaciones | RF-019 | `NotificacionService` |

## 7. Decisiones que moldean la arquitectura

| Decisión | Resumen |
|---|---|
| D-02 | Un solo taller; el modelo guarda `tecnico_id` para crecer |
| D-11 / D-32 | Chat con consultas periódicas, sin WebSocket |
| D-15 | Capas simples, sin CQRS |
| D-17 | Esquema por migraciones inmutables |
| D-24 | Agenda en cola por prioridad |
| D-28 | Notificaciones generadas en el servidor; hoy solo el canal `APP` |
| D-43 | Archivos en la base de datos en producción |
| D-44 | Alojamiento gratuito: Render + Neon + Vercel/Netlify + Brevo |

El registro completo está en [decisiones.md](../proyecto/decisiones.md).
