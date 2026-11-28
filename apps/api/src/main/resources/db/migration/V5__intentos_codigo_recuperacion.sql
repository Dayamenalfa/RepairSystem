-- Cuenta los intentos fallidos al escribir el código de recuperación (se bloquea a los 5)
ALTER TABLE codigo_recuperacion ADD COLUMN intentos INT NOT NULL DEFAULT 0;
