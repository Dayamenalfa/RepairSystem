# RepairSystem

Sistema de gestión de reparaciones de dispositivos electrónicos.

**Universidad Popular del Cesar · Ingeniería de Sistemas · Programación Web · 2026**
Equipo: Miguel Castilla · Javier Fernandez · Dayanna Mendoza

📚 **Documentación:** [docs/README.md](docs/README.md)

## Stack

| Capa | Tecnología |
|------|------------|
| Frontend | React 18, Vite 5, TypeScript, Tailwind CSS 3, React Router, TanStack Query |
| Backend | Node.js, Express 5, TypeScript, Zod |
| Base de datos | MySQL 8.4 (Docker en local) |
| Calidad | ESLint, Prettier, Vitest, Husky, lint-staged, commitlint |
| CI | GitHub Actions |

## Primeros pasos (cada integrante)

Requisitos: Git, Node.js (versión del archivo `.nvmrc`), Docker Desktop y VS Code.

```bash
git clone git@github.com:Dayamenalfa/RepairSystem.git
cd RepairSystem
git switch develop
npm install            # instala todo y activa los hooks de git
cp .env.example .env   # en PowerShell: Copy-Item .env.example .env
```

## Cómo correr el proyecto

Abre **dos terminales** en la carpeta del proyecto:

```bash
npm run dev:api   # API en http://localhost:3000  (prueba: /api/health)
npm run dev:web   # Web en http://localhost:5173
```

Base de datos (cuando la necesitemos): `npm run db:up` / `npm run db:down`.

## Comandos útiles

| Comando | Qué hace |
|---------|----------|
| `npm run lint` | Revisa errores de código |
| `npm run format` | Da formato automático |
| `npm run typecheck` | Revisa los tipos de TypeScript |
| `npm test` | Corre las pruebas |
| `npm run build` | Compila web y API |

## Flujo de trabajo

Nadie sube directo a `main` ni a `develop`. Todo cambio entra por una rama y un Pull Request.
Lee la guía completa en [docs/standards/GIT.md](docs/standards/GIT.md).
