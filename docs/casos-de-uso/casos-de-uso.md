# Casos de uso — RepairSystem

Resumen de lo que puede hacer cada actor y detalle de los casos más importantes. Cada caso apunta al requerimiento (RF) donde están sus criterios de aceptación, reglas y endpoints.

## 1. Actores

| Actor | Descripción |
|---|---|
| **Visitante** | Persona sin sesión iniciada. Puede registrarse, iniciar sesión, recuperar su contraseña y consultar un código de seguimiento |
| **Cliente** | Dueño de uno o varios dispositivos. Pide cotizaciones, sigue sus reparaciones y habla con el taller |
| **Técnico** | Dueño del taller. Recibe equipos, repara, cotiza, controla inventario y ve estadísticas. Debe estar aprobado |
| **Administrador** | Equipo del proyecto. Verifica los certificados de los técnicos (D-03) |
| **Mensajería local** | Actor externo: recibe por WhatsApp las solicitudes de domicilio (D-07). No usa el sistema |
| **Servicio de correo (Brevo)** | Actor externo: entrega el código de recuperación de contraseña |

## 2. Lista de casos de uso

### Visitante (sin cuenta)

| ID | Caso de uso | Requerimientos |
|---|---|---|
| CU-01 | Registrarse como cliente | RF-002, RF-020 |
| CU-02 | Registrarse como técnico y adjuntar certificado | RF-003, RF-020 |
| CU-03 | Consultar el estado de un equipo con el código de seguimiento | RF-007 |
| CU-04 | Recuperar la contraseña | RF-004 |
| CU-05 | Iniciar sesión | RF-001 |

### Cliente

| ID | Caso de uso | Requerimientos |
|---|---|---|
| CU-06 | Administrar mis dispositivos | RF-005 |
| CU-07 | Pedir una cotización | RF-009 |
| CU-08 | Aprobar o rechazar una cotización | RF-009 |
| CU-09 | Ver mis reparaciones y su línea de tiempo | RF-007 |
| CU-10 | Aprobar o rechazar un costo extra de una reparación | RF-006 |
| CU-11 | Consultar pagos y saldo de una reparación | RF-018 |
| CU-12 | Solicitar recogida o entrega a domicilio y cancelarla | RF-010 |
| CU-13 | Chatear con el taller | RF-012 |
| CU-14 | Dejar una reseña de una reparación entregada | RF-015 |
| CU-15 | Ver noticias del taller (las nuevas se resaltan y se marcan como vistas) | RF-013 |
| CU-16 | Buscar repuestos en la tienda | RF-014 |
| CU-17 | Ver notificaciones y elegir canales | RF-019 |

### Técnico

| ID | Caso de uso | Requerimientos |
|---|---|---|
| CU-18 | Configurar el taller (tarifa, margen, horario, contactos) | RF-008 |
| CU-19 | Administrar el catálogo de servicios | RF-008 |
| CU-20 | Revisar y ajustar cotizaciones pendientes | RF-009 |
| CU-21 | Registrar la recepción de un equipo | RF-006 |
| CU-22 | Cambiar el estado de una reparación y registrar el diagnóstico | RF-006 |
| CU-23 | Subir fotos de la reparación | RF-006 |
| CU-24 | Fijar prioridad, horas y mano de obra | RF-006, RF-011 |
| CU-25 | Ver el calendario de entregas | RF-011 |
| CU-26 | Registrar abonos | RF-018 |
| CU-27 | Administrar inventario, compras y proveedores | RF-016 |
| CU-28 | Registrar materiales usados en una reparación | RF-016 |
| CU-29 | Gestionar solicitudes de domicilio | RF-010 |
| CU-30 | Chatear con los clientes | RF-012 |
| CU-31 | Publicar noticias y promociones eligiendo su tipo | RF-013 |
| CU-32 | Administrar enlaces de la tienda | RF-014 |
| CU-33 | Ver reseñas y satisfacción | RF-015, RF-017 |
| CU-34 | Consultar estadísticas del taller | RF-017 |
| CU-35 | Ver notificaciones y elegir canales | RF-019 |

### Administrador

| ID | Caso de uso | Requerimientos |
|---|---|---|
| CU-36 | Revisar certificados y aprobar o rechazar técnicos | RF-003 |

## 3. Diagramas por actor

Los diagramas se ven directamente en GitHub (Mermaid).

### Visitante y administrador

