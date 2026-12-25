import { useInfiniteQuery, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import type { Page } from '@/components/data-table/list-state'
import { api } from '@/lib/api'
import type { AppNotification, DigestView, NotificationSettings, NotificationSettingsRequest } from './types'

const PAGE_SIZE = 20

const keys = {
  all: ['notifications'] as const,
  unread: ['notifications', 'unread'] as const,
  list: ['notifications', 'list'] as const,
  settings: ['notifications', 'settings'] as const,
  digest: (id: string) => ['notifications', 'digest', id] as const,
  today: ['notifications', 'digest', 'today'] as const,
  week: ['notifications', 'digest', 'week'] as const,
}

/** Não lidas; atualiza a cada minuto e ao voltar para a aba. */
export function useUnreadNotifications() {
  return useQuery({
    queryKey: keys.unread,
    queryFn: () => api<{ count: number }>('/api/notifications/unread-count'),
    select: (data) => data.count,
    refetchInterval: 60_000,
  })
}

export function useNotifications(enabled: boolean) {
  return useInfiniteQuery({
    queryKey: keys.list,
    queryFn: ({ pageParam }) =>
      api<Page<AppNotification>>('/api/notifications', { query: { page: pageParam, size: PAGE_SIZE } }),
    initialPageParam: 0,
    getNextPageParam: (last) => (last.page + 1 < last.totalPages ? last.page + 1 : undefined),
    enabled,
  })
}

function useNotificationMutation<T>(fn: (variables: T) => Promise<unknown>) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: fn,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: keys.all }),
  })
}

export function useMarkNotificationRead() {
  return useNotificationMutation((id: string) => api<void>(`/api/notifications/${id}/read`, { method: 'POST' }))
}

export function useMarkAllNotificationsRead() {
  return useNotificationMutation(() => api<void>('/api/notifications/read-all', { method: 'POST' }))
}

export function useNotificationSettings() {
  return useQuery({
    queryKey: keys.settings,
    queryFn: () => api<NotificationSettings>('/api/notifications/settings'),
  })
}

export function useSaveNotificationSettings() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (body: NotificationSettingsRequest) =>
      api<NotificationSettings>('/api/notifications/settings', { method: 'PUT', body }),
    onSuccess: (data) => {
      queryClient.setQueryData(keys.settings, data)
      void queryClient.invalidateQueries({ queryKey: keys.all })
    },
  })
}

/** Resumo aberto pelo aviso (do dia ou da semana): avisos guardados + partes do período. */
export function useDigest(id: string, enabled = true) {
  return useQuery({
    queryKey: keys.digest(id),
    queryFn: () => api<DigestView>(`/api/notifications/${encodeURIComponent(id)}/digest`),
    enabled,
  })
}

/** O dia de hoje (sem gerar aviso): tela "Seu dia" e cartão do Início. */
export function useDigestToday(enabled = true) {
  return useQuery({
    queryKey: keys.today,
    queryFn: () => api<DigestView>('/api/digest/today'),
    enabled,
    staleTime: 60_000,
  })
}

/** Os próximos 7 dias e os 7 que passaram (sem gerar aviso). */
export function useDigestWeek(enabled = true) {
  return useQuery({
    queryKey: keys.week,
    queryFn: () => api<DigestView>('/api/digest/week'),
    enabled,
  })
}
