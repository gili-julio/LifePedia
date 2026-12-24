import { useMemo } from 'react'
import { useCategories } from './api'
import { FALLBACK_COLOR, sortCategories } from './categories'
import type { Category, EntryType } from './types'

/** Categorias ordenadas, por id e por tipo. */
export function useCategoryLookup() {
  const { data, isLoading } = useCategories()
  return useMemo(() => {
    const list = sortCategories(data ?? [])
    const byId = new Map<string, Category>(list.map((c) => [c.id, c]))
    return {
      list,
      byId,
      isLoading,
      ofType: (type: EntryType) => list.filter((c) => c.type === type),
    }
  }, [data, isLoading])
}

/** Cor da categoria pelo id (ou a neutra, se não existir mais). */
export function useCategoryColor() {
  const { byId } = useCategoryLookup()
  return (categoryId: string) => byId.get(categoryId)?.color ?? FALLBACK_COLOR
}
