/// <reference types="vite/client" />

interface ImportMetaEnv {
  /** Origen de la API (sin "/api" y sin barra final). Vacío en desarrollo. */
  readonly VITE_API_URL?: string
  /** "false" para apuntar al backend real. Cualquier otro valor mantiene los mocks. */
  readonly VITE_USE_MOCKS?: string
}

interface ImportMeta {
  readonly env: ImportMetaEnv
}
