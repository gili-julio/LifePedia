import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import type { Page } from '@/components/data-table/list-state'
import { api } from '@/lib/api'
import type {
  AdminQuestion,
  AnswerResult,
  AttemptDetail,
  AttemptInput,
  AttemptSummary,
  Difficulty,
  EssayResult,
  GenerateInput,
  ImportResult,
  ItemUpdate,
  ItemView,
  Kind,
  ModelView,
  Options,
  Origin,
  PlanInput,
  PlanView,
  QuestionDetail,
  QuestionFilter,
  QuestionInput,
  QuestionView,
  Reviews,
  Settings,
  Stats,
  Status,
  Summary,
} from './types'

const BASE = '/api/contests'
const ADMIN = '/api/admin/contests'

/** Chaves sob 'contests'; responder mexe em desempenho, revisão e resumo, então as mutações invalidam o módulo. */
const keys = {
  all: ['contests'] as const,
  options: ['contests', 'options'] as const,
  questions: (filter: QuestionFilter, page: number, size: number) => ['contests', 'questions', filter, page, size] as const,
  question: (id: string, reveal: boolean) => ['contests', 'question', id, reveal] as const,
  models: ['contests', 'models'] as const,
  attempts: (page: number) => ['contests', 'attempts', page] as const,
  attempt: (id: string) => ['contests', 'attempt', id] as const,
  reviews: ['contests', 'reviews'] as const,
  stats: (days: number) => ['contests', 'stats', days] as const,
  plan: ['contests', 'plan'] as const,
  summary: ['contests', 'summary'] as const,
  admin: ['contests', 'admin'] as const,
}

function useContestMutation<TVars, TResult = void>(fn: (vars: TVars) => Promise<TResult>, extra: readonly string[][] = []) {
  const client = useQueryClient()
  return useMutation({
    mutationFn: fn,
    onSuccess: () => {
      client.invalidateQueries({ queryKey: keys.all })
      for (const key of extra) client.invalidateQueries({ queryKey: key })
    },
  })
}

export function useContestOptions() {
  return useQuery({ queryKey: keys.options, queryFn: () => api<Options>(`${BASE}/options`), staleTime: 60_000 })
}

export function useQuestions(filter: QuestionFilter, page: number, size: number) {
  return useQuery({
    queryKey: keys.questions(filter, page, size),
    queryFn: () => api<Page<QuestionView>>(`${BASE}/questions`, { query: { ...filter, page, size } }),
    placeholderData: keepPreviousData,
  })
}

export function useQuestion(id: string | null, reveal = false) {
  return useQuery({
    queryKey: keys.question(id ?? '', reveal),
    queryFn: () => api<QuestionDetail>(`${BASE}/questions/${id}`, { query: { reveal: reveal ? 'true' : undefined } }),
    enabled: !!id,
  })
}

export function useAnswer() {
  return useContestMutation(({ id, answer }: { id: string; answer: string }) =>
    api<AnswerResult>(`${BASE}/questions/${id}/answer`, { method: 'POST', body: { answer } }))
}

export function useCorrectEssay() {
  return useContestMutation(({ id, text }: { id: string; text: string }) =>
    api<EssayResult>(`${BASE}/questions/${id}/essay`, { method: 'POST', body: { text } }))
}

export function useModels() {
  return useQuery({ queryKey: keys.models, queryFn: () => api<ModelView[]>(`${BASE}/models`) })
}

export function useAttempts(page: number) {
  return useQuery({
    queryKey: keys.attempts(page),
    queryFn: () => api<Page<AttemptSummary>>(`${BASE}/attempts`, { query: { page, size: 10 } }),
    placeholderData: keepPreviousData,
  })
}

export function useAttempt(id: string) {
  return useQuery({
    queryKey: keys.attempt(id),
    queryFn: () => api<AttemptDetail>(`${BASE}/attempts/${id}`).then((a) => ({ ...a, receivedAt: Date.now() })),
    enabled: !!id,
  })
}

export function useCreateAttempt() {
  return useContestMutation((body: AttemptInput) => api<AttemptDetail>(`${BASE}/attempts`, { method: 'POST', body }))
}

