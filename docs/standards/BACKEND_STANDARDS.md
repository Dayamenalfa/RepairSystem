# RepairSystem — Estándares del Backend

> Documento normativo del backend (Spring Boot, Java 25, Maven, PostgreSQL).

## 1. Estructura de paquetes (`apps/api/src/main/java/com/repairsystem/api`)

```
presentation/        Controladores REST, DTOs (records) y manejo de errores
  ├── config/        Configuración web (CORS)
  ├── dto/           Peticiones y respuestas. Nombres de campos = contrato de la API
  └── error/         ApiException y GlobalExceptionHandler (formato único de error)
service/             Lógica de negocio y transacciones (@Transactional)
repository/          Interfaces Spring Data JPA
domain/              Entidades JPA y enumeraciones
security/            JWT, filtro de autenticación y reglas de acceso por rol
config/              Carga de datos iniciales (DataSeeder)
```

Regla de dependencia: `presentation → service → repository → domain`. Un controlador nunca usa un repositorio directamente ni contiene lógica de negocio. (Se simplifica la arquitectura de iQFleet —sin CQRS ni Mediator— por el plazo del proyecto: decisión D-15.)

## 2. Base de datos y migraciones

- PostgreSQL 17 en local con `npm run db:up` (Docker). Los datos de conexión de desarrollo están en `application-dev.properties` y coinciden con `.env.example`.
- El esquema **lo crea Flyway** con los archivos `src/main/resources/db/migration/V<n>__descripcion.sql`. Hibernate solo **valida** que las entidades coincidan (`ddl-auto=validate`).
- **Nunca se edita una migración ya fusionada en `develop`.** Un cambio nuevo es un archivo nuevo (`V4__...sql`).
- Si dos personas crean la misma versión a la vez, la segunda renumera su archivo antes de fusionar.
- Si `modelo-datos.md` y el SQL difieren, **manda el SQL** (y se corrige el documento).
- Para reiniciar tu base local desde cero: `docker compose down -v` y luego `npm run db:up`.

| Migración | Contenido |
|---|---|
| `V1` | usuarios, clientes, técnicos, certificados, configuración del taller, códigos de recuperación |
| `V2` | dispositivos, proveedores, materiales, servicios, cotizaciones, órdenes, fotos, compras, pagos |
| `V3` | domicilios, chat, noticias, tienda, reseñas, notificaciones |
| `V4` | historial de estados de las órdenes (línea de tiempo) |
| `V5` | intentos fallidos del código de recuperación de contraseña |
| `V6` | tabla `archivo_almacenado` (fotos y certificados en producción) |
| `V7` | tipo de noticia (`noticia.tipo`) y tabla `noticia_vista` (noticias que cada usuario ya vio) |

## 3. Autenticación y roles

- Sesión **sin estado** con JWT (HS256, librería jjwt). El token incluye `sub` (correo), `userId` y `rol`, y dura `app.jwt.expiration-minutes` (por defecto 480 = 8 h).
- Contraseñas con BCrypt. Mínimo 8 caracteres, una mayúscula y un número (máx. 64).
- Cinco intentos fallidos bloquean la cuenta 30 minutos.
- En **cada petición** el filtro confirma que la cuenta siga `ACTIVO`; si el administrador desactiva a alguien, su token deja de servir.
- Reglas de acceso en `SecurityConfig`: rutas públicas (login, registros, recuperación, seguimiento), `/api/admin/**` solo `ADMIN`, todo lo demás requiere token. Para limitar por rol una ruta nueva se agrega una línea `requestMatchers(...).hasRole("TECNICO")` antes de `anyRequest()`.
- Un técnico queda `PENDIENTE` hasta que un administrador aprueba su certificado; mientras tanto no puede iniciar sesión.
- El usuario autenticado llega al controlador con `@AuthenticationPrincipal AuthenticatedUser usuario` (`id`, `email`, `rol`).

### Usuarios de prueba (solo perfil `dev`)

| Correo | Contraseña | Rol |
|---|---|---|
| `admin@demo.com` | `Demo1234` | ADMIN |
| `cliente@demo.com` | `Demo1234` | CLIENTE |
| `tecnico@demo.com` | `Demo1234` | TECNICO (aprobado) |

En producción el administrador sale de las variables `ADMIN_EMAIL` y `ADMIN_PASSWORD`.

## 4. Configuración por perfiles

| Archivo | Uso |
|---|---|
| `application.properties` | Valores comunes. Perfil por defecto: `dev` |
| `application-dev.properties` | Desarrollo local (base de datos Docker, secreto JWT de prueba, usuarios de prueba) |
| `application-prod.properties` | Producción: todo por variables de entorno |

