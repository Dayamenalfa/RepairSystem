# RF-019 — Notificaciones

| Campo | Detalle |
|---|---|
| **ID** | RF-019 |
| **Módulo** | Notificaciones |
| **Prioridad** | Media |
| **Fase** | 3 |
| **Estado** | Backend implementado y probado. El frontend usa datos de prueba (mocks) hasta la integración |
| **Depende de** | RF-001 |
| **Relacionado con** | RF-006, RF-009, RF-010, RF-012, RF-013, RF-015, RF-016 |
| **Pantallas del frontend** | `/cliente/notificaciones`, `/taller/notificaciones` |

---

## 1. Descripción

El sistema genera **notificaciones en la aplicación** (la campana) cuando pasa algo relevante: cambios de estado, cotizaciones, domicilios, mensajes, reseñas, noticias y stock bajo. Cada persona ve las suyas, las marca como leídas y define sus preferencias por canal. En esta versión solo se entrega el canal `APP`; `CORREO` y `TELEGRAM` quedan guardados como preferencia.

---

## 2. Actores

| Actor | Rol |
|---|---|
| Cliente y técnico | Reciben, leen y configuran sus notificaciones |
| Sistema (RepairSystem) | Genera las notificaciones según el evento y las preferencias |

---

## 3. Criterios de Aceptación

### CA-019-1: Generación
1. El sistema debe crear la notificación en el momento del evento, para la persona que corresponde (ver tabla de tipos).
2. Si una persona apagó el canal `APP`, no debe recibir avisos en la campana.

### CA-019-2: Lista
3. El usuario debe ver solo sus notificaciones, paginadas, de la más reciente a la más antigua, con el filtro `soloNoLeidas`.
4. Cada notificación debe traer tipo, título, mensaje, un enlace interno al frontend (o `null`), si fue leída y la fecha.
5. El contador de la campana debe obtenerse con `?soloNoLeidas=true&size=1` leyendo `totalElements`.

### CA-019-3: Lectura
6. El usuario debe poder marcar una notificación como leída (`404` si no es suya) y marcar todas como leídas (`204`).

### CA-019-4: Preferencias
7. El sistema debe devolver siempre tres canales (`APP`, `CORREO`, `TELEGRAM`); sin nada guardado, `APP` activo y los demás apagados.
8. Para activar `TELEGRAM` debe exigirse un `telegramChatId` numérico (`400` si falta), conservando el anterior si ya existía.
9. El sistema debe rechazar canales repetidos o sin `canal` o `activo` (`400`).

### CA-019-5: Botón de WhatsApp
10. El panel del técnico debe ofrecer «Avisar por WhatsApp» con un enlace `wa.me` armado por el frontend; el sistema no envía mensajes de WhatsApp.

---

## 4. Flujo del proceso

```
[Evento]   Cambia una orden / llega cotización / domicilio / mensaje / reseña / noticia / stock bajo
           │
[Sistema]  Notificador crea la notificación para la persona correcta (si tiene APP activo)
           ▼
[Usuario]  Ve el contador en la campana (GET ?soloNoLeidas=true&size=1)
           │  abre la lista → toca una → va al enlaceInterno
           │  PATCH .../leida   ó   PATCH .../leidas (todas)
```

---

## 5. Reglas de negocio

- Tipos y destinatarios: `ORDEN_CREADA` (cliente), `ORDEN_ESTADO` (cliente), `ORDEN_RESPUESTA` (técnico), `COTIZACION_REVISION` (técnico), `COTIZACION_APROBADA` (técnico), `DOMICILIO_NUEVO` (técnico), `DOMICILIO_ESTADO` (cliente o técnico), `RESENA_NUEVA` (técnico), `STOCK_BAJO` (técnico), `NOTICIA` (todos los clientes), `MENSAJE_NUEVO` (la otra persona del chat).
- Los servicios dependen de la interfaz `Notificador`, así que los envíos por correo o Telegram se pueden agregar sin cambiar la API (D-28).
- El correo de recuperación de contraseña (RF-004) es independiente de estas preferencias.

---

## 6. Modelo de datos

```
Notificacion
├── id, usuario (FK), tipo, titulo, mensaje
├── enlaceInterno VARCHAR nullable
├── leida BOOLEAN, fecha
PreferenciaNotificacion
├── usuario (FK), canal  ENUM  APP, CORREO, TELEGRAM
└── activo BOOLEAN, telegramChatId nullable
```

---

## 7. Endpoints API REST

| Método | Ruta | Descripción | Código | Autenticación |
|---|---|---|---|---|
| `GET` | `/api/notificaciones` | Lista paginada (`soloNoLeidas`) | 200 | Todos los roles |
| `PATCH` | `/api/notificaciones/{id}/leida` | Marca una como leída | 200 | Todos los roles |
| `PATCH` | `/api/notificaciones/leidas` | Marca todas como leídas | 204 | Todos los roles |
| `GET` | `/api/notificaciones/preferencias` | Consulta las preferencias | 200 | Todos los roles |
| `PUT` | `/api/notificaciones/preferencias` | Actualiza las preferencias | 200 | Todos los roles |

Cuerpos y respuestas detallados: [contrato de la API](../architecture/contrato-api.md).

---

## 8. Clases del backend

El backend usa capas simples (D-15), sin CQRS: el controlador recibe la petición, el servicio aplica las reglas y el repositorio guarda.

| Capa | Clases |
|---|---|
| Presentación | `NotificacionController`, `NotificacionDtos` |
| Servicio | `NotificacionService` (implementa `Notificador`), `TextosNotificacion` |
| Repositorio | `NotificacionRepository`, `PreferenciaNotificacionRepository` |
| Dominio | `Notificacion`, `TipoNotificacion`, `CanalNotificacion` |