/** Salva a resposta de um item sem recarregar o simulado (o cache é atualizado na hora). */
export function useUpdateItem(attemptId: string) {
  const client = useQueryClient()
  return useMutation({
    mutationFn: ({ itemId, ...body }: ItemUpdate & { itemId: string }) =>
      api<ItemView>(`${BASE}/attempts/${attemptId}/items/${itemId}`, { method: 'PUT', body }),
    onSuccess: (item) => client.setQueryData<AttemptDetail>(keys.attempt(attemptId), (old) =>
      old && { ...old, items: old.items.map((i) => (i.id === item.id ? item : i)) }),
  })
}

export function useFinishAttempt() {
  return useContestMutation((id: string) => api<AttemptDetail>(`${BASE}/attempts/${id}/finish`, { method: 'POST' }))
}

export function useCorrectItem() {
  return useContestMutation(({ id, itemId }: { id: string; itemId: string }) =>
    api<AttemptDetail>(`${BASE}/attempts/${id}/items/${itemId}/correct`, { method: 'POST' }))
}

export function useDeleteAttempt() {
  return useContestMutation((id: string) => api<void>(`${BASE}/attempts/${id}`, { method: 'DELETE' }))
}

export function useReviews() {
  return useQuery({ queryKey: keys.reviews, queryFn: () => api<Reviews>(`${BASE}/reviews`) })
}

export function useStats(days: number) {
  return useQuery({ queryKey: keys.stats(days), queryFn: () => api<Stats>(`${BASE}/stats`, { query: { days } }) })
}

export function usePlan() {
  return useQuery({ queryKey: keys.plan, queryFn: () => api<PlanView | undefined>(`${BASE}/plan`).then((p) => p ?? null) })
}

export function useSavePlan() {
  return useContestMutation((body: PlanInput) => api<PlanView>(`${BASE}/plan`, { method: 'PUT', body }))
}

export function useDeletePlan() {
  return useContestMutation(() => api<void>(`${BASE}/plan`, { method: 'DELETE' }))
}

export function usePlanTasks() {
  return useContestMutation(() => api<{ created: number }>(`${BASE}/plan/tasks`, { method: 'POST' }), [['tasks']])
}

export function useContestSummary(enabled = true) {
  return useQuery({ queryKey: keys.summary, queryFn: () => api<Summary>(`${BASE}/summary`), enabled })
}

export type AdminFilter = { status: Status; discipline?: string; difficulty?: Difficulty; kind?: Kind; origin?: Origin; q?: string }

export function useAdminQuestions(filter: AdminFilter, page: number, size: number, enabled: boolean) {
  return useQuery({
    queryKey: [...keys.admin, 'questions', filter, page, size],
    queryFn: () => api<Page<AdminQuestion>>(`${ADMIN}/questions`, { query: { ...filter, page, size, sort: 'recent' } }),
    placeholderData: keepPreviousData,
    enabled,
  })
}

export function useAdminSettings(enabled: boolean) {
  return useQuery({ queryKey: [...keys.admin, 'settings'], queryFn: () => api<Settings>(`${ADMIN}/settings`), enabled })
}

export function useSaveSettings() {
  return useContestMutation((body: { essayDayLimit: number; essayMonthLimit: number }) =>
    api<Settings>(`${ADMIN}/settings`, { method: 'PUT', body }))
}

export function useSaveQuestion() {
  return useContestMutation(({ id, ...body }: QuestionInput & { id?: string }) =>
    api<AdminQuestion>(id ? `${ADMIN}/questions/${id}` : `${ADMIN}/questions`, { method: id ? 'PUT' : 'POST', body }))
}

export function useQuestionStatus() {
  return useContestMutation(({ id, status }: { id: string; status: Status }) =>
    api<AdminQuestion>(`${ADMIN}/questions/${id}/status`, { method: 'PUT', body: { status } }))
}

export function useDeleteQuestion() {
  return useContestMutation((id: string) => api<void>(`${ADMIN}/questions/${id}`, { method: 'DELETE' }))
}

export function useImportQuestions() {
  return useContestMutation(({ files, dryRun }: { files: unknown[]; dryRun: boolean }) =>
    api<ImportResult>(`${ADMIN}/import`, { method: 'POST', body: { files, dryRun } }))
}

export function useGenerateQuestions() {
  return useContestMutation((body: GenerateInput) => api<{ created: number }>(`${ADMIN}/generate`, { method: 'POST', body }))
}

export function useClassifyQuestions() {
  return useContestMutation((body: { discipline: string | null; limit: number }) =>
    api<{ classified: number; remaining: number }>(`${ADMIN}/classify`, { method: 'POST', body }))
}
