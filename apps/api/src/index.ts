import { createApp } from './app'
import { env } from './config/env'

createApp().listen(env.PORT, () => {
  console.info(`API escuchando en http://localhost:${env.PORT}`)
})
