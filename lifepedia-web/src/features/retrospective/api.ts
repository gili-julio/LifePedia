import { keepPreviousData, useQuery } from '@tanstack/react-query'
import { api } from '@/lib/api'
import type { Retrospective } from './types'

/** Chaves sob 'retrospective' (só leitura; os números vêm prontos da API). */
const keys = {
  year: (year: number | null) => ['retrospective', year ?? 'current'] as const,
}

/** Retrospectiva do ano; sem ano, a API escolhe (em janeiro, o que acabou). */
export function useRetrospective(year: number | null) {
  return useQuery({
    queryKey: keys.year(year),
    queryFn: () => api<Retrospective>(year == null ? '/api/retrospective' : `/api/retrospective/${year}`),
    placeholderData: keepPreviousData,
    retry: false,
  })
}
