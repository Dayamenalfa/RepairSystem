# RNF-001 — Requisitos No Funcionales

| Campo | Detalle |
|-------|---------|
| **ID** | RNF-001 a RNF-008 |
| **Alcance** | Todo el sistema (API y frontend) |
| **Estado** | Los de backend están implementados; los de frontend se verifican en las revisiones y en la integración |

Cada requisito indica **cómo se cumple** y **cómo se comprueba**.

---

## RNF-001 — Seguridad

| Criterio | Cómo se cumple | Cómo se comprueba |
|---|---|---|
| Todos los endpoints exigen JWT, salvo login, registro, recuperación de contraseña, seguimiento público, fotos y `/api/health` | `SecurityConfig` deja públicas solo esas rutas; el resto exige autenticación (`401`) | Revisión de `SecurityConfig` y prueba manual con la guía de `BACKEND_STANDARDS.md` (sección 7) |
| Contraseñas cifradas | BCrypt; nunca se devuelven | Revisión de `AuthService` y de los DTO; el hash se verifica en las pruebas de recuperación |
| Autorización por rol | Cada ruta declara su rol en `SecurityConfig` (`403` si no corresponde); los servicios además comprueban que el dato sea del usuario (`404` en lo ajeno) | Revisión de `SecurityConfig` y prueba manual con un usuario de cada rol (usuarios de prueba del perfil `dev`) |
| Cuenta activa en cada petición | `JwtAuthenticationFilter` consulta el estado del usuario (D-16) | Prueba manual: desactivar un usuario y repetir una petición con su token |
| Fuerza bruta en el login | Bloqueo de 30 minutos tras 5 contraseñas incorrectas; límite de 30 peticiones por minuto por IP en `/api/auth/**` (D-42) | `LimitadorPeticionesTest`; el bloqueo por intentos se prueba manualmente (el servicio de login aún no tiene prueba automática) |
| Enumeración de cuentas | Mismo mensaje y mismo tiempo de respuesta si el correo no existe (D-39, D-45); recuperación de contraseña con respuesta fija | `RecuperacionServiceTest` (recuperación) y revisión de `AuthService` (login) |
| Rastreo de códigos de seguimiento | Límite de 60 consultas por minuto por IP; códigos aleatorios de 10 caracteres | `LimitadorPeticionesTest` |
| Entrada validada | Validación en cada DTO (`400` con lista de detalles); enlaces solo `http://` o `https://` (D-30) | Pruebas de DTO (`presentation/dto`) |
| Archivos validados | Tipo real (firma del archivo), tamaño (certificados 5 MB, fotos 8 MB) y cantidad (12 fotos por orden); nombres aleatorios; sin salir de la carpeta (`AlmacenDisco`) | `FileStorageServiceTest`, `AlmacenDiscoTest` |
| Secretos fuera del repositorio | Todo por variables de entorno en producción; `JWT_SECRET` de 32 caracteres o más | `.env.example`, `application-prod.properties`, [DEPLOY.md](../standards/DEPLOY.md) |
| Errores sin detalles internos | `GlobalExceptionHandler` entrega el formato único sin trazas | Revisión de `GlobalExceptionHandler` y de los manejadores de `SecurityConfig` |

**Limitación aceptada:** tras cambiar la contraseña, las sesiones ya abiertas valen hasta 8 horas (D-46).

---

## RNF-002 — Rendimiento

| Criterio | Cómo se cumple |
|---|---|
| Consultas < 500 ms con 1.000 registros | Índices en las claves de búsqueda (migraciones de Flyway) y consultas con filtros en base de datos |
| Paginación obligatoria en listas que pueden crecer | `page` desde 0 y `size` por defecto 20, máximo 100 (`PageResponse`). Las listas cortas (noticias, tienda, dispositivos, proveedores) devuelven arreglos (D-31) |
| Memoria limitada en el alojamiento gratuito | Imagen Docker con `-XX:MaxRAMPercentage=70` y recolector serial; 5 conexiones a la base de datos |

---

## RNF-003 — Usabilidad

- Interfaz en español y responsiva (móvil y escritorio).
- Toda lista tiene estados de **carga** (skeleton), **vacío** (`EmptyState`) y **error**.
- Los mensajes de error de la API están en español y se muestran tal cual al usuario.
- Fechas y dinero los formatea el frontend (COP, sin símbolo en la API).

---

## RNF-004 — Accesibilidad

- Contraste mínimo AA.
- Foco visible en todos los controles.
- Etiquetas (`label`) en todos los campos de formularios.
- El estado nunca se comunica solo con color: siempre con texto o ícono.

---

## RNF-005 — Consistencia de la API

| Criterio | Detalle |
|---|---|
| Formato de error único | `{ status, error, message, details, timestamp, path }` (también en `401`, `403`, `404` y `429`) |
| Códigos HTTP | `200`, `201`, `204`, `400`, `401`, `403`, `404`, `409`, `429`, `500` con el significado de la tabla del [contrato](../architecture/contrato-api.md) |
| Fechas | ISO 8601 con zona horaria; solo fecha: `AAAA-MM-DD` |
| Dinero | Número en pesos colombianos, sin símbolo |
| Nombres | JSON en `camelCase`; enumeraciones en `MAYÚSCULAS_CON_GUION_BAJO` |

---

## RNF-006 — Mantenibilidad

- Un pull request por tarea, commits convencionales (commitlint) y revisión antes de fusionar ([GIT.md](../standards/GIT.md)).
- CI en verde: lint, tipos, compilación y pruebas del frontend; `./mvnw verify` y construcción de la imagen Docker en la API.
- Capas simples en el backend (D-15) y una guía para agregar módulos ([BACKEND_STANDARDS.md](../standards/BACKEND_STANDARDS.md)).
- El esquema solo cambia con migraciones nuevas de Flyway; nunca se edita una ya fusionada (D-17).
- Documentación actualizada en el mismo pull request que cambia el comportamiento.
- Pruebas unitarias de las reglas de negocio con Mockito y pruebas con PostgreSQL real (arranque de la aplicación, migraciones y almacenamiento en base de datos).

---

## RNF-007 — Portabilidad

- Configuración por variables de entorno y perfiles `dev` y `prod`.
- PostgreSQL local con Docker (`npm run db:up`).
- API empaquetada en una imagen Docker (`apps/api/Dockerfile`) y plano de despliegue para Render (`render.yaml`).
- Los archivos pueden guardarse en disco o en la base de datos según `app.storage.type` (D-43).
- Guía de puesta en línea gratuita: [DEPLOY.md](../standards/DEPLOY.md).

---

## RNF-008 — Privacidad

- Los datos personales solo los ven su dueño y el técnico.
- La consulta pública de seguimiento no incluye nombre, documento, teléfono, correo ni costos.
- Consentimiento de tratamiento de datos obligatorio al registrarse (RF-020).
- Los códigos de recuperación se guardan cifrados y no se escriben en los registros del servidor en producción.
- Las respuestas ajenas devuelven `404` y no `403`, para no confirmar que el dato existe (D-34).
