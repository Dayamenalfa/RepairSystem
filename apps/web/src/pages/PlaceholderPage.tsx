interface PlaceholderPageProps {
  title: string
  hito: string
}

export function PlaceholderPage({ title, hito }: PlaceholderPageProps) {
  return (
    <main className="mx-auto max-w-page px-6 py-section">
      <h1 className="text-heading text-carbon">{title}</h1>
      <p className="mt-4 text-body text-ash">Esta pantalla se construirá en el hito {hito}.</p>
    </main>
  )
}
