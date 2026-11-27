import { useId, useState, type ChangeEvent } from 'react'
import { Upload, X } from 'lucide-react'
import { cn } from '@/lib/cn'

interface FileUploadProps {
  label: string
  accept?: string
  maxSizeMB?: number
  onChange: (file: File | null) => void
  value?: File | null
  hint?: string
  error?: string
}

export function FileUpload({
  label,
  accept = 'application/pdf,image/jpeg,image/png',
  maxSizeMB = 5,
  onChange,
  value,
  hint,
  error,
}: FileUploadProps) {
  const inputId = useId()
  const [localError, setLocalError] = useState<string | null>(null)

  function handleFile(e: ChangeEvent<HTMLInputElement>) {
    setLocalError(null)
    const file = e.target.files?.[0] ?? null
    if (!file) return onChange(null)
    if (file.size > maxSizeMB * 1024 * 1024) {
      setLocalError(`El archivo supera ${maxSizeMB} MB`)
      return onChange(null)
    }
    onChange(file)
  }

  const shownError = error ?? localError

  return (
    <div className="flex flex-col gap-1">
      <label htmlFor={inputId} className="text-body-sm font-medium text-carbon">
        {label}
      </label>
      <div
        className={cn(
          'flex flex-col items-center gap-2 border border-dashed px-4 py-6 text-center',
          shownError ? 'border-status-danger' : 'border-ash',
        )}
      >
        <Upload size={20} className="text-ash" aria-hidden="true" />
        {value ? (
          <div className="flex items-center gap-2">
            <span className="text-body-sm text-carbon">{value.name}</span>
            <button
              type="button"
              onClick={() => onChange(null)}
              aria-label="Quitar archivo"
              className="text-ash hover:text-carbon"
            >
              <X size={16} />
            </button>
          </div>
        ) : (
          <>
            <p className="text-body-sm text-carbon">Haz clic para seleccionar un archivo</p>
            <p className="text-xs text-ash">
              {accept.includes('pdf') ? 'PDF, JPG o PNG' : 'JPG o PNG'} · máximo {maxSizeMB} MB
            </p>
          </>
        )}
        <input id={inputId} type="file" accept={accept} onChange={handleFile} className="sr-only" />
      </div>
      {shownError ? (
        <p className="text-xs text-status-danger">{shownError}</p>
      ) : hint ? (
        <p className="text-xs text-ash">{hint}</p>
      ) : null}
    </div>
  )
}
