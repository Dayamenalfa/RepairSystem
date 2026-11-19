import { cn } from '@/lib/cn'

interface TabItem<T extends string> {
  id: T
  label: string
  count?: number
}

interface TabsProps<T extends string> {
  tabs: TabItem<T>[]
  active: T
  onChange: (id: T) => void
  className?: string
}

export function Tabs<T extends string>({ tabs, active, onChange, className }: TabsProps<T>) {
  return (
    <div className={cn('flex overflow-x-auto border-b border-concrete', className)} role="tablist">
      {tabs.map((tab) => {
        const isActive = tab.id === active
        return (
          <button
            key={tab.id}
            type="button"
            role="tab"
            aria-selected={isActive}
            onClick={() => onChange(tab.id)}
            className={cn(
              'whitespace-nowrap border-b-2 px-4 py-2 text-body-sm',
              isActive
                ? 'border-carbon font-semibold text-carbon'
                : 'border-transparent text-ash hover:text-carbon',
            )}
          >
            {tab.label}
            {typeof tab.count === 'number' && (
              <span className="ml-2 text-xs text-ash">({tab.count})</span>
            )}
          </button>
        )
      })}
    </div>
  )
}
