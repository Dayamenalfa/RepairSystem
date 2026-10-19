import path from 'node:path'
import dotenv from 'dotenv'
import { z } from 'zod'

// El .env vive en la raíz del repositorio (lo comparten la API y docker-compose).
dotenv.config({ path: path.resolve(__dirname, '../../../../.env') })

const schema = z.object({
  NODE_ENV: z.enum(['development', 'test', 'production']).default('development'),
  PORT: z.coerce.number().default(3000),
  CORS_ORIGIN: z.string().default('http://localhost:5173'),
})

export const env = schema.parse(process.env)
