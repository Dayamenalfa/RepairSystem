import type { NextFunction, Request, Response } from 'express'

// Formato uniforme de errores para toda la API.
export function notFound(req: Request, res: Response) {
  res.status(404).json({
    status: 404,
    error: 'Not Found',
    message: 'La ruta solicitada no existe',
    details: [],
    timestamp: new Date().toISOString(),
    path: req.originalUrl,
  })
}

export function errorHandler(err: Error, req: Request, res: Response, _next: NextFunction) {
  console.error(err)
  res.status(500).json({
    status: 500,
    error: 'Internal Server Error',
    message: 'Ocurrió un error inesperado',
    details: [],
    timestamp: new Date().toISOString(),
    path: req.originalUrl,
  })
}
