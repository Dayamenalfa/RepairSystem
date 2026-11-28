# Guía de despliegue (puesta en línea)

Esta guía deja RepairSystem funcionando en internet **sin pagar nada**. Son cuatro servicios gratuitos:

| Pieza | Servicio recomendado | Para qué |
|---|---|---|
| Base de datos | [Neon](https://neon.tech) (PostgreSQL gratis) | Guarda todos los datos, **incluidas las fotos y certificados** (ver D-43) |
| API (backend) | [Render](https://render.com) (Web Service con Docker, plan Free) | Corre el `Dockerfile` de `apps/api` |
| Página web (frontend) | [Vercel](https://vercel.com) o [Netlify](https://netlify.com) | Sirve la aplicación de React |
| Correos | [Brevo](https://brevo.com) (plan gratis) | Envía el código de recuperación de contraseña |

> Cada servicio puede cambiar su plan gratuito. Si algo no coincide con esta guía, la idea es la misma: **una base de datos, un servidor para la API y un sitio estático para la web**.

## 0. Orden recomendado

1. Probar el `Dockerfile` en tu computador (opcional pero muy útil).
2. Crear la base de datos en Neon.
3. Crear la cuenta de Brevo (opcional: sin ella todo funciona, pero no salen correos).
4. Desplegar la API en Render.
5. Desplegar la web y volver a Render a poner `CORS_ORIGIN`.
6. Comprobar todo con la lista final.

## 1. Probar el Dockerfile en tu computador (opcional)

Con Docker Desktop abierto, desde la carpeta del proyecto:

```bash
docker build -t repairsystem-api apps/api
```

Tarda unos minutos la primera vez. Si termina sin errores, la imagen está bien. GitHub Actions hace esta misma comprobación en cada pull request (trabajo `api-docker`).

## 2. Base de datos en Neon

1. Crea una cuenta en Neon y un proyecto nuevo (región cercana, por ejemplo *US East*). Versión de PostgreSQL: 17 (o la más nueva que ofrezca).
2. En el panel, busca **Connection details** y copia: *host*, *database*, *user* y *password*.
3. Con eso arma las tres variables que pedirá Render. **El formato importa**:

| Variable | Valor de ejemplo |
|---|---|
| `DATABASE_URL` | `jdbc:postgresql://ep-nombre-123456.us-east-2.aws.neon.tech/neondb?sslmode=require` |
| `DATABASE_USER` | `neondb_owner` |
| `DATABASE_PASSWORD` | la contraseña que muestra Neon |

⚠️ Neon muestra una dirección que empieza por `postgresql://usuario:clave@host/base`. **No la pegues tal cual.** La API necesita el formato de Java: `jdbc:postgresql://host/base?sslmode=require`, con el usuario y la contraseña en sus variables aparte.

Las tablas las crea Flyway automáticamente la primera vez que arranca la API (no hay que ejecutar ningún SQL a mano).

## 3. Correos con Brevo (opcional)

1. Crea una cuenta gratuita en Brevo.
2. En *Senders & IP* → *Senders*, agrega y **verifica** el correo remitente (te llega un mensaje de confirmación).
3. En *SMTP & API* → *API Keys*, crea una llave. Cópiala (solo se ve una vez).
4. Guarda: `BREVO_API_KEY` = la llave, `MAIL_FROM` = el correo remitente verificado.

Sin estas dos variables la API funciona igual, pero el código de recuperación de contraseña no se envía a nadie.

## 4. API en Render

### Opción A: con el plano `render.yaml` (más rápida)

1. En Render: **New → Blueprint** y elige el repositorio. Render lee `render.yaml` de la raíz.
2. Te pedirá los valores marcados como secretos (tabla de abajo). `JWT_SECRET` se genera solo.
3. Pulsa **Apply**. La primera construcción tarda de 5 a 10 minutos.

### Opción B: a mano

**New → Web Service** → repositorio → *Runtime*: **Docker** → *Dockerfile Path*: `./apps/api/Dockerfile` → *Docker Build Context Directory*: `./apps/api` → *Instance Type*: Free → *Health Check Path*: `/api/health`. Después agrega las variables de la tabla.

> El plano usa `branch: main`. Si despliegas desde otra rama, cámbiala en `render.yaml` (o en el panel).

### Variables de entorno de la API

| Variable | Qué poner |
|---|---|
| `SPRING_PROFILES_ACTIVE` | `prod` |
| `DATABASE_URL` | La URL JDBC de Neon (sección 2) |
| `DATABASE_USER` | Usuario de Neon |
| `DATABASE_PASSWORD` | Contraseña de Neon |
| `JWT_SECRET` | Texto aleatorio de **32 caracteres o más**. Si se cambia, todas las sesiones se cierran |
| `CORS_ORIGIN` | La dirección exacta de la web, **sin barra final**: `https://repairsystem.vercel.app` |
| `ADMIN_EMAIL` | Correo del administrador inicial |
| `ADMIN_PASSWORD` | Contraseña del administrador: mínimo 8 caracteres, con mayúscula, minúscula y número. Si no cumple las reglas, **la API no arranca** (el mensaje del registro lo explica) |
| `BREVO_API_KEY` | Llave de Brevo (opcional) |
| `MAIL_FROM` | Remitente verificado en Brevo (opcional) |

El administrador se crea **solo la primera vez** que la base está vacía. Si cambias `ADMIN_PASSWORD` después, no se modifica la cuenta ya creada.

Cuando termine, Render te da una dirección como `https://repairsystem-api.onrender.com`. Prueba abrir `https://repairsystem-api.onrender.com/api/health`: debe responder un JSON con `"status":"ok"`.

## 5. Web (frontend) en Vercel o Netlify

1. **New Project** → importa el repositorio.
2. Configuración:
   - *Root Directory*: `apps/web`
   - *Build Command*: `npm run build`
   - *Output Directory*: `dist`
3. Variable de entorno: `VITE_API_URL` = la dirección de la API en Render (**sin barra final**).
4. **Rutas de React Router:** hay que decirle al servicio que cualquier ruta devuelva `index.html`, o al recargar `/ordenes` aparecerá un error 404.
   - Vercel: archivo `apps/web/vercel.json` con `{ "rewrites": [{ "source": "/(.*)", "destination": "/index.html" }] }`
   - Netlify: archivo `apps/web/public/_redirects` con la línea `/* /index.html 200`
5. Copia la dirección final de la web y pégala en Render como `CORS_ORIGIN`. Render reinicia la API sola.

> Esta parte se cierra en la fase de integración, cuando el frontend deje los datos de prueba (mocks) y use la API real.

## 6. Límites del plan gratuito (importante para la sustentación)

- **Render Free se duerme tras 15 minutos sin visitas** y tarda de 30 a 60 segundos en despertar. Para evitarlo en la sustentación: abre la API un par de minutos antes, o crea un monitor gratuito en [UptimeRobot](https://uptimerobot.com) que llame a `/api/health` cada 5 minutos.
- **Neon Free** también "duerme" la base tras unos minutos sin uso; la primera consulta tarda un segundo más. Es normal.
- La memoria del servidor gratuito es de unos 512 MB. El `Dockerfile` ya limita la memoria de Java y la API usa solo 5 conexiones a la base.
- Las **fotos y certificados se guardan dentro de la base de datos**, así que no se pierden cuando Render reinicia. Con muchas fotos grandes el espacio gratuito de Neon (unos 0,5 GB) se llena: por eso el frontend debe reducir las fotos a unos 1600 px antes de subirlas.
- Los códigos de recuperación y las sesiones no dependen del servidor: reiniciar no los rompe.

## 7. Lista de comprobación final

- [ ] `https://…onrender.com/api/health` responde `ok`.
- [ ] La web abre y el inicio de sesión del administrador funciona.
- [ ] Recargar una página interna (por ejemplo `/ordenes`) no da 404.
- [ ] Crear una orden, subir una foto y verla después de reiniciar la API.
- [ ] «Olvidé mi contraseña» envía el correo (si configuraste Brevo).
- [ ] Ningún secreto está en el repositorio (`git grep -i password` solo muestra los de prueba del perfil `dev`).

## 8. Si algo falla

| Síntoma | Causa probable |
|---|---|
| Render: «Application failed to start» y el registro dice `ADMIN_PASSWORD` | La contraseña del administrador no cumple las reglas (8+ caracteres, mayúscula, minúscula y número) |
| Registro dice `Connection refused` o `password authentication failed` | `DATABASE_URL`, usuario o contraseña mal copiados; falta `?sslmode=require` |
| Registro dice `No suitable driver` o `Invalid URL` | `DATABASE_URL` no empieza por `jdbc:postgresql://` |
| La web muestra errores de CORS | `CORS_ORIGIN` no coincide exactamente con la dirección de la web (https, sin barra final) |
| Respuesta `429` | Demasiados intentos seguidos (límite de la API: 30 por minuto en `/api/auth` y 60 en el seguimiento). Se libera solo en un minuto |
| Todo muy lento la primera vez | El servidor gratuito estaba dormido (sección 6) |
| No llegan correos | Falta `BREVO_API_KEY` o `MAIL_FROM`, o el remitente no está verificado en Brevo |
