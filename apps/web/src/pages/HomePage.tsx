import { useHealth } from '@/hooks/useHealth'

export function HomePage() {
  const { data, isLoading, isError } = useHealth()

  return (
    <main className="mx-auto max-w-page px-6 py-section text-center">
      <h1 className="text-display-sm md:text-display">RepairSystem</h1>
      <p className="mt-4 text-body text-ash">
        Gestión de reparaciones de dispositivos electrónicos
      </p>

      <div className="mt-section bg-fog p-6">
        <h2 className="text-body-sm font-bold">Estado de la API</h2>
        {isLoading && <p className="mt-1">Conectando…</p>}
        {isError && <p className="mt-1 text-status-danger">Sin conexión con la API</p>}
        {data && <p className="mt-1 text-status-success">Conectada ({data.service})</p>}
      </div>
    </main>
  )
}
