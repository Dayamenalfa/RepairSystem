# RepairSystem — Estándares de Desarrollo Frontend

> Documento normativo. Todo el código nuevo debe cumplir estas pautas antes de integrarse. Adaptado de los estándares de iQFleet y del sistema de diseño de `docs/design/`.

---

## 1. Stack y versiones

Las versiones están fijadas por `package-lock.json`. **No se cambian versiones mayores sin aprobación del equipo.** Para confirmar lo instalado: `npm ls --depth=0 -w apps/web`.

| Herramienta | Versión | Notas importantes |
|---|---|---|
| Node.js | 24 (ver `.nvmrc`) | |
| Vite | 5.x | `@vitejs/plugin-react` 4.x |
| React | 18.x | No usar APIs exclusivas de React 19 |
| TypeScript | 5.x (estricto) | No pasar a 6 ni 7: `typescript-eslint` no lo soporta |
| Tailwind CSS | **3.x** | Configuración en `tailwind.config.ts`. **No** usar sintaxis de la versión 4 (`@theme`, `@import "tailwindcss"`) |
| React Router | 6.x | Enrutado declarativo (`<Routes>`, `<Outlet>`, `<Navigate>`) |
| TanStack Query | 5.x | Solo la forma de objeto: `useQuery({ queryKey, queryFn })`. `gcTime`, no `cacheTime` |
| Axios | 1.x | Instancia única en `src/lib/http.ts` |
| React Hook Form | 7.x | |
| Zod | **4.x** | API de la versión 4 (no copiar ejemplos de la 3 sin revisar) |
| @hookform/resolvers | 5.x | Compatible con Zod 4 |
| Lucide React | la instalada | Verificar que el ícono exista en esa versión |

**Dependencias adicionales pre-aprobadas** (instalar con `npm install -w apps/web`): `@fontsource-variable/inter` (fuente), `recharts@2` (gráficas), `date-fns` (fechas). **Cualquier otra requiere aprobación.**

### Reglas de compatibilidad (no negociables)
1. **Nunca** usar `npm audit fix --force` ni `--legacy-peer-deps`. Si hay un conflicto de dependencias (`ERESOLVE`), detenerse y consultar.
2. Instalar siempre con `-w apps/web` desde la raíz del repositorio.
3. No modificar `package.json` de la raíz ni `eslint.config.js` sin avisar.
4. El calendario y los gráficos simples se construyen con componentes propios; no agregar librerías de calendario.
5. Antes de cada commit deben pasar `npm run lint`, `npm run typecheck` y `npm run build`.

---

## 2. Estructura de carpetas

```
apps/web/src/
├── components/
│   ├── ui/           # Primitivos del sistema de diseño (Button, Input, Card…), con index.ts
│   ├── layout/       # AppShell, Sidebar, Header, Footer, PublicLayout
│   └── <dominio>/    # Componentes de negocio: orders/, devices/, quotes/, chat/, calendar/…
├── context/          # AuthContext (usuario y token)
├── pages/            # Una página = un archivo = una ruta (…Page.tsx)
├── hooks/            # Hooks de TanStack Query y utilitarios (useOrders.ts…)
├── services/         # Llamadas a la API, una por entidad (ordersService.ts…)
├── mocks/            # Datos de prueba y adaptador de Axios (ver sección 7)
├── types/            # Tipos del dominio (alineados con docs/architecture/contrato-api.md)
├── lib/              # http.ts, utils.ts (formateo de fechas, dinero…)
└── styles/           # globals.css (solo aquí se importan las capas de Tailwind)
```

Reglas: páginas en `src/pages/<Entidad>Page.tsx`; componentes de UI exportados desde `components/ui/index.ts`; no crear barriles `index.ts` en páginas.

---

## 3. Sistema de diseño

Referencia: estilo austero de blanco y carbón. Todo se define en `tailwind.config.ts`; **nunca usar valores hex en las clases**.

### 3.1 Colores

