import type { ReactNode } from 'react'
import { cn } from '@/lib/cn'
import { Skeleton } from './Skeleton'

interface TableProps {
  children: ReactNode
  className?: string
}

export function Table({ children, className }: TableProps) {
  return (
    <div className="w-full overflow-x-auto border border-concrete">
      <table className={cn('min-w-[640px] w-full border-collapse text-left', className)}>
        {children}
      </table>
    </div>
  )
}

Table.Head = function TableHead({ children }: { children: ReactNode }) {
  return <thead className="border-b border-concrete bg-fog">{children}</thead>
}

Table.Body = function TableBody({ children }: { children: ReactNode }) {
  return <tbody className="divide-y divide-concrete">{children}</tbody>
}

Table.Row = function TableRow({ children }: { children: ReactNode }) {
  return <tr className="transition-colors hover:bg-fog/50">{children}</tr>
}

interface TableCellProps {
  children: ReactNode
  className?: string
  align?: 'left' | 'center' | 'right'
}

const alignClass = {
  left: 'text-left',
  center: 'text-center',
  right: 'text-right',
}

Table.Th = function TableTh({ children, className, align = 'left' }: TableCellProps) {
  return (
    <th
      className={cn('px-4 py-3 text-body-sm font-bold text-carbon', alignClass[align], className)}
    >
      {children}
    </th>
  )
}

Table.Td = function TableTd({ children, className, align = 'left' }: TableCellProps) {
  return (
    <td className={cn('px-4 py-3 text-body-sm text-carbon', alignClass[align], className)}>
      {children}
    </td>
  )
}

Table.Skeleton = function TableSkeleton({ cols, rows = 5 }: { cols: number; rows?: number }) {
  return (
    <>
      {Array.from({ length: rows }).map((_, i) => (
        <tr key={i} className="border-b border-concrete">
          {Array.from({ length: cols }).map((_, j) => (
            <td key={j} className="px-4 py-4">
              <Skeleton className="h-4 w-full" />
            </td>
          ))}
        </tr>
      ))}
    </>
  )
}

Table.Empty = function TableEmpty({ cols, children }: { cols: number; children: ReactNode }) {
  return (
    <tr>
      <td colSpan={cols} className="p-0">
        <div className="sticky left-0 w-[100vw] max-w-full bg-canvas">{children}</div>
      </td>
    </tr>
  )
}
