# Referencia de diseño

Estos cuatro archivos (`DESIGN.md`, `tokens.json`, `variables.css`, `theme.css`) son la **referencia visual original** que aportó el equipo: un estilo austero de blanco y carbón, esquinas rectas, sin sombras y con un título grande en peso ligero.

> **No se usan directamente.** La versión adaptada a nuestro stack es `apps/web/tailwind.config.ts` + `apps/web/src/styles/globals.css`, explicada en [FRONTEND_STANDARDS.md](../standards/FRONTEND_STANDARDS.md).

Diferencias respecto a la referencia:

| Tema | Referencia | RepairSystem |
|------|------------|--------------|
| Tailwind | `theme.css` usa sintaxis de la versión 4 (`@theme`) | El proyecto usa Tailwind **3**: los tokens se traducen a `tailwind.config.ts` |
| Tipografía | Fuente propietaria de la marca original | **Inter** (gratuita), como sugiere la propia referencia |
| Marca | Logo, nombre y eslogan de la marca original | **No se usan.** RepairSystem tiene su propio logotipo (texto) |
| Colores de estado | No existen | Se agrega una paleta mínima (éxito, alerta, error, info) con contraste AA, siempre acompañada de texto o ícono |
| Gris `#bbbbbb` | Texto de ayuda | Contraste 1,9:1: solo para líneas. El texto secundario usa `ash` `#6B6B6B` (5,3:1) |
| Layout | Una sola columna, sin menú lateral | Páginas públicas siguen la referencia; los paneles usan menú lateral, tablas y gráficas con los mismos tokens |
| `--element-gap: 10-20px` | Valor inválido en CSS | Se usa la escala de espaciado (`gap-3`, `gap-5`) |
