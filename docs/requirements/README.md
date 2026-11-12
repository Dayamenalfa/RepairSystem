# Requerimientos — RepairSystem

Matriz de requerimientos funcionales (RF) y no funcionales (RNF). Cada RF tendrá su propio archivo `RF-XXX-nombre.md` con la plantilla de iQFleet: descripción, actores, criterios de aceptación, reglas de negocio, validaciones, modelo de datos, endpoints y comandos/consultas.

**Estado de los archivos individuales:** pendientes de redactar, por lotes. Mientras tanto, esta matriz, el [modelo de datos](../architecture/modelo-datos.md) y el [contrato de la API](../architecture/contrato-api.md) son la fuente de verdad.

## Requerimientos funcionales

| ID | Módulo | Roles | Prioridad | Fase | Rutas del frontend |
|----|--------|-------|-----------|------|--------------------|
| RF-001 | Autenticación y roles (login único) | Todos | Alta | 1 | `/login` |
| RF-002 | Registro de clientes | Cliente | Alta | 1 | `/registro` |
| RF-003 | Registro de técnicos y verificación de certificado | Técnico, Admin | Alta | 1 | `/registro-tecnico`, `/admin/tecnicos` |
| RF-004 | Recuperación de contraseña | Todos | Media | 3 | `/recuperar-password` |
| RF-005 | Dispositivos del cliente (varios por cliente) | Cliente | Alta | 1 | `/cliente/dispositivos` |
| RF-006 | Órdenes de reparación, fotos de recepción y garantía | Técnico | Alta | 1 | `/taller/reparaciones` |
| RF-007 | Seguimiento de reparaciones y código de seguimiento | Cliente, Público | Alta | 1 | `/cliente/reparaciones`, `/seguimiento/:codigo` |
| RF-008 | Catálogo de servicios y configuración de precios | Técnico | Alta | 2 | `/taller/servicios`, `/taller/configuracion` |
| RF-009 | Cotización y aprobación por el cliente | Cliente, Técnico | Alta | 2 | `/cliente/cotizar` |
| RF-010 | Servicio a domicilio (recogida y entrega, enlace `wa.me`) | Cliente, Técnico | Media | 2 | `/cliente/domicilio`, `/taller/domicilios` |
| RF-011 | Calendario y asignación de fechas por prioridad | Técnico | Alta | 2 | `/taller/calendario` |
| RF-012 | Chat por cliente | Cliente, Técnico | Media | 2 | `/cliente/chat`, `/taller/chat` |
| RF-013 | Noticias y promociones | Técnico, Cliente | Media | 3 | `/taller/noticias`, `/cliente/inicio` |
| RF-014 | Tienda de repuestos (enlaces por marca) | Cliente, Técnico | Media | 3 | `/cliente/tienda` |
| RF-015 | Reseñas de satisfacción | Cliente, Técnico | Media | 3 | detalle de reparación, `/taller/resenas` |
| RF-016 | Inventario de materiales, compras y gastos por proyecto | Técnico | Alta | 2 | `/taller/materiales` |
| RF-017 | Estadísticas del técnico | Técnico | Media | 3 | `/taller/estadisticas` |
| RF-018 | Pagos y abonos | Técnico, Cliente | Media | 3 | detalle de reparación |
| RF-019 | Notificaciones (en la app, correo, Telegram, `wa.me`) | Todos | Media | 3 | `/cliente/notificaciones`, `/taller/notificaciones` |
| RF-020 | Aviso de protección de datos y consentimiento | Todos | Alta | 1 | `/registro`, `/privacidad` |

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
| 019 | Notificación en la aplicación ante cada cambio relevante (estado, cotización, domicilio, mensaje). Correo opcional. Bot de Telegram opcional. Botón "Avisar por WhatsApp" con `wa.me`. Preferencias por canal |
| 020 | Casilla obligatoria de aceptación del tratamiento de datos personales en el registro y página de política de privacidad |

## Requerimientos no funcionales (resumen)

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