| Token (clase) | Valor | Uso |
|---|---|---|
| `canvas` | `#FFFFFF` | Fondo de página y cabecera |
| `carbon` | `#262626` | Texto principal; franja oscura (menú lateral, footer) |
| `fog` | `#F1F1F1` | Franja alterna, fondo de tarjetas y filas alternas |
| `concrete` | `#BBBBBB` | **Solo** bordes y líneas divisorias (no como texto: contraste 1,9:1) |
| `ash` | `#6B6B6B` | Texto secundario y de ayuda (5,3:1 sobre blanco) |
| `status-success` / `-bg` | `#1F7A3D` / `#E8F3EC` | Reparado, aprobado, confirmado |
| `status-warning` / `-bg` | `#8A5A00` / `#FBF1DC` | Pendiente, requiere acción, stock bajo |
| `status-danger` / `-bg` | `#B3261E` / `#FBE9E7` | Cancelado, error, urgente, sin stock |
| `status-info` / `-bg` | `#1F5F8B` / `#E6F0F7` | En diagnóstico o reparación, informativo |

Los colores de estado **solo** se usan para estados y alertas, y **siempre con texto** (y opcionalmente ícono). Nunca el color como único indicador.

### 3.2 Forma, elevación y movimiento
- Esquinas rectas (`rounded-none`). `rounded-full` solo para avatares y puntos de notificación.
- Sin sombras (`shadow-*` no existe). La jerarquía se logra con `canvas` / `fog` / `carbon`, espacio y peso tipográfico.
- Sin degradados ni colores decorativos.
- Hover y foco sin color: subrayado o cambio de peso. El foco visible es un contorno monocromo (ya definido en `globals.css`).

### 3.3 Tipografía (Inter)
| Clase | Tamaño / peso | Uso |
|---|---|---|
| `text-display` (con `text-display-sm` en móvil) | 60px / 300 (40px en móvil) | **Un** título principal por página pública. Nunca debajo de 40px |
| `text-heading` | 28px / 700 | Títulos de sección y de página en paneles |
| `text-body` | 18px / 400, interlineado 1,63 | Texto largo |
| `text-body-sm` | 16px / 400, interlineado 1,6 | Texto de interfaz (por defecto) |
| `font-bold` (700) | | Etiquetas y énfasis |
| `font-mono` | | Códigos de seguimiento, seriales |

### 3.4 Espaciado y layout
Escala de 4px de Tailwind (`p-1`=4px, `p-2`=8, `p-3`=12, `p-4`=16, `p-5`=20, `p-6`=24, `p-10`=40). Extras: `section` (56px, separación entre secciones) y `hero` (100px). Ancho máximo de contenido: `max-w-page` (1200px). Relleno de tarjetas: `p-6`.

### 3.5 Aplicación por tipo de página
- **Páginas públicas** (inicio, login, registro, tienda, cotización): estilo de la referencia: columna centrada, título grande en peso ligero, mucho espacio, franja `carbon` al pie.
- **Paneles** (cliente y técnico): menú lateral `carbon` con texto `canvas`, contenido sobre `canvas`/`fog`, tablas densas, gráficas en tonos `carbon`/`ash`/`concrete` más colores de estado cuando representen estados.

---

## 4. Componentes UI

Todos en `src/components/ui/`, exportados desde `index.ts`. Textos en español.

| Componente | Props principales | Notas |
|---|---|---|
| `Button` | `variant` (`primary`, `secondary`, `ghost`, `danger`, `outline`), `size` (`sm`, `md`, `lg`), `icon`, `iconPosition`, `loading` | `primary` = fondo `carbon` y texto `canvas`. Sin color de CTA |
| `Input`, `Select`, `Textarea` | `label` (obligatorio), `error`, `hint`, `required` | El error se pasa como texto |
| `Card` (`Card.Header`), `StatCard` | `noPadding`; `label`, `value`, `icon`, `variant` | `StatCard` para indicadores |
| `Badge` | `variant` (`neutral`, `success`, `warning`, `danger`, `info`), `dot` | Genérico |
| `OrderStatusBadge`, `PriorityBadge`, `QuoteStatusBadge`, `DeliveryStatusBadge`, `StockBadge` | `status` | **Usar siempre estos** para entidades del dominio (mapa en 4.1) |
| `Table` (`Head`, `Body`, `Row`, `Th`, `Td`, `Skeleton`, `Empty`) | | Toda tabla maneja carga, vacío y datos |
| `Modal`, `ConfirmModal` | `open`, `onClose`, `title`, `size`, `footer` | Basado en `<dialog>` nativo |
| `Alert` | `variant`, `title`, `onClose` | |
| `Tabs` | `items`, `value`, `onChange` | |
| `EmptyState`, `Skeleton`, `Spinner` | | Estados de carga y vacío |
| `Rating` | `value`, `onChange?`, `readOnly` | 1 a 5 estrellas con texto accesible |
| `Timeline` | `steps` | Línea de tiempo de estados de una orden |
| `FileUpload` | `accept`, `maxSizeMb`, `onChange`, `error` | Certificado y fotos |
| `Toast` (opcional) | | Confirmaciones breves |

