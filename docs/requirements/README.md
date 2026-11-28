# Requerimientos — RepairSystem

Matriz de requerimientos funcionales (RF) y no funcionales (RNF). Cada RF tiene su propio archivo `RF-XXX-nombre.md` con la plantilla de iQFleet: descripción, actores, criterios de aceptación (CA), flujo del proceso, reglas de negocio, modelo de datos, endpoints y clases del backend.

**Fuente de verdad:** los archivos RF describen lo que el backend hace hoy. Si un RF y el [contrato de la API](../architecture/contrato-api.md) o el SQL difieren, manda el SQL, luego el contrato y luego el RF (y se corrige el documento). La tabla «Resumen de criterios clave» de más abajo es el resumen original y cada archivo RF la detalla y, donde la implementación se precisó (por ejemplo, 5 intentos de código en RF-004 o el canal `APP` de RF-019), la corrige.

**Diferencia con iQFleet:** la sección «Comandos y Queries (CQRS)» se reemplaza por «Clases del backend», porque el proyecto usa capas simples sin CQRS (D-15).

Otros documentos relacionados: [casos de uso](../casos-de-uso/casos-de-uso.md) y [arquitectura general](../architecture/overview.md).

## Requerimientos funcionales

| ID | Módulo | Roles | Prioridad | Fase | Rutas del frontend |
|----|--------|-------|-----------|------|--------------------|
| [RF-001](RF-001-autenticacion-roles.md) | Autenticación y roles (login único) | Todos | Alta | 1 | `/login` |
| [RF-002](RF-002-registro-clientes.md) | Registro de clientes | Cliente | Alta | 1 | `/registro` |
| [RF-003](RF-003-registro-tecnicos-verificacion.md) | Registro de técnicos y verificación de certificado | Técnico, Admin | Alta | 1 | `/registro-tecnico`, `/admin/tecnicos` |
| [RF-004](RF-004-recuperacion-contrasena.md) | Recuperación de contraseña | Todos | Media | 3 | `/recuperar-password` |
| [RF-005](RF-005-dispositivos-cliente.md) | Dispositivos del cliente (varios por cliente) | Cliente | Alta | 1 | `/cliente/dispositivos` |
| [RF-006](RF-006-ordenes-reparacion.md) | Órdenes de reparación, fotos de recepción y garantía | Técnico | Alta | 1 | `/taller/reparaciones` |
| [RF-007](RF-007-seguimiento-reparaciones.md) | Seguimiento de reparaciones y código de seguimiento | Cliente, Público | Alta | 1 | `/cliente/reparaciones`, `/seguimiento/:codigo` |
| [RF-008](RF-008-catalogo-servicios-configuracion.md) | Catálogo de servicios y configuración de precios | Técnico | Alta | 2 | `/taller/servicios`, `/taller/configuracion` |
| [RF-009](RF-009-cotizacion-aprobacion.md) | Cotización y aprobación por el cliente | Cliente, Técnico | Alta | 2 | `/cliente/cotizar` |
| [RF-010](RF-010-servicio-domicilio.md) | Servicio a domicilio (recogida y entrega, enlace `wa.me`) | Cliente, Técnico | Media | 2 | `/cliente/domicilio`, `/taller/domicilios` |
| [RF-011](RF-011-calendario-agenda.md) | Calendario y asignación de fechas por prioridad | Técnico | Alta | 2 | `/taller/calendario` |
| [RF-012](RF-012-chat-cliente.md) | Chat por cliente | Cliente, Técnico | Media | 2 | `/cliente/chat`, `/taller/chat` |
| [RF-013](RF-013-noticias-promociones.md) | Noticias y promociones | Técnico, Cliente | Media | 3 | `/taller/noticias`, `/cliente/inicio` |
| [RF-014](RF-014-tienda-repuestos.md) | Tienda de repuestos (enlaces por marca) | Cliente, Técnico | Media | 3 | `/cliente/tienda` |
| [RF-015](RF-015-resenas-satisfaccion.md) | Reseñas de satisfacción | Cliente, Técnico | Media | 3 | detalle de reparación, `/taller/resenas` |
| [RF-016](RF-016-inventario-materiales.md) | Inventario de materiales, compras y gastos por proyecto | Técnico | Alta | 2 | `/taller/materiales` |
| [RF-017](RF-017-estadisticas-tecnico.md) | Estadísticas del técnico | Técnico | Media | 3 | `/taller/estadisticas` |
| [RF-018](RF-018-pagos-abonos.md) | Pagos y abonos | Técnico, Cliente | Media | 3 | detalle de reparación |
| [RF-019](RF-019-notificaciones.md) | Notificaciones (en la app, correo, Telegram, `wa.me`) | Todos | Media | 3 | `/cliente/notificaciones`, `/taller/notificaciones` |
| [RF-020](RF-020-proteccion-datos-consentimiento.md) | Aviso de protección de datos y consentimiento | Todos | Alta | 1 | `/registro`, `/privacidad` |

**Fases:** 1 = base (semana 1), 2 = operación del taller (semana 2), 3 = complementos y pulido (semana 3).

## Resumen de criterios clave por RF

