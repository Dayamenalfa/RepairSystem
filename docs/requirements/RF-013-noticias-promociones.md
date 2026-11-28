# RF-013 — Noticias y Promociones

| Campo | Detalle |
|---|---|
| **ID** | RF-013 |
| **Módulo** | Noticias |
| **Prioridad** | Media |
| **Fase** | 3 |
| **Estado** | Backend implementado y probado. El frontend usa datos de prueba (mocks) hasta la integración |
| **Depende de** | RF-003 |
| **Relacionado con** | RF-019 |
| **Pantallas del frontend** | `/taller/noticias`, `/cliente/inicio` |

---

## 1. Descripción

El técnico publica **noticias y promociones** del taller (título, texto, tipo, enlace, imagen y fecha de vencimiento opcionales). Cada tipo tiene su carpeta de imágenes en el frontend. Los clientes ven las vigentes en su pantalla de inicio, con las que aún no han visto resaltadas como nuevas. Al publicar, todos los clientes activos reciben una notificación.

---

## 2. Actores

| Actor | Rol |
|---|---|
| Técnico | Crea, edita y borra noticias |
| Cliente | Lee las noticias vigentes |
| Sistema (RepairSystem) | Filtra por vigencia y notifica |

---

## 3. Criterios de Aceptación

### CA-013-1: Publicar
1. El técnico debe poder crear una noticia con título (3 a 150 caracteres), texto (máx. 1000), tipo (`PROMOCION`, `NOVEDAD`, `AVISO` o `CONSEJO`; sin él, `NOVEDAD`), enlace e imagen opcionales y fecha de vencimiento opcional.
2. Los enlaces deben empezar por `http://` o `https://` (`400` si no); un texto vacío equivale a «sin enlace».
3. La fecha de vencimiento debe ser futura (`400` si no); sin ella la noticia no vence.

### CA-013-2: Vigencia
4. Una noticia debe ser vigente si no está borrada, ya se publicó y su vencimiento no pasó.

### CA-013-3: Qué ve cada rol
5. El cliente debe ver solo las vigentes (máx. 50), de la más reciente a la más antigua.
6. El técnico debe ver todas las que no borró, incluidas las vencidas (máx. 100), con un indicador de si hoy las ve el cliente.

### CA-013-4: Edición y borrado
7. El técnico debe poder editar una noticia conservando su fecha de publicación (`404` si no existe o fue borrada).
8. Borrar debe desactivar la noticia (`204`); deja de verse pero se conserva.

### CA-013-5: Imagen según el tipo
9. El frontend debe mostrar en cada noticia una imagen tomada de la carpeta de su tipo (`/img/noticias/<tipo>/<n>.jpg`), elegida según el `id` para que parezca al azar pero no cambie entre visitas.
10. Si la noticia trae `imagenUrl`, debe usarse esa imagen; si falta o no carga, debe mostrarse un bloque neutro con un ícono.

### CA-013-6: Noticias nuevas
11. El cliente debe recibir cada noticia con `nueva: true` mientras no la haya visto; el técnico siempre recibe `nueva: false`.
12. El frontend debe resaltar las noticias nuevas (borde de acento y etiqueta «Nueva»).
13. El cliente debe poder marcar una noticia como vista (`PATCH /api/noticias/{id}/vista`, `204`) o todas a la vez (`PATCH /api/noticias/vistas`, `204`); el servidor responde `404` si la noticia no existe, está borrada o ya no es vigente.

### CA-013-7: Aviso
14. Al crear una noticia, todos los clientes con cuenta activa deben recibir una notificación `NOTICIA`.

---

## 4. Flujo del proceso

```
[Técnico]  Escribe título, texto, elige el tipo; enlace y vencimiento (opcionales)
           │
[Sistema]  Valida (enlaces http/https, vencimiento futuro) → guarda → notifica a los clientes
           ▼
[Cliente]  Ve en su inicio las noticias vigentes (GET /api/noticias); las nuevas salen resaltadas
           y se marcan como vistas (PATCH .../vista)
[Técnico]  Edita (PUT) o borra (DELETE = desactiva)
```

---

## 5. Reglas de negocio

- Las listas son arreglos, no páginas (D-31).
- Los enlaces se validan para evitar esquemas como `javascript:` (D-30).
- Borrar = desactivar (D-29).
- Tipos e imágenes por carpeta: D-48 y D-49. Noticias vistas por usuario: D-50.

---

## 6. Modelo de datos

```
Noticia
├── id, tecnico (FK)
├── titulo VARCHAR(150), texto VARCHAR(1000)
├── tipo  ENUM  PROMOCION, NOVEDAD, AVISO, CONSEJO (default NOVEDAD)
├── enlace, imagenUrl
├── publicadaDesde, vigenteHasta (nullable)
└── activa BOOLEAN
NoticiaVista  (V7)
└── usuario (FK), noticia (FK)  · clave primaria compuesta · fecha
```

---

## 7. Endpoints API REST

| Método | Ruta | Descripción | Código | Autenticación |
|---|---|---|---|---|
| `GET` | `/api/noticias` | Lista (cliente: vigentes; técnico: todas) | 200 | `CLIENTE`, `TECNICO` |
| `POST` | `/api/noticias` | Publica | 201 | `TECNICO` |
| `PUT` | `/api/noticias/{id}` | Edita | 200 | `TECNICO` |
| `DELETE` | `/api/noticias/{id}` | Desactiva | 204 | `TECNICO` |
| `PATCH` | `/api/noticias/{id}/vista` | Marca una noticia como vista | 204 | `CLIENTE` |
| `PATCH` | `/api/noticias/vistas` | Marca todas las vigentes como vistas | 204 | `CLIENTE` |

Cuerpos y respuestas detallados: [contrato de la API](../architecture/contrato-api.md).

---

## 8. Clases del backend

El backend usa capas simples (D-15), sin CQRS: el controlador recibe la petición, el servicio aplica las reglas y el repositorio guarda.

| Capa | Clases |
|---|---|
| Presentación | `NoticiaController`, `NoticiaDtos` |
| Servicio | `NoticiaService`, `NotificacionService` |
| Repositorio | `NoticiaRepository` (incluye las consultas de noticias vistas) |
| Dominio | `Noticia`, `TipoNoticia` |