### 4.1 Mapa de estados a variantes

| Entidad | Estado → variante |
|---|---|
| Orden | `RECIBIDO` neutral · `EN_DIAGNOSTICO` info · `ESPERANDO_APROBACION` warning · `EN_REPARACION` info · `REPARADO` success · `ENTREGADO` success · `CANCELADO` danger |
| Prioridad | `URGENTE` danger · `ALTA` warning · `NORMAL` neutral · `BAJA` neutral |
| Cotización | `PENDIENTE_REVISION` warning · `COTIZADA` info · `APROBADA` success · `RECHAZADA` danger · `VENCIDA` neutral |
| Domicilio | `PENDIENTE` warning · `CONFIRMADA` info · `RECOGIDA`/`ENTREGADA` success · `CANCELADA` danger |
| Stock | Sobre el mínimo neutral · `≤ mínimo` warning · `0` danger |
| Técnico (verificación) | `PENDIENTE` warning · `APROBADO` success · `RECHAZADO` danger |

---

## 5. Convenciones de código

| Elemento | Convención | Ejemplo |
|---|---|---|
| Componentes | PascalCase | `OrderCard` |
| Hooks | `use` + camelCase | `useOrders` |
| Servicios | entidad + `Service` | `ordersService` |
| Tipos | PascalCase | `Orden`, `Cotizacion` |
| Archivos de componentes/páginas | PascalCase.tsx | `OrdersPage.tsx` |
| Archivos de hooks/utilidades | camelCase.ts | `useOrders.ts` |

Los **nombres de tipos y campos siguen el contrato de la API** (en español: `Orden`, `fechaEntregaEstimada`), no se traducen ni se renombran.

Componentes funcionales con props tipadas explícitamente y `export function Nombre`. Sin `export default` anónimo ni `React.FC`.

Orden de importaciones: 1) React; 2) librerías externas; 3) componentes internos (`@/components/...`); 4) hooks propios; 5) servicios y utilidades; 6) tipos (`import type`).

Prettier: sin punto y coma, comillas simples, coma final, 100 columnas. Se aplica solo al hacer commit.

---

## 6. Datos del servidor con TanStack Query

```tsx
// services/ordersService.ts
import { http } from '@/lib/http'
import type { Orden, Page } from '@/types'

export const ordersService = {
  getAll: (params?: Record<string, string | number>) =>
    http.get<Page<Orden>>('/ordenes', { params }).then((r) => r.data),
  getById: (id: number) => http.get<Orden>(`/ordenes/${id}`).then((r) => r.data),
}

// hooks/useOrders.ts
import { useQuery } from '@tanstack/react-query'
import { ordersService } from '@/services/ordersService'

export function useOrders(filters?: Record<string, string | number>) {
  return useQuery({ queryKey: ['orders', filters], queryFn: () => ordersService.getAll(filters) })
}
```

Reglas: `queryKey` siempre arreglo (`['orders']`, `['orders', id]`); los servicios devuelven `r.data`; toda mutación invalida el `queryKey` padre en `onSuccess`; no usar `useEffect` + `fetch` para datos del servidor; no llamar a Axios desde componentes.

---

## 7. Datos de prueba (mocks)

El frontend se desarrolla **antes** que el backend. `src/lib/http.ts` usa un adaptador de Axios que responde con datos de prueba cuando `VITE_USE_MOCKS` no es `'false'`. Al conectar el backend se define `VITE_USE_MOCKS=false` y **no cambia ninguna pantalla**.

