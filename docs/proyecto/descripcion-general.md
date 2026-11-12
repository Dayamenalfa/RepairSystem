# Descripción General del Proyecto — RepairSystem

| Campo | Detalle |
|-------|---------|
| **Nombre del sistema** | RepairSystem |
| **Institución** | Universidad Popular del Cesar |
| **Programa** | Ingeniería de Sistemas |
| **Asignatura** | Programación Web |
| **Autores** | Miguel Castilla · Javier Fernandez · Dayanna Mendoza |
| **Fecha** | Noviembre 2026 |
| **Versión del documento** | 0.2 |

---

## Resumen

RepairSystem es una aplicación web para un taller independiente de reparación de dispositivos electrónicos. Conecta a dos tipos de usuarios con un solo inicio de sesión: el **cliente**, que sigue sus reparaciones, cotiza, solicita recogida y entrega a domicilio y se comunica con el técnico; y el **técnico**, que gestiona dispositivos, calendario, materiales, gastos y estadísticas de su negocio.

**Palabras clave:** reparaciones, taller, seguimiento, cotización, calendario, inventario, Valledupar.

---

## 1. Introducción

Muchos talleres pequeños llevan el control de sus clientes, equipos, pagos y repuestos en cuadernos, mensajes de WhatsApp y hojas de cálculo separadas. El cliente no sabe en qué estado está su equipo y el técnico no tiene una visión clara de su carga de trabajo, de sus gastos ni de lo que le queda en inventario.

RepairSystem centraliza esa información. Este documento describe el problema, los objetivos, el alcance y los actores. Los requisitos detallados están en `docs/requirements/`.

## 2. Planteamiento del problema

| # | Problema | Consecuencia |
|---|----------|--------------|
| 2.1 | El cliente no puede consultar el estado de su reparación sin llamar o escribir | Llamadas repetidas, desconfianza |
| 2.2 | La cotización se hace de memoria o por mensajes | Precios inconsistentes, pérdida de ganancia |
| 2.3 | No hay agenda: las fechas de entrega se prometen sin revisar la carga real | Retrasos e incumplimientos |
| 2.4 | Los materiales no se registran por reparación | No se sabe cuánto cuesta realmente cada trabajo ni qué se está agotando |
| 2.5 | Recoger y entregar equipos a domicilio se coordina manualmente | Errores de dirección, falta de trazabilidad |
| 2.6 | No hay retroalimentación sistemática del cliente | El técnico no mide su calidad de servicio |

## 3. Justificación

- **Para el cliente:** transparencia y comodidad (seguimiento en línea, cotización inmediata, servicio a domicilio).
- **Para el técnico:** orden operativo, control de costos y decisiones basadas en datos (estadísticas, alertas de inventario).
- **Académica:** aplica arquitectura cliente-servidor, API REST, autenticación con JWT, roles, formularios validados, manejo de estado del servidor y diseño responsivo.

## 4. Objetivos

### 4.1 General
Desarrollar una aplicación web que permita a un taller independiente gestionar sus reparaciones, agenda, materiales y comunicación con los clientes, y a los clientes hacer seguimiento y solicitar servicios en línea.

### 4.2 Específicos
1. Implementar autenticación con un único login y acceso diferenciado por rol (cliente, técnico, administrador).
2. Permitir al técnico registrar dispositivos, órdenes de reparación, materiales y gastos por proyecto.
3. Calcular cotizaciones a partir de precios de materiales, horas estimadas y un margen de ganancia configurable.
4. Asignar automáticamente fechas de entrega según la disponibilidad del calendario del técnico.
5. Facilitar la solicitud de recogida y entrega a domicilio mediante un mensaje de WhatsApp prellenado.
6. Ofrecer comunicación por chat entre técnico y cliente.
7. Mostrar estadísticas de carga de trabajo, proyectos, satisfacción e inventario.
8. Exponer la funcionalidad mediante una API REST documentada.

## 5. Alcance

### 5.1 Incluido (MVP, 2,5 semanas)
- Un **solo taller / técnico** activo (el modelo de datos ya contempla `tecnico_id` para crecer a varios).
- Los 20 requerimientos funcionales listados en [requirements/README.md](../requirements/README.md), priorizados por fases.
- Interfaz en español para escritorio y móvil.

### 5.2 Fuera del alcance
- Varios talleres o marketplace de técnicos.
- Pasarela de pagos en línea (los pagos se registran manualmente).
- Compra de repuestos dentro del sistema (la tienda es una lista de enlaces externos).
- Mensajes automáticos por la API oficial de WhatsApp (tiene costo; se usa enlace `wa.me`).
- Aplicación móvil nativa.

## 6. Actores

| Actor | Tipo | Descripción |
|-------|------|-------------|
| **Cliente** | Principal | Persona que lleva dispositivos a reparar. Puede tener varios dispositivos y varias reparaciones |
| **Técnico** | Principal | Dueño del taller. Gestiona reparaciones, agenda, materiales, noticias y estadísticas. Debe subir un certificado al registrarse |
| **Administrador** | Secundario | Integrante del equipo del proyecto. Verifica los certificados de los técnicos |
| **Mensajería externa** | Externo | Empresa de mensajería (Servientrega o Servi Flash, por confirmar). Recibe la solicitud por WhatsApp; no accede al sistema |
| **Sistema** | Secundario | Calcula cotizaciones, asigna fechas, genera alertas y notificaciones |

## 7. Plan de trabajo (2,5 semanas)

| Periodo | Frontend | Backend / Documentación |
|---------|----------|-------------------------|
| Semana 1 | Kit UI, layout, login y registro, área del cliente con datos de prueba | Documentación de requisitos, modelo de datos, contrato de la API |
| Semana 2 | Área del técnico (órdenes, calendario, materiales, chat), cotización y domicilio | Autenticación, órdenes, cotización, calendario |
| Mitad de la semana 3 | Estadísticas, reseñas, noticias, tienda, pulido | Integración front-back, pruebas, despliegue |

Estrategia: el **frontend se construye primero contra datos de prueba (mocks)** que respetan el [contrato de la API](../architecture/contrato-api.md); luego se conecta al backend real cambiando una variable de entorno.

## 8. Resultados esperados
1. Aplicación web funcional con las dos áreas (cliente y técnico) y la verificación de técnicos.
2. API REST en Spring Boot con PostgreSQL, documentada.
3. Documentación completa del proyecto en este repositorio.
4. Aplicación desplegada en internet.
