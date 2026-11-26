# RepairSystem

Sistema de gestión de reparaciones de dispositivos electrónicos.

**Universidad Popular del Cesar · Ingeniería de Sistemas · Programación Web · 2026**
Equipo: Miguel Castilla · Javier Fernandez · Dayanna Mendoza

📚 **Documentación:** [docs/README.md](docs/README.md)

## Stack

| Capa          | Tecnología                                                                  |
| ------------- | --------------------------------------------------------------------------- |
| Frontend      | React 18, Vite 5, TypeScript, Tailwind CSS 3, React Router, TanStack Query  |
| Backend       | Java 25, Spring Boot, Maven                                                 |
| Base de datos | PostgreSQL 17 (Docker en local)                                             |
| Calidad       | Web: ESLint, Prettier, Husky, commitlint · API: Maven + JUnit               |
| CI            | GitHub Actions                                                              |

El frontend y el backend se comunican por **API REST**.

## Primeros pasos (cada integrante)

Requisitos: Git, Node.js (versión del archivo `.nvmrc`), JDK 25, Docker Desktop y VS Code.

```bash
git clone git@github.com:Dayamenalfa/RepairSystem.git
cd RepairSystem
git switch develop
npm install            # instala el frontend y activa los hooks de git
cp .env.example .env   # en PowerShell: Copy-Item .env.example .env
```

## Cómo correr el proyecto

Abre **dos terminales** en la carpeta del proyecto:

```bash
# Terminal 1 - API en http://localhost:8080  (prueba: /api/health)
cd apps/api
./mvnw spring-boot:run

# Terminal 2 - Web en http://localhost:5173
npm run dev:web
```

**Antes de arrancar la API** hay que encender la base de datos (Docker Desktop abierto): `npm run db:up`. Para apagarla: `npm run db:down`. Detalles en [docs/standards/BACKEND_STANDARDS.md](docs/standards/BACKEND_STANDARDS.md).

Usuarios de prueba en desarrollo: `admin@demo.com`, `cliente@demo.com` y `tecnico@demo.com` (contraseña `Demo1234`).

## Despliegue

La guía para poner el proyecto en internet gratis (Render + Neon + Vercel + Brevo) está en [docs/standards/DEPLOY.md](docs/standards/DEPLOY.md). La API tiene su `Dockerfile` en `apps/api` y el plano de Render en `render.yaml`.

## Comandos útiles

| Comando                        | Qué hace                                |
| ------------------------------ | --------------------------------------- |
| `npm run lint`                 | Revisa errores del código del frontend  |
| `npm run format`               | Da formato automático al frontend       |
| `npm run typecheck`            | Revisa los tipos de TypeScript          |
| `npm run build`                | Compila el frontend                     |
| `cd apps/api && ./mvnw test`   | Pruebas de la API (requiere `npm run db:up`) |
| `cd apps/api && ./mvnw verify` | Compila y prueba la API                 |

## Flujo de trabajo

Nadie sube directo a `main` ni a `develop`. Todo cambio entra por una rama y un Pull Request.
Lee la guía completa en [docs/standards/GIT.md](docs/standards/GIT.md).
