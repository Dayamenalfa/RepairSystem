import { Link } from 'react-router-dom'

export function HomePage() {
  return (
    <main className="mx-auto flex max-w-page flex-col items-center px-6 py-hero text-center">
      <h1 className="text-display-sm text-carbon md:text-display">RepairSystem</h1>
      <p className="mt-6 max-w-2xl text-body text-ash">
        Reparamos tus dispositivos electrónicos con diagnóstico transparente, comunicación directa
        con el técnico y seguimiento en línea de cada orden.
      </p>

      <div className="mt-section flex w-full flex-col gap-3 sm:w-auto sm:flex-row">
        <Link
          to="/login"
          className="border border-carbon bg-carbon px-8 py-3 text-body-sm text-canvas hover:bg-canvas hover:text-carbon"
        >
          Iniciar sesión
        </Link>
        <Link
          to="/registro"
          className="border border-carbon bg-canvas px-8 py-3 text-body-sm text-carbon hover:bg-carbon hover:text-canvas"
        >
          Registrarme
        </Link>
      </div>

      <div className="mt-section">
        <Link to="/seguimiento" className="text-body-sm text-carbon underline">
          Consultar mi reparación
        </Link>
      </div>
    </main>
  )
}