| RF | Criterios y reglas principales |
|----|-------------------------------|
| 001 | Un solo formulario de login (correo y contraseña). Tras entrar, el sistema redirige según el rol (`CLIENTE` → `/cliente/inicio`, `TECNICO` → `/taller/inicio`, `ADMIN` → `/admin/tecnicos`). Un técnico no verificado no puede entrar al panel. Bloqueo temporal tras 5 intentos fallidos. JWT con vencimiento configurable |
| 002 | Datos: nombres, apellidos, documento, correo, teléfono, dirección, contraseña (mín. 8 caracteres, 1 mayúscula, 1 número). Documento y correo únicos. Debe aceptar el tratamiento de datos |
| 003 | El técnico adjunta un certificado (PDF, JPG o PNG, máx. 5 MB). Estado `PENDIENTE` hasta que un administrador lo aprueba o rechaza (con motivo). Solo técnicos `APROBADO` operan el panel |
| 004 | Código de 6 dígitos con vigencia de 15 minutos, un solo uso. El mensaje de error no revela si el correo existe |
| 005 | Un cliente puede registrar varios dispositivos (tipo, marca, modelo, serial opcional, descripción). No se elimina un dispositivo con órdenes |
| 006 | El técnico registra la recepción de un dispositivo: falla reportada, prioridad, fotos del estado inicial, garantía en días. Cambia el estado según el flujo permitido. Registra diagnóstico |
| 007 | El cliente ve sus órdenes agrupadas (en proceso, terminadas) y el detalle con línea de tiempo. Cualquier persona con el código puede ver el estado, sin datos personales |
| 008 | El técnico define tarifa por hora, margen (%), horas por día y horario. Crea servicios del catálogo con horas estimadas y materiales |
| 009 | El cliente elige dispositivo, marca, modelo y problema o mantenimiento. El sistema calcula `(materiales + horas × tarifa) × (1 + margen)` y la fecha estimada. El cliente aprueba o rechaza; solo una cotización aprobada genera la orden |
| 010 | El cliente solicita recogida o entrega indicando dirección, ventana horaria y notas. El sistema guarda la solicitud y genera el enlace `wa.me` con todos los datos. Puede cancelarla mientras no esté `RECOGIDA`/`ENTREGADA` |
| 011 | Vista de calendario con las entregas por día y hora, ordenadas por prioridad. El sistema propone la fecha según las horas estimadas, las horas por día y los huecos libres |
| 012 | Una conversación por cliente. Mensajes de texto con fecha y hora, indicador de no leído. Primera versión con consulta periódica |
| 013 | El técnico publica noticias (título, texto, enlace, imagen opcional, fecha de vencimiento). El cliente ve las vigentes en su inicio |
| 014 | Enlaces organizados por marca (una sección por marca), modelo y categoría (controles, cables, cabezales, kits de limpieza…). Abre en una pestaña nueva |
| 015 | Solo órdenes `ENTREGADO`; una reseña por orden; calificación 1 a 5 y comentario opcional. El técnico ve promedio y comentarios |
| 016 | Materiales con stock, stock mínimo y costo. Registro de compras (cantidad y costo) y de consumo por orden. Alertas cuando `stock ≤ stock mínimo`. Costo real por proyecto |
| 017 | Carga de trabajo por semana y mes, proyectos (en proceso, terminados, no iniciados), satisfacción promedio, ingresos y gastos, materiales por agotarse |
| 018 | Una orden admite varios abonos (efectivo, transferencia). Se muestra saldo pendiente. El técnico registra; el cliente consulta |
| 019 | Notificación en la aplicación ante cada cambio relevante (estado, cotización, domicilio, mensaje). Correo y Telegram quedan como preferencia guardada (hoy solo se entrega el canal `APP`, D-28). Botón "Avisar por WhatsApp" con `wa.me`. Preferencias por canal |
| 020 | Casilla obligatoria de aceptación del tratamiento de datos personales en el registro y página de política de privacidad |

## Requerimientos no funcionales (resumen)

Detalle de cómo se cumple y se comprueba cada uno: [RNF-001](RNF-001-requisitos-no-funcionales.md).

| ID | Categoría | Criterio |
|----|-----------|----------|
| RNF-001 | Seguridad | Todos los endpoints requieren JWT, salvo login, registro, recuperación y seguimiento público. Contraseñas con BCrypt. Autorización por rol (403). Validación de entrada. Archivos validados por tipo y tamaño |
| RNF-002 | Rendimiento | Consultas < 500 ms para 1.000 registros. Paginación obligatoria (`page`, `size`, máx. 100) |
| RNF-003 | Usabilidad | Interfaz en español, responsiva (móvil y escritorio), estados de carga, vacío y error en toda lista |
| RNF-004 | Accesibilidad | Contraste mínimo AA, foco visible, etiquetas en formularios, el estado nunca se comunica solo con color |
| RNF-005 | Consistencia de la API | Errores en formato único, códigos HTTP semánticos, fechas en ISO 8601 |
| RNF-006 | Mantenibilidad | Un PR por tarea, commits convencionales, CI en verde, documentación actualizada |
| RNF-007 | Portabilidad | Configuración por variables de entorno; PostgreSQL local con Docker |
| RNF-008 | Privacidad | Datos personales solo visibles para su dueño y el técnico; el seguimiento público no muestra datos personales |