- Los mocks viven en `src/mocks/` (`db.ts` con datos en memoria, `handlers/` por módulo, `mockAdapter.ts`).
- Deben respetar **exactamente** el contrato: rutas, métodos, paginación, formato de error, códigos de estado y roles.
- Simulan latencia (300–600 ms) y algún error ocasional para probar estados de carga y error.
- Datos realistas en español de Colombia (nombres, direcciones de Valledupar, precios en COP).

---

## 8. Formularios (React Hook Form + Zod 4)

```tsx
const schema = z.object({
  email: z.email('Correo no válido'),
  password: z.string().min(8, 'Mínimo 8 caracteres'),
})
type FormData = z.infer<typeof schema>

const { register, handleSubmit, formState: { errors } } = useForm<FormData>({
  resolver: zodResolver(schema),
})
```

Todo formulario usa un esquema Zod. Mensajes de error en español. Se muestran bajo cada campo con `error`.

---

## 9. Enrutamiento por rol

| Área | Rutas | Rol |
|---|---|---|
| Públicas | `/`, `/login`, `/registro`, `/registro-tecnico`, `/recuperar-password`, `/seguimiento/:codigo`, `/privacidad` | Todos |
| Cliente | `/cliente/inicio`, `/cliente/reparaciones`, `/cliente/reparaciones/:id`, `/cliente/dispositivos`, `/cliente/cotizar`, `/cliente/domicilio`, `/cliente/tienda`, `/cliente/chat`, `/cliente/notificaciones`, `/cliente/perfil` | `CLIENTE` |
| Técnico | `/taller/inicio`, `/taller/reparaciones`, `/taller/reparaciones/:id`, `/taller/calendario`, `/taller/chat`, `/taller/noticias`, `/taller/materiales`, `/taller/servicios`, `/taller/domicilios`, `/taller/estadisticas`, `/taller/resenas`, `/taller/notificaciones`, `/taller/configuracion` | `TECNICO` |
| Admin | `/admin/tecnicos` | `ADMIN` |

Un componente `RequireRole` protege cada área y redirige a `/login` (sin sesión) o a la página de inicio del rol (rol incorrecto). Tras el login, `CLIENTE` va a `/cliente/inicio`, `TECNICO` a `/taller/inicio` y `ADMIN` a `/admin/tecnicos`. Los modales usan estado local, no rutas anidadas.

---

## 10. Accesibilidad mínima

- Botón sin texto visible: `aria-label`.
- Imágenes decorativas `alt=""`; informativas con `alt` descriptivo.
- Tablas con `<caption>` o `aria-label`.
- Formularios: todo campo con `label`; errores asociados al campo.
- Modales con `<dialog>` nativo (captura el foco).
- Contraste AA; el estado nunca solo por color; foco siempre visible.
- Respetar `prefers-reduced-motion`.

---

## 11. Lo que NO hacer

| Evitar | Usar en cambio |
|---|---|
| `useEffect` + `fetch` para datos | TanStack Query |
| Hex directo (`#262626`) o clases fuera de los tokens (`text-slate-900`, `shadow-md`, `rounded-lg`) | Tokens (`text-carbon`, sin sombra, `rounded-none`) |
| Sintaxis de Tailwind 4 | Tailwind 3 con `tailwind.config.ts` |
| `any` | Tipos del dominio o `unknown` |
| `npm audit fix --force`, `--legacy-peer-deps` | Consultar al equipo |
| Instalar librerías sin aprobación | Usar las pre-aprobadas |
| Inventar rutas de la API | Seguir `docs/architecture/contrato-api.md` |
| Textos de la interfaz en inglés | Todo en español (Colombia) |
| Lógica de negocio en componentes | Hooks y servicios |
| `console.log` | Quitar o usar `console.warn`/`console.error` |
| Logo, nombre o fuente de otra marca | Marca propia de RepairSystem |

---

## 12. Agregar una nueva sección

1. `src/types/`: agregar los tipos del contrato.
2. `src/services/<entidad>Service.ts` y su handler en `src/mocks/handlers/`.
3. `src/hooks/use<Entidad>.ts`.
4. `src/pages/<Entidad>Page.tsx` con `<Page title="…">` y estados de carga, vacío y error.
5. Agregar la ruta (con su rol) en el enrutador y el ítem en el menú lateral.
6. Componentes de negocio complejos en `src/components/<entidad>/`.
7. `npm run lint && npm run typecheck && npm run build`, y abrir el Pull Request.
