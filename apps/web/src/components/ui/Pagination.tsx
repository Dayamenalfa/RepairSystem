import { ChevronLeft, ChevronRight } from 'lucide-react'
import { Button } from './Button'

interface PaginationProps {
  page: number
  totalPages: number
  totalElements: number
  onChange: (page: number) => void
}

export function Pagination({ page, totalPages, totalElements, onChange }: PaginationProps) {
  if (totalPages <= 1) return null
  return (
    <div className="flex flex-wrap items-center justify-between gap-2 border-t border-concrete px-4 py-3">
      <p className="text-xs text-ash">
        {totalElements} resultado{totalElements === 1 ? '' : 's'} · página {page + 1} de{' '}
        {totalPages}
      </p>
      <div className="flex gap-2">
        <Button
          variant="secondary"
          size="sm"
          onClick={() => onChange(page - 1)}
          disabled={page === 0}
          leftIcon={<ChevronLeft size={16} />}
        >
          Anterior
        </Button>
        <Button
          variant="secondary"
          size="sm"
          onClick={() => onChange(page + 1)}
          disabled={page >= totalPages - 1}
          rightIcon={<ChevronRight size={16} />}
        >
          Siguiente
        </Button>
      </div>
    </div>
  )
}
