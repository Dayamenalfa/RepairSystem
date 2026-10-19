# Git y flujo de trabajo — RepairSystem

> Documento normativo. Todos los integrantes siguen estas reglas.

## 1. Ramas

| Rama | Para qué sirve | ¿Se sube directo? |
|------|----------------|-------------------|
| `main` | Versión estable, la que se entrega y se despliega | **No**, solo por Pull Request |
| `develop` | Donde se junta el trabajo de todos | **No**, solo por Pull Request |
| `feature/RF-XXX-nombre` | Una funcionalidad nueva (una por requerimiento) | Sí |
| `fix/descripcion` | Corrección de un error | Sí |
| `docs/descripcion` | Cambios solo de documentación | Sí |

Ejemplos: `feature/RF-001-autenticacion`, `fix/login-token-expirado`, `docs/RF-003-endpoints`.

## 2. Flujo diario

```bash
# 1. Actualiza develop
git switch develop
git pull

# 2. Crea tu rama desde develop
git switch -c feature/RF-001-autenticacion

# 3. Trabaja y guarda cambios (repite cuantas veces quieras)
git add .
git commit -m "feat(auth): agregar endpoint de login"

# 4. Sube tu rama
git push -u origin feature/RF-001-autenticacion
```

Después, en GitHub: **Compare & pull request** → base `develop` → completa la plantilla →
pide revisión a un compañero → cuando lo aprueben, **Squash and merge**.

Si `develop` avanzó mientras trabajabas: `git pull --rebase origin develop` antes de abrir el PR.

## 3. Mensajes de commit

Formato: `tipo(alcance): descripción corta en minúscula`

| Tipo | Cuándo |
|------|--------|
| `feat` | Funcionalidad nueva |
| `fix` | Corrección de un error |
| `docs` | Solo documentación |
| `refactor` | Reorganizar código sin cambiar lo que hace |
| `test` | Agregar o corregir pruebas |
| `chore` | Configuración, dependencias, tareas de mantenimiento |

Ejemplos válidos: `feat(auth): agregar login con JWT`, `docs(RF-003): definir endpoints`,
`fix(api): corregir validación del serial`.

Si el mensaje no cumple el formato, `commitlint` rechaza el commit y te dice por qué.
Solo corrige el mensaje y vuelve a intentar.

## 4. Revisión automática antes de cada commit

Al hacer `npm install`, se activan unos *hooks* (Husky) que corren solos:

- **Al hacer commit:** `lint-staged` revisa y da formato a los archivos que cambiaste.
- **Al escribir el mensaje:** `commitlint` valida el formato.

Además, GitHub Actions corre lint, formato, tipos, pruebas y build en cada Pull Request.
Un PR con la revisión en rojo no se fusiona.

## 5. Reglas de oro

1. **Nunca subir `.env`** ni contraseñas, tokens o llaves. Si pasa, avisa al equipo: hay que cambiar esa clave.
2. **Nunca hacer `git push --force`** sobre ramas compartidas.
3. **Un Pull Request = un tema.** PRs pequeños se revisan más rápido.
4. **Nadie fusiona su propio PR** sin que otro lo haya revisado.
5. **Actualiza la documentación** en `docs/` cuando tu cambio la afecte.

## 6. Problemas frecuentes

| Situación | Qué hacer |
|-----------|-----------|
| `rejected ... non-fast-forward` al hacer push | `git pull --rebase` y vuelve a subir |
| Estoy en la rama equivocada | `git switch nombre-de-la-rama` (si tienes cambios sin guardar, haz `git stash` antes) |
| Conflicto al hacer rebase | Abre los archivos marcados, deja la versión correcta, `git add .` y `git rebase --continue` |
| Me equivoqué en el último mensaje de commit (sin haberlo subido) | `git commit --amend -m "nuevo mensaje"` |
| El commit fue rechazado por lint | Lee el error, corrige el archivo y vuelve a hacer `git add` y `git commit` |