```mermaid
flowchart LR
    V([Visitante]) --- CU01(CU-01 Registrarse como cliente)
    V --- CU02(CU-02 Registrarse como técnico)
    V --- CU03(CU-03 Consultar código de seguimiento)
    V --- CU04(CU-04 Recuperar contraseña)
    V --- CU05(CU-05 Iniciar sesión)
    CU04 -. usa .-> MAIL([Servicio de correo])
    A([Administrador]) --- CU36(CU-36 Aprobar o rechazar técnicos)
    CU02 -. espera .-> CU36
```

### Cliente

```mermaid
flowchart LR
    C([Cliente]) --- CU06(CU-06 Mis dispositivos)
    C --- CU07(CU-07 Pedir cotización)
    C --- CU08(CU-08 Aprobar o rechazar cotización)
    C --- CU09(CU-09 Mis reparaciones)
    C --- CU10(CU-10 Aprobar costo extra)
    C --- CU11(CU-11 Pagos y saldo)
    C --- CU12(CU-12 Domicilio)
    C --- CU13(CU-13 Chat)
    C --- CU14(CU-14 Reseña)
    C --- CU15(CU-15 Noticias)
    C --- CU16(CU-16 Tienda)
    C --- CU17(CU-17 Notificaciones)
    CU07 -. incluye .-> CU06
    CU08 -. crea .-> CU09
    CU12 -. envía .-> WA([Mensajería por WhatsApp])
```

### Técnico

```mermaid
flowchart LR
    T([Técnico]) --- CU18(CU-18 Configurar taller)
    T --- CU19(CU-19 Catálogo de servicios)
    T --- CU20(CU-20 Ajustar cotizaciones)
    T --- CU21(CU-21 Registrar recepción)
    T --- CU22(CU-22 Cambiar estado y diagnosticar)
    T --- CU23(CU-23 Subir fotos)
    T --- CU24(CU-24 Prioridad, horas y mano de obra)
    T --- CU25(CU-25 Calendario)
    T --- CU26(CU-26 Registrar abonos)
    T --- CU27(CU-27 Inventario y compras)
    T --- CU28(CU-28 Materiales usados)
    T --- CU29(CU-29 Domicilios)
    T --- CU30(CU-30 Chat)
    T --- CU31(CU-31 Noticias)
    T --- CU32(CU-32 Enlaces de tienda)
    T --- CU33(CU-33 Reseñas)
    T --- CU34(CU-34 Estadísticas)
    T --- CU35(CU-35 Notificaciones)
    CU22 -. extiende .-> CU10
    CU21 -. incluye .-> CU23
    CU24 -. recalcula .-> CU25
    CU28 -. alerta .-> CU27
```

## 4. Casos de uso detallados

### CU-07 / CU-08 — Cotizar y aprobar (RF-009)

| Campo | Detalle |
|---|---|
| **Actor principal** | Cliente |
| **Actores secundarios** | Técnico |
| **Precondiciones** | El cliente tiene sesión iniciada y el taller tiene un técnico aprobado |
| **Disparador** | El cliente abre «Cotizar» |
| **Postcondición** | Existe una cotización aprobada y una orden de reparación en `RECIBIDO` con su código de seguimiento |

**Flujo principal**
1. El cliente elige uno de sus dispositivos (o escribe tipo, marca y modelo) y el problema.
2. El sistema busca un servicio del catálogo que coincida y calcula el precio `(materiales + horas × tarifa) × (1 + margen)` y la fecha estimada de entrega.
3. El sistema muestra la cotización `COTIZADA`, con su desglose y vigencia de 7 días.
4. El cliente aprueba.
5. El sistema crea la orden con el precio aprobado, genera el código de seguimiento, recalcula la agenda y avisa al técnico.

**Flujos alternos**
- **2a.** No hay servicio que coincida o la tarifa es 0: la cotización queda `PENDIENTE_REVISION` y el técnico la ajusta (CU-20); el cliente recibe la cotización lista y continúa en el paso 3.
- **4a.** El cliente rechaza: la cotización pasa a `RECHAZADA` y termina.
- **4b.** Pasaron más de 7 días: la cotización está `VENCIDA`, no se puede aprobar (`409`); el técnico puede volver a cotizarla.

### CU-21 a CU-22 — Recibir y reparar un equipo (RF-006)

