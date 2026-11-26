# Registro de decisiones — RepairSystem

Decisiones tomadas por el equipo. Si una decisión cambia, se agrega una fila nueva; no se borra la anterior.

| # | Decisión | Motivo |
|---|----------|--------|
| D-01 | **Stack:** React 18 + Vite + TypeScript + Tailwind 3 (frontend); Spring Boot (Java 25, Maven) (backend); PostgreSQL | Recomendación de un mentor y experiencia previa con Spring Boot en iQFleet. El profesor no permitía otros programas y se asumen las consecuencias respecto al Avance 1 |
| D-02 | **Un solo taller / técnico** en la versión inicial | Plazo de 2,5 semanas. El modelo incluye `tecnico_id` para crecer después |
| D-03 | **Tres roles:** cliente, técnico y administrador. El administrador es el equipo del proyecto | El técnico sube un certificado que alguien debe verificar |
| D-04 | **Un solo login** y redirección según el rol | Requisito del producto |
| D-05 | **Cotización calculada:** `(materiales + horas × tarifa) × (1 + margen)`. El técnico carga precios de materiales, horas estimadas, tarifa por hora, margen y horas por día | El sistema calcula precio y plazo. El cliente debe aprobar la cotización |
| D-06 | **Fecha de entrega asignada por el sistema** según horas estimadas, horas por día y disponibilidad del calendario | Lógica de backend; el frontend solo muestra el resultado |
| D-07 | **Domicilio por enlace `wa.me`** hacia una mensajería local (Servientrega o Servi Flash, por confirmar). El sistema guarda la solicitud y su estado, incluida la cancelación | La API oficial de WhatsApp cobra por mensaje de plantilla entregado y exige cuenta empresarial verificada |
| D-08 | **Notificaciones:** en la aplicación (obligatorio), correo electrónico, bot de Telegram (opcional) y botón "Avisar por WhatsApp" con enlace `wa.me` desde el panel del técnico. SMS y API de WhatsApp quedan descartados por costo | Se busca una solución gratuita |
| D-09 | **Reseña:** solo después de entregar el equipo y una por reparación | Evita reseñas sin servicio real |
| D-10 | **Tienda:** solo enlaces externos (sin compra en el sistema), organizados por marca | Alcance |
| D-11 | **Chat por cliente** (una conversación por cliente, no por dispositivo). Primera versión con consulta periódica; WebSocket si hay tiempo | Simplicidad |
| D-12 | **Diseño:** estilo austero blanco/carbón adaptado a Tailwind 3, fuente Inter, con colores de estado de bajo impacto | Ver `docs/design/README.md` |
| D-13 | **Frontend primero con mocks** que respetan el contrato de la API | Permite avanzar sin esperar al backend |
| D-14 | **Se incluyen todas las sugerencias:** aprobación de cotización, notificaciones, recuperación de contraseña, fotos de recepción, código de seguimiento, pagos/abonos, garantía y aviso de datos personales | Decisión del equipo |
| D-15 | **Backend por capas simples:** `presentation → service → repository → domain`, más `security` y `config`. Sin CQRS ni Mediator | La arquitectura de iQFleet es más compleja de lo que el plazo de 2,5 semanas permite. Ver `standards/BACKEND_STANDARDS.md` |
| D-16 | **Autenticación con JWT (HS256)**, sesión sin estado, rol dentro del token y comprobación de cuenta activa en cada petición | Requisito de RF-001; permite desactivar usuarios con efecto inmediato |
| D-17 | **El esquema lo crean migraciones de Flyway** (V1 a V3 ya cubren las 25 tablas); Hibernate solo valida. No se edita una migración fusionada | Todo el equipo y el despliegue obtienen exactamente la misma base de datos |
| D-18 | **Certificados de técnicos guardados en disco** (`uploads/`) en desarrollo; en producción se usará almacenamiento externo (por definir) | El disco de los servicios gratuitos se borra al reiniciar |
| D-19 | **Cotizaciones vigentes 7 días.** Pasado el plazo pasan a `VENCIDA` y no se pueden aprobar; el técnico puede volver a cotizarlas | Evita aprobar precios viejos. El plazo es una constante del servicio, fácil de cambiar |
| D-20 | **La orden creada al aprobar hereda el precio aprobado:** `costoManoObra = total aprobado − materiales cotizados`; los materiales reales se suman al registrarlos | El cliente paga lo que aprobó aunque el técnico registre los materiales después |
| D-21 | **Eliminar un servicio del catálogo lo desactiva** (`activo = false`) | Las cotizaciones hechas lo referencian |
| D-22 | **La configuración que ve el cliente oculta tarifa y margen** | Son datos internos del taller. El cliente ve el desglose de cada cotización |
| D-23 | **El "taller" de las cotizaciones es el técnico aprobado más antiguo** | Consecuencia de D-02 (un solo taller). Con más técnicos habría que elegir taller |
| D-24 | **La agenda atiende las órdenes activas en cola**, por prioridad (`URGENTE` primero) y, a igual prioridad, por fecha de ingreso; cada una ocupa sus horas estimadas dentro del horario del taller. Se recalcula al crear, cambiar estado o prioridad, ajustar horas o responder una aprobación | Cumple D-06 con una regla simple y predecible. Si el técnico sube una prioridad, las demás fechas se corren solas |
| D-25 | **La fecha de una cotización es prudente** (suma todas las órdenes activas); al aprobarla, la agenda real puede adelantarla | Evita prometer fechas que dependan de prioridades futuras |
| D-26 | **Domicilio: entrega solo con el equipo `REPARADO`, recogida solo antes de que el taller lo tenga; el cliente solo cancela; el técnico avanza paso a paso** | Mantiene coherente el estado del domicilio con el de la orden |
| D-27 | **El cliente puede aprobar o rechazar una orden en `ESPERANDO_APROBACION`** (rechazar la cancela). El técnico fija horas y mano de obra con `PATCH /api/ordenes/{id}/costos` | Cierra el hueco de los costos extra después del diagnóstico. En el frontend el botón es opcional: también se puede acordar por chat |
| D-28 | **Las notificaciones se generan en el servidor** cuando pasa algo relevante (estado de una orden, cotización, domicilio, reseña, stock bajo, noticia). Solo el canal `APP` se entrega; `CORREO` y `TELEGRAM` quedan como preferencia | Da la campana completa sin depender de servicios externos. Los envíos reales se pueden agregar después sin cambiar la API |
| D-29 | **Noticias y enlaces de la tienda se borran desactivándolos**; el cliente solo ve noticias vigentes | Se puede recuperar un dato borrado por error y la base conserva el historial |
| D-30 | **Los enlaces que escribe el técnico (noticias, imágenes, tienda) deben empezar por `http://` o `https://`** | Evita direcciones como `javascript:` que podrían ejecutar código al abrirse |
| D-31 | **Noticias, marcas y enlaces de la tienda se devuelven como arreglo, no como página**; las notificaciones sí van paginadas | Son listas cortas que el frontend filtra y agrupa; las notificaciones pueden crecer sin límite |
| D-32 | **El chat usa consultas periódicas (polling), sin WebSocket**, con una conversación por cliente que se crea sola | Cumple D-11 con menos piezas; para un taller pequeño unos segundos de retraso no importan |
| D-33 | **Un mensaje solo avisa a la otra persona si no tenía ya mensajes tuyos sin leer** (`MENSAJE_NUEVO`) | Cinco mensajes seguidos no llenan la campana de notificaciones |
| D-34 | **Un cliente solo ve su conversación (`404` en las ajenas); el técnico ve y abre todas** | Mantiene privadas las charlas entre clientes sin ocultar nada al taller |
| D-35 | **Las estadísticas cuentan los días en la hora del taller (`America/Bogota`)**; semana de lunes a domingo | Un abono a las 9 p. m. cuenta ese día y no el siguiente (UTC) |
| D-36 | **Ingresos = abonos recibidos; gastos = compras de materiales; balance = ingresos − gastos** | Es lo que el taller ya registra. No hay factura ni costos fijos todavía |
| D-37 | **Las horas programadas de un día son las horas estimadas de las órdenes activas cuya entrega estimada cae ese día** | Es una vista de carga sencilla; la agenda detallada sigue en el calendario (D-24) |
| D-38 | **La recuperación de contraseña usa un código de 6 dígitos por correo**, con vigencia de 15 minutos, 5 intentos y un comprobante temporal de un solo uso para fijar la contraseña nueva | Sencillo para el usuario y sin enlaces que dependan de la dirección del frontend. El código se guarda cifrado |
| D-39 | **Ninguna respuesta de la recuperación revela si un correo existe** (misma respuesta y mismo error siempre); además no se envía más de un código por minuto | Evita que alguien descubra qué correos tienen cuenta y que se use la API para llenar de correos a una persona |
| D-40 | **Los correos salen por la API HTTP de Brevo** (plan gratuito), no por SMTP. Sin llave configurada, el correo solo se escribe en la consola | Los servicios de alojamiento gratuitos suelen bloquear los puertos SMTP. En desarrollo no hace falta ninguna cuenta |
| D-41 | **Las fotos de las órdenes se piden sin token** (`/api/archivos/fotos/{uuid}`), con nombre aleatorio. Solo JPG y PNG, máximo 8 MB y 12 por orden | Una etiqueta `<img>` no puede enviar el token. Son fotos de equipos, no datos personales; el nombre no se puede adivinar |