Variables de producción: `SPRING_PROFILES_ACTIVE=prod`, `DATABASE_URL` (formato JDBC: `jdbc:postgresql://host:5432/base`), `DATABASE_USER`, `DATABASE_PASSWORD`, `JWT_SECRET` (mínimo 32 caracteres, aleatorio), `CORS_ORIGIN` (URL del frontend), `ADMIN_EMAIL`, `ADMIN_PASSWORD` (debe cumplir las reglas de contraseña o la API no arranca), `STORAGE_DIR` (solo desarrollo). Para que lleguen los correos de recuperación de contraseña: `BREVO_API_KEY` (llave de la API de una cuenta gratuita de Brevo) y `MAIL_FROM` (el remitente verificado en Brevo). Sin ellas la API funciona, pero los correos no salen.

**Nunca** se sube un secreto real al repositorio.

Propiedades propias de la aplicación (en `application.properties`):

| Propiedad | Valor por defecto | Qué hace |
|---|---|---|
| `app.storage.type` | `disk` (`db` en `prod`) | Dónde se guardan fotos y certificados: carpeta (`app.storage.dir`) o tabla `archivo_almacenado` |
| `app.rate-limit.auth-per-minute` | `30` | Máximo de `POST /api/auth/**` por IP y minuto (`0` = sin límite) |
| `app.rate-limit.tracking-per-minute` | `60` | Máximo de `GET /api/seguimiento/**` por IP y minuto (`0` = sin límite) |

### Almacenamiento de archivos

`FileStorageService` valida (tamaño, tipo y firma real del archivo) y entrega los bytes a un `AlmacenArchivos`. Hay dos: `AlmacenDisco` (desarrollo; no deja salir de la carpeta ni sobrescribir) y `AlmacenBaseDeDatos` (producción). `AlmacenConfig` elige uno según `app.storage.type`. Para usar otro sitio (por ejemplo un bucket) solo hay que implementar esa interfaz.

### Seguridad resumida

- Contraseñas con BCrypt; el login tarda igual exista o no el correo (D-45).
- Límite de peticiones por IP en `/api/auth/**` y `/api/seguimiento/**` (D-42). Detrás de un proxy usa la IP real gracias a `server.forward-headers-strategy=native`.
- Cada ruta exige su rol en `SecurityConfig`; lo no listado exige estar autenticado.
- Las respuestas de error nunca incluyen detalles internos (ver `GlobalExceptionHandler`).
- Despliegue: ver [DEPLOY.md](DEPLOY.md).

## 5. Dependencias de Maven que agrega esta base

Dentro de `<dependencies>` de `apps/api/pom.xml`, junto a las que ya existen:

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-security</artifactId>
</dependency>
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-data-jpa</artifactId>
</dependency>
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-flyway</artifactId>
</dependency>
<dependency>
    <groupId>org.flywaydb</groupId>
    <artifactId>flyway-database-postgresql</artifactId>
</dependency>
<dependency>
    <groupId>org.postgresql</groupId>
    <artifactId>postgresql</artifactId>
    <scope>runtime</scope>
</dependency>
<dependency>
    <groupId>io.jsonwebtoken</groupId>
    <artifactId>jjwt-api</artifactId>
    <version>0.13.0</version>
</dependency>
<dependency>
    <groupId>io.jsonwebtoken</groupId>
    <artifactId>jjwt-impl</artifactId>
    <version>0.13.0</version>
    <scope>runtime</scope>
</dependency>
<dependency>
    <groupId>io.jsonwebtoken</groupId>
    <artifactId>jjwt-jackson</artifactId>
    <version>0.13.0</version>
    <scope>runtime</scope>
</dependency>
```

## 6. Pruebas

- `./mvnw test` corre las pruebas unitarias (JWT, validaciones) y `ApiApplicationTests`, que arranca toda la aplicación y por eso **necesita la base de datos encendida** (`npm run db:up`). En GitHub Actions se levanta un PostgreSQL de servicio.
- Cada clase de `service/` debe tener pruebas. Las pruebas unitarias no deben depender de la base de datos.

## 7. Cómo probar la API a mano (Git Bash, con la API corriendo)

```bash
# 1. Iniciar sesión como administrador
curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"admin@demo.com","password":"Demo1234"}'

# 2. Copiar el valor de "token" y guardarlo
TOKEN="pega-aqui-el-token"

# 3. Ver el perfil
curl -s http://localhost:8080/api/auth/me -H "Authorization: Bearer $TOKEN"

# 4. Registrar un técnico con certificado (cualquier PDF real)
curl -s -X POST http://localhost:8080/api/auth/registro-tecnico \
  -F nombres=Luis -F apellidos=Mora -F documento=1065123456 -F email=luis@correo.com \
  -F telefono=3001112233 -F nombreTaller="Taller Luis" -F password=Clave1234 \
  -F aceptaTratamientoDatos=true -F certificado=@certificado.pdf

