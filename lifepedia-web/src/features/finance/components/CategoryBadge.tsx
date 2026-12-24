import { colorChipStyle } from '@/lib/colors'
import { cn } from '@/lib/utils'
import { FALLBACK_COLOR } from '../categories'
import { useCategoryLookup } from '../use-category-lookup'

export function ColorDot({ color, className }: { color: string; className?: string }) {
  return <span aria-hidden className={cn('inline-block size-2.5 shrink-0 rounded-full', className)} style={{ background: color }} />
}

/** Nome da categoria com a bolinha de cor; `chip` = etiqueta tingida pela cor (tabelas). */
export function CategoryBadge({ categoryId, chip }: { categoryId: string; chip?: boolean }) {
  const { byId } = useCategoryLookup()
  const category = byId.get(categoryId)
  if (chip) {
    return (
      <span className="inline-flex max-w-full min-w-0 items-center rounded-full px-2 py-0.5 text-xs font-medium"
        style={colorChipStyle(category?.color ?? FALLBACK_COLOR)}>
        <span className="truncate">{category?.name ?? 'Sem categoria'}</span>
      </span>
    )
  }
  return (
    <span className="inline-flex min-w-0 items-center gap-2">
      <ColorDot color={category?.color ?? FALLBACK_COLOR} />
      <span className="truncate">{category?.name ?? 'Sem categoria'}</span>
    </span>
  )
}