| Campo | Detalle |
|---|---|
| **Actor principal** | Técnico |
| **Actores secundarios** | Cliente |
| **Precondiciones** | El técnico está aprobado; el cliente y su dispositivo existen |
| **Postcondición** | La orden llega a `ENTREGADO` (o `CANCELADO`) con su línea de tiempo completa |

**Flujo principal**
1. El técnico busca al cliente, elige su dispositivo y escribe la falla, prioridad, horas y garantía.
2. El sistema crea la orden en `RECIBIDO`, genera el código de seguimiento, avisa al cliente y recalcula la agenda.
3. El técnico sube las fotos de recepción (CU-23).
4. El técnico pasa la orden por `EN_DIAGNOSTICO`, `EN_REPARACION` y `REPARADO`, registrando diagnóstico y notas.
5. En cada cambio el sistema guarda la línea de tiempo y avisa al cliente.
6. El técnico entrega el equipo: la orden pasa a `ENTREGADO` y el cliente puede dejar su reseña (CU-14).

**Flujos alternos**
- **4a. Costo extra:** el técnico ajusta horas y mano de obra (CU-24) y pasa la orden a `ESPERANDO_APROBACION`; el cliente aprueba (continúa en `EN_REPARACION`) o rechaza (la orden queda `CANCELADO`) (CU-10).
- **4b.** Una transición no permitida responde `409`.
- **Cualquier paso antes de `ENTREGADO`:** el técnico puede cancelar.

### CU-12 / CU-29 — Domicilio (RF-010)

| Campo | Detalle |
|---|---|
| **Actor principal** | Cliente |
| **Actores secundarios** | Técnico, mensajería local |
| **Precondiciones** | Para una entrega, la orden del cliente está `REPARADO`; para una recogida con orden, está `RECIBIDO` |
| **Postcondición** | La solicitud llega a `RECOGIDA` o `ENTREGADA`, o queda `CANCELADA` |

**Flujo principal**
1. El cliente indica tipo, dirección, referencias, horario y fecha preferida.
2. El sistema guarda la solicitud `PENDIENTE`, avisa al técnico y entrega el enlace de WhatsApp con todos los datos.
3. El cliente abre el enlace y envía el mensaje a la mensajería.
4. El técnico confirma la solicitud y luego la marca como recogida o entregada; el cliente recibe un aviso en cada paso.

**Flujos alternos**
- **2a.** Ya hay una solicitud activa del mismo tipo para la orden, o la orden no está en el estado correcto: `409`.
- **4a.** El cliente cancela (con motivo) mientras esté `PENDIENTE` o `CONFIRMADA`.

### CU-04 — Recuperar la contraseña (RF-004)

| Campo | Detalle |
|---|---|
| **Actor principal** | Visitante con cuenta |
| **Actores secundarios** | Servicio de correo |
| **Postcondición** | La contraseña cambió y la persona puede iniciar sesión con la nueva |

**Flujo principal**
1. La persona escribe su correo; el sistema responde siempre lo mismo y, si la cuenta está activa, envía un código de 6 dígitos (vigencia de 15 minutos).
2. La persona escribe el código; el sistema lo valida y entrega un permiso temporal de 10 minutos.
3. La persona escribe la contraseña nueva; el sistema la guarda, marca el código como usado y avisa por correo.
4. El frontend la lleva a iniciar sesión.

**Flujos alternos**
- **2a.** Código incorrecto, vencido o usado: `400` con el mismo mensaje; tras 5 errores hay que pedir otro código.
- **1a.** Se pide otro código antes de un minuto: misma respuesta, pero no sale otro correo.

### CU-36 — Verificar a un técnico (RF-003)

| Campo | Detalle |
|---|---|
| **Actor principal** | Administrador |
| **Precondiciones** | Hay un técnico con verificación `PENDIENTE` |
| **Postcondición** | El técnico queda `APROBADO` (puede entrar) o `RECHAZADO` (con motivo) |

**Flujo principal**
1. El administrador abre `/admin/tecnicos` y filtra los pendientes.
2. Descarga y revisa el certificado.
3. Aprueba; el sistema activa la cuenta y registra quién decidió y cuándo.

**Flujos alternos**
- **3a.** Rechaza: debe escribir el motivo; la cuenta pasa a `RECHAZADO`.

## 5. Trazabilidad

La relación completa entre requerimientos, roles y pantallas está en la [matriz de requerimientos](../requirements/README.md). Cada RF tiene su archivo `RF-XXX-*.md` con criterios de aceptación y endpoints.