# 5. Listar técnicos pendientes y aprobar uno (cambia el 3 por el id que salga)
curl -s "http://localhost:8080/api/admin/tecnicos?verificacion=PENDIENTE" -H "Authorization: Bearer $TOKEN"
curl -s -X PATCH http://localhost:8080/api/admin/tecnicos/3/verificacion \
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"decision":"APROBADO"}'
```

### 7.1 Probar cotizaciones a mano (con los datos de ejemplo del perfil `dev`)

```bash
# 1. Iniciar sesión como cliente y guardar el token
curl -s -X POST http://localhost:8080/api/auth/login -H "Content-Type: application/json" \
  -d '{"email":"cliente@demo.com","password":"Demo1234"}'
TOKEN="pega-aqui-el-token"

# 2. Ver las opciones del formulario y pedir una cotización que sí está en el catálogo
curl -s http://localhost:8080/api/catalogo/opciones -H "Authorization: Bearer $TOKEN"
curl -s -X POST http://localhost:8080/api/cotizaciones -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"tipoDispositivo":"CELULAR","marca":"Samsung","modelo":"Galaxy A54","problema":"Cambio de pantalla"}'
# Resultado esperado: estado COTIZADA y total 288000 = (180000 + 2 h x 30000) x 1,20

# 3. Aprobarla (cambia el 1 por el id que salió): crea la orden y devuelve ordenId y codigoSeguimiento
curl -s -X PATCH http://localhost:8080/api/cotizaciones/1/respuesta -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" -d '{"accion":"APROBAR"}'

# 4. Un problema que no está en el catálogo queda PENDIENTE_REVISION; el técnico (otro token) lo cotiza
curl -s -X PATCH http://localhost:8080/api/cotizaciones/2 -H "Authorization: Bearer $TOKEN_TECNICO" \
  -H "Content-Type: application/json" -d '{"horasEstimadas":3,"costoMateriales":50000}'
```

## 8. Agregar un módulo nuevo

1. Revisar el contrato (`docs/architecture/contrato-api.md`) y la tabla ya creada en las migraciones.
2. Entidad en `domain/`, repositorio en `repository/`, lógica en `service/`, DTOs y controlador en `presentation/`.
3. Regla de acceso por rol en `SecurityConfig`.
4. Errores con `ApiException` (el formato lo da `GlobalExceptionHandler`).
5. Pruebas, y si cambia el esquema, una migración nueva.
6. Pull Request con CI en verde.

## 9. Módulos del backend

| Módulo | Estado |
|---|---|
| Autenticación, roles y verificación de técnicos (RF-001 a RF-003) | Listo |
| Dispositivos (RF-005) y clientes para el técnico | Listo |
| Órdenes de reparación, fotos de recepción y seguimiento (RF-006, RF-007) | Listo, con aprobación del cliente, ajuste de costos y fotos (JPG/PNG, hasta 12 por orden) |
| Inventario de materiales, proveedores y uso por orden (RF-016) | Listo |
| Pagos y abonos (RF-018) | Listo |
| Recuperación de contraseña (RF-004) | Listo. Código de 6 dígitos por correo; en desarrollo el correo aparece en la consola |
| Configuración del taller y catálogo de servicios (RF-008) | Listo |
| Cotización con aprobación del cliente (RF-009) | Listo |
| Calendario y fecha de entrega por prioridad (RF-011) | Listo |
| Domicilios por WhatsApp (RF-010) | Listo |
| Reseñas (RF-015) | Listo |
| Noticias (RF-013), tienda por marca (RF-014) y notificaciones (RF-019) | Listo. Las notificaciones se entregan solo en la app |
| Chat (RF-012) y estadísticas (RF-017) | Listo. El chat consulta cada pocos segundos (sin WebSocket) |

Con `app.seed.demo-users=true` (perfil `dev`) se crean, además de los usuarios de prueba, 3 dispositivos y 4 órdenes de ejemplo para `cliente@demo.com` en distintos estados, 4 materiales (dos en alerta de stock) y abonos en dos órdenes. También la configuración del taller (tarifa 30.000 por hora, margen 20 %, 6 horas por día) y 4 servicios de catálogo (cambio de pantalla Samsung Galaxy A54, cambio de batería Samsung, mantenimiento Lenovo y limpieza PlayStation 5), 2 noticias, 8 enlaces de tienda (Samsung, Sony y Lenovo), algunas notificaciones para el cliente y el técnico de ejemplo y una conversación con tres mensajes (el último, del taller, sin leer).
