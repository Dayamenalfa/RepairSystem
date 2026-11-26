# RF-020 — Aviso de Protección de Datos y Consentimiento

| Campo | Detalle |
|---|---|
| **ID** | RF-020 |
| **Módulo** | Protección de datos |
| **Prioridad** | Alta |
| **Fase** | 1 |
| **Estado** | Backend implementado y probado. El frontend usa datos de prueba (mocks) hasta la integración |
| **Depende de** | — |
| **Relacionado con** | RF-002, RF-003, RNF-008 |
| **Pantallas del frontend** | `/registro`, `/registro-tecnico`, `/privacidad` |

---

## 1. Descripción

Antes de crear una cuenta, la persona debe **aceptar el tratamiento de sus datos personales**. El sistema guarda que lo aceptó y cuándo, y publica una página con la política de privacidad. Los datos personales solo los ven su dueño y el técnico, y la consulta pública de seguimiento nunca los muestra.

---

## 2. Actores

| Actor | Rol |
|---|---|
| Persona que se registra | Lee y acepta el aviso |
| Sistema (RepairSystem) | Exige el consentimiento y lo registra |

---

## 3. Criterios de Aceptación

### CA-020-1: Casilla obligatoria
1. Los formularios de registro (cliente y técnico) deben incluir una casilla de aceptación del tratamiento de datos, con enlace a `/privacidad`.

### CA-020-2: Validación en el servidor
2. Si `aceptaTratamientoDatos` no es `true`, el sistema debe responder `400` y no crear la cuenta.

### CA-020-3: Constancia
3. El sistema debe guardar en la cuenta que fue aceptado y la fecha y hora de la aceptación.

### CA-020-4: Política de privacidad
4. El frontend debe publicar la página `/privacidad`, sin necesidad de iniciar sesión, con qué datos se recogen, para qué y a quién se muestran.

### CA-020-5: Alcance de la información
5. Un cliente solo debe ver sus propios dispositivos, órdenes, cotizaciones, domicilios y conversación.
6. La consulta pública por código no debe mostrar datos personales.

---

## 4. Flujo del proceso

```
[Persona]  Abre /registro → lee el aviso → marca la casilla
           │
[Sistema]  ¿aceptaTratamientoDatos = true? ── no → 400 "Debes aceptar el tratamiento de datos personales"
           │ sí → crea la cuenta con aceptaTratamientoDatos = true y fechaAceptacion = ahora
```

---

## 5. Reglas de negocio

- La política de privacidad es una página del frontend; el backend solo exige y registra el consentimiento.
- Las contraseñas se guardan cifradas (BCrypt) y nunca se devuelven.
- Las fotos de las órdenes son de equipos, no de personas; sus nombres son aleatorios (D-41).

---

## 6. Modelo de datos

```
Usuario
├── aceptaTratamientoDatos  BOOLEAN  NOT NULL
└── fechaAceptacion         TIMESTAMPTZ
```

---

## 7. Endpoints API REST

| Método | Ruta | Descripción | Código | Autenticación |
|---|---|---|---|---|
| `POST` | `/api/auth/registro-cliente` | Exige `aceptaTratamientoDatos: true` | 201 | No requerida |
| `POST` | `/api/auth/registro-tecnico` | Exige `aceptaTratamientoDatos: true` | 201 | No requerida |

Cuerpos y respuestas detallados: [contrato de la API](../architecture/contrato-api.md).

---

## 8. Clases del backend

El backend usa capas simples (D-15), sin CQRS: el controlador recibe la petición, el servicio aplica las reglas y el repositorio guarda.

| Capa | Clases |
|---|---|
| Presentación | `AuthDtos` (`@AssertTrue` en los dos registros) |
| Servicio | `AuthService` |
| Dominio | `Usuario` |
