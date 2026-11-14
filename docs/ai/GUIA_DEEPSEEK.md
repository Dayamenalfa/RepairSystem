# Guía: usar DeepSeek para desarrollar el frontend

DeepSeek es un asistente de IA que **solo conversa**: no ve tu computador, no ejecuta comandos y no recuerda conversaciones anteriores. Tú eres el puente: le das el contexto, copias su código a tu proyecto, ejecutas los comandos y le cuentas el resultado.

## 1. Preparación (una sola vez)

1. Entra a `chat.deepseek.com` y crea tu cuenta (correo o Google). Es gratis.
2. Ten a la mano estos tres archivos del repositorio:
   - `docs/ai/CONTEXTO_FRONTEND.md`
   - `docs/architecture/contrato-api.md`
   - `apps/web/tailwind.config.ts`
3. Ten abiertos VS Code (con la carpeta `RepairSystem`) y Git Bash en la raíz del proyecto.

## 2. Iniciar el trabajo

1. En DeepSeek, abre un **chat nuevo**.
2. Adjunta los tres archivos con el clip 📎. Si no los acepta, pega su contenido uno por uno, en ese orden, indicando antes de cada uno cuál es.
3. Pega el prompt de `docs/ai/PROMPT_IA.md` como mensaje.
4. DeepSeek responderá con un resumen y dudas. Contesta las dudas y escribe **"continuar"**.

**Opciones del chat:** `DeepThink` hace que "piense" más antes de responder (útil para errores difíciles, más lento). Déjalo apagado para escribir código normal. La búsqueda web no hace falta.

## 3. El ciclo de trabajo para cada hito

1. Crea la rama (en Git Bash): `git switch develop`, `git pull`, `git switch -c feature/frontend-h0-base`.
2. DeepSeek te da archivos completos con su ruta. En VS Code crea cada archivo en esa ruta (clic derecho → *New File*) y pega el contenido **completo**, reemplazando lo que hubiera.
3. Ejecuta los comandos que te indique, desde la raíz del repositorio.
4. Corre `npm run lint`, `npm run typecheck` y `npm run build`.
5. Si algo falla, **pega el mensaje de error completo** en DeepSeek (no una descripción). Pídele el archivo corregido completo.
6. Cuando pasen, haz commit y push: `git add .`, `git commit -m "feat(web): ..."`, `git push -u origin <rama>`, y abre el Pull Request.
7. Escribe "continuar" para el siguiente hito.

## 4. Puntos de revisión

Después de los hitos **H2, H3, H5, H7 y H9** DeepSeek debe mostrar un bloque `🔔 PUNTO DE REVISIÓN`. Cuando lo vea, abre una conversación con Claude y envía:

- El bloque completo.
- La salida de `npm run lint`, `npm run typecheck` y `npm run build`.
- La salida de `git status --short`.
- Capturas de las pantallas nuevas (escritorio y móvil).

Cuando Claude responda, vuelve a DeepSeek, aplica las correcciones y escribe `REVISADO`.

## 5. Cuando el chat se hace largo

Los chats largos hacen que la IA **pierda el hilo** (olvida reglas, cambia nombres, repite código). Si pasa de unos 30 mensajes, o empieza a equivocarse:

1. Abre un chat nuevo.
2. Adjunta de nuevo los tres archivos y pega el prompt.
3. Agrega al final este mensaje, completando los datos:

```
Estamos retomando el trabajo. Estado actual:
- Último hito terminado y fusionado: H_
- Hito en curso: H_ (rama feature/frontend-h_-...)
- Archivos que ya existen en apps/web/src (lista): ...
- Lo que falta de este hito: ...
Continúa desde ahí sin rehacer lo que ya existe. No cambies los nombres de los archivos existentes.
```

Para saber qué archivos existen, ejecuta `git ls-files apps/web/src` y pega el resultado.

## 6. Señales de alerta (no aceptes esto)

Si DeepSeek propone algo de esta lista, responde "no: esto contradice el contexto, usa la alternativa permitida":

- Instalar una librería que no esté pre-aprobada (UI kits, calendarios, Redux, styled-components…).
- Usar Tailwind 4 (`@theme`, `@import "tailwindcss"`) o cambiar a otra versión de React, Vite o TypeScript.
- Usar `npm audit fix --force` o `--legacy-peer-deps`.
- Inventar rutas de la API que no están en `contrato-api.md`.
- Colores en hex, sombras, bordes redondeados, textos en inglés.
- Entregar fragmentos con "..." en lugar de archivos completos.
- Dar por terminado un hito sin que pasen lint, typecheck y build.

## 7. Seguridad al usar cualquier IA externa

- **No pegues** contraseñas, tokens, claves, el archivo `.env` ni datos personales reales de clientes.
- Los archivos del proyecto y los mocks usan solo datos de prueba, así que son seguros de compartir.
- Revisa todo el código antes de ejecutarlo; no lo copies a ciegas.
