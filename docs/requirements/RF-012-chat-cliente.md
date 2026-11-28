# RF-012 — Chat por Cliente

| Campo | Detalle |
|---|---|
| **ID** | RF-012 |
| **Módulo** | Chat |
| **Prioridad** | Media |
| **Fase** | 2 |
| **Estado** | Backend implementado y probado. El frontend usa datos de prueba (mocks) hasta la integración |
| **Depende de** | RF-001, RF-006 |
| **Relacionado con** | RF-019 |
| **Pantallas del frontend** | `/cliente/chat`, `/taller/chat` |

---

## 1. Descripción

Cada cliente tiene **una conversación** con el taller para resolver dudas sobre sus reparaciones. Los mensajes son de texto con fecha y hora, y se marcan como leídos. La primera versión usa consultas periódicas (polling) y no WebSocket.

---

## 2. Actores

| Actor | Rol |
|---|---|
| Cliente | Escribe y lee mensajes en su conversación |
| Técnico | Ve todas las conversaciones y responde |
| Sistema (RepairSystem) | Guarda los mensajes, cuenta no leídos y avisa a la otra persona |

---

## 3. Criterios de Aceptación

### CA-012-1: Una conversación por cliente
1. La conversación del cliente debe crearse sola la primera vez que la consulta, con el técnico del taller (`404` si aún no hay un técnico aprobado).
2. El técnico debe poder abrir o encontrar la conversación de un cliente (`POST` con `clienteId`; `404` si no existe).

### CA-012-2: Lista de conversaciones
3. El cliente debe ver solo la suya; el técnico todas, con la de mensaje más reciente primero.
4. Cada conversación debe mostrar el último mensaje (máx. 100 caracteres) y cuántos mensajes le faltan por leer a quien consulta.

### CA-012-3: Mensajes
5. El mensaje debe tener texto obligatorio de máximo 2000 caracteres (se recortan los espacios) y responder `201`.
6. Los mensajes deben devolverse paginados, del más reciente al más antiguo.

### CA-012-4: Privacidad
7. Un cliente que pide una conversación ajena debe recibir `404`; el técnico puede abrir cualquiera.

### CA-012-5: Lectura
8. `PATCH .../leido` debe marcar como leídos los mensajes de la otra persona y responder `204`.

### CA-012-6: Avisos
9. Un mensaje debe avisar a la otra persona (`MENSAJE_NUEVO`) solo si no tenía ya mensajes suyos sin leer.

### CA-012-7: Actualización
10. El frontend debe consultar cada pocos segundos (5 a 10 s) los mensajes de la conversación abierta y la lista de conversaciones.

---

## 4. Flujo del proceso

```
[Cliente]  Abre /cliente/chat
           │
[Sistema]  Busca su conversación; si no existe, la crea con el técnico del taller
           ▼
[Cliente]  Escribe un mensaje ── POST .../mensajes → 201
           │
[Sistema]  Guarda · actualiza último mensaje · avisa al técnico si no tenía no leídos suyos
           ▼
[Técnico]  Ve la lista (no leídos), abre la conversación, responde
           │
[Ambos]    Marcan leído (PATCH .../leido) y consultan cada 5–10 s (polling)
```

---

## 5. Reglas de negocio

- Una conversación por cliente, no por dispositivo (D-11, D-32).
- Sin WebSocket: para un taller pequeño unos segundos de retraso no importan.
- Las conversaciones ajenas devuelven `404` y no `403` para no revelar su existencia (D-34).
- Cinco mensajes seguidos generan un solo aviso (D-33).

---

## 6. Modelo de datos

```
Conversacion
├── id, cliente (FK único), tecnico (FK), ultimoMensajeFecha
Mensaje
├── id, conversacion (FK)
├── remitenteRol  ENUM  CLIENTE, TECNICO
├── texto VARCHAR(2000), fecha, leido
```

---

## 7. Endpoints API REST

| Método | Ruta | Descripción | Código | Autenticación |
|---|---|---|---|---|
| `GET` | `/api/chat/conversaciones` | Lista de conversaciones (arreglo) | 200 | `CLIENTE`, `TECNICO` |
| `POST` | `/api/chat/conversaciones` | Abre la conversación de un cliente `{ clienteId }` | 200 | `TECNICO` |
| `GET` | `/api/chat/conversaciones/{id}/mensajes` | Mensajes paginados (más recientes primero) | 200 | `CLIENTE`, `TECNICO` |
| `POST` | `/api/chat/conversaciones/{id}/mensajes` | Envía `{ texto }` | 201 | `CLIENTE`, `TECNICO` |
| `PATCH` | `/api/chat/conversaciones/{id}/leido` | Marca como leídos | 204 | `CLIENTE`, `TECNICO` |

Cuerpos y respuestas detallados: [contrato de la API](../architecture/contrato-api.md).

---

## 8. Clases del backend

El backend usa capas simples (D-15), sin CQRS: el controlador recibe la petición, el servicio aplica las reglas y el repositorio guarda.

| Capa | Clases |
|---|---|
| Presentación | `ChatController`, `ChatDtos` |
| Servicio | `ChatService`, `NotificacionService` |
| Repositorio | `ConversacionRepository`, `MensajeRepository` |
| Dominio | `Conversacion`, `Mensaje` |
