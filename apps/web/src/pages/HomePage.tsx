import { useHealth } from '@/hooks/useHealth'

export function HomePage() {
  const { data, isLoading, isError } = useHealth()

  return (
    <main className="mx-auto max-w-xl p-8">
      <h1 className="text-2xl font-semibold text-brand-700">RepairSystem</h1>
      <p className="mt-1 text-slate-600">Sistema de gestión de reparaciones</p>

      <div className="mt-6 rounded-lg bg-surface p-4 shadow-sm">
        <h2 className="text-sm font-medium text-slate-500">Estado de la API</h2>
        {isLoading && <p className="mt-1">Conectando…</p>}
        {isError && <p className="mt-1 text-status-danger">Sin conexión con la API</p>}
        {data && <p className="mt-1 text-status-valid">Conectada ({data.service})</p>}
      </div>
    </main>
  )
}
