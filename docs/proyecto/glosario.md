# Glosario — RepairSystem

## Términos del dominio

**Taller**
Negocio independiente de reparación. En la versión inicial hay un único taller, a cargo de un técnico.

**Técnico**
Persona que diagnostica y repara los dispositivos. Se registra con un certificado que verifica el equipo del proyecto.

**Cliente**
Persona que lleva dispositivos a reparar. Puede tener varios dispositivos.

**Dispositivo**
Equipo electrónico del cliente (celular, portátil, consola, televisor, tablet…). Tiene tipo, marca, modelo y, opcionalmente, serial.

**Orden de reparación**
Registro de una reparación de un dispositivo, desde que ingresa hasta que se entrega. Es la entidad central. Un dispositivo puede tener varias órdenes en el tiempo.

**Estado de la orden**
`RECIBIDO` → `EN_DIAGNOSTICO` → `ESPERANDO_APROBACION` → `EN_REPARACION` → `REPARADO` → `ENTREGADO`. Puede pasar a `CANCELADO` antes de la entrega.

**Grupo de estado**
Agrupación para listados y estadísticas: *No iniciada* (`RECIBIDO`), *En proceso* (`EN_DIAGNOSTICO`, `ESPERANDO_APROBACION`, `EN_REPARACION`), *Terminada* (`REPARADO`, `ENTREGADO`), *Cancelada*.

**Prioridad**
`BAJA`, `NORMAL`, `ALTA` o `URGENTE`. Ordena las entregas en el calendario del técnico.

**Servicio (catálogo)**
Plantilla de reparación o mantenimiento que define el técnico: tipo de dispositivo, marca, problema, horas estimadas y materiales necesarios. Sirve de base para cotizar.

**Cotización**
Estimación de precio y plazo para reparar un dispositivo. La solicita el cliente y debe **aprobarla** antes de que empiece la reparación.

**Tarifa por hora**
Valor de la mano de obra del técnico por hora de trabajo. Se configura en el taller.

**Horas por día**
Cantidad de horas que el técnico planea dedicar al trabajo cada día. Con las horas estimadas de una reparación permite calcular cuántos días toma.

**Margen de ganancia**
Porcentaje que se suma al costo (materiales + mano de obra) para obtener el precio final. Configurable (valor inicial razonable: 20 %).

**Material**
Insumo o repuesto del inventario del técnico (pantallas, baterías, pasta térmica…). Tiene stock, stock mínimo y costo.

**Alerta de stock**
Aviso en el panel cuando un material llega o baja de su stock mínimo.

**Servicio a domicilio**
Recogida del dispositivo en casa del cliente y entrega posterior, realizadas por una empresa de mensajería. Estados: `PENDIENTE`, `CONFIRMADA`, `RECOGIDA` (o `ENTREGADA`), `CANCELADA`.

**Enlace wa.me**
Enlace de WhatsApp con un mensaje ya escrito. Al abrirlo, WhatsApp muestra el chat con el mensaje listo para enviar. No requiere la API oficial.

**Tienda**
Lista de enlaces a páginas externas certificadas donde se compran repuestos, organizada por marca, modelo y categoría. No procesa compras.

**Reseña**
Calificación (1 a 5) y comentario del cliente sobre una reparación. Solo se permite después de la entrega y una vez por reparación.

**Garantía**
Periodo (en días) durante el cual el técnico responde por la reparación entregada.

**Código de seguimiento**
Código único de cada orden que permite consultar su estado sin iniciar sesión.

**Abono**
Pago parcial de una orden. Una orden puede pagarse en varios abonos.

**Certificado del técnico**
Documento (PDF o imagen) que el técnico sube al registrarse. Lo revisa un administrador, que lo aprueba o rechaza.

**Noticia / promoción**
Publicación del técnico (por ejemplo, un descuento en un repuesto) que se muestra en la página principal de los clientes.

## Términos del sistema

**API REST** — Interfaz HTTP por la que el frontend consulta y modifica los datos del backend.

**JWT** — Token firmado que el backend entrega al iniciar sesión y el frontend envía en cada petición. Incluye el rol del usuario.

**Rol** — `CLIENTE`, `TECNICO` o `ADMIN`. Determina qué rutas y datos ve cada usuario.

**Mock** — Dato de prueba que simula la respuesta de la API mientras el backend no está listo. Respeta el contrato.

**Contrato de la API** — Lista de rutas, entradas y salidas acordadas entre frontend y backend (ver `architecture/contrato-api.md`).

**Token de diseño** — Valor del sistema de diseño (color, tamaño, espacio) definido una sola vez en `tailwind.config.ts`.

**Monorepo** — Un solo repositorio con el frontend (`apps/web`) y el backend (`apps/api`).

**Pull Request (PR)** — Solicitud para fusionar una rama en `develop`; pasa revisión y pruebas automáticas.
