import { NewspaperIcon, type LucideIcon } from 'lucide-react'
import { useMemo } from 'react'
import type { AppModule, HomeLayoutView, User } from '@/features/auth/types'
import { api } from '@/lib/api'

/** Espelha `user/HomeCard` da API, na ordem padrão do Início. */
export type HomeCardId = 'DAY_DIGEST' | 'TASKS' | 'HABITS' | 'ATTENDANCE' | 'SCHOOL' | 'CONTESTS' | 'FINANCE' | 'FINANCING'
  | 'NOTES' | 'DEV' | 'DELIVERIES' | 'VEHICLES' | 'PRICES' | 'ARCHITECTURE' | 'ACCOUNTS'

type HomeCardInfo = {
  id: HomeCardId
  label: string
  /** Quando aparece (mostrado no modo de edição) */
  hint: string
  /** Rota do módulo (ícone e cor por `navStyle`) */
  to: string
  /** Módulo escondido no perfil esconde o cartão; nulo = sempre pode aparecer */
  module: AppModule | null
  /** Ícone quando o caminho não está no menu (sem cor de módulo) */
  icon?: LucideIcon
}

/** Cartões do Início na ordem padrão (mesma do enum da API). */
export const HOME_CARDS: HomeCardInfo[] = [
  { id: 'DAY_DIGEST', label: 'Seu dia', hint: 'O que você tem hoje', to: '/notificacoes/resumo/hoje', module: null, icon: NewspaperIcon },
  { id: 'TASKS', label: 'Tarefas', hint: 'Para hoje e atrasadas', to: '/tarefas', module: 'TASKS' },
  { id: 'HABITS', label: 'Hábitos', hint: 'Sequência atual e o mês', to: '/tarefas?aba=habitos', module: 'TASKS' },
  { id: 'ATTENDANCE', label: 'Frequência', hint: 'Faltas de cada compromisso', to: '/frequencia', module: 'ATTENDANCE' },
  { id: 'SCHOOL', label: 'Escola', hint: 'Só com prova ou trabalho para entregar', to: '/escola', module: 'SCHOOL' },
  { id: 'CONTESTS', label: 'Concursos', hint: 'Só depois de começar a estudar', to: '/escola/concursos', module: 'SCHOOL' },
  { id: 'FINANCE', label: 'Financeiro', hint: 'Entradas, saídas e saldo do mês', to: '/financeiro', module: 'FINANCE' },
  { id: 'FINANCING', label: 'Financiamentos', hint: 'Próximas parcelas', to: '/financiamentos', module: 'FINANCING' },
  { id: 'NOTES', label: 'Notas', hint: 'Fixadas e editadas por último', to: '/notas', module: 'NOTES' },
  { id: 'DEV', label: 'Dev', hint: 'Só com algum projeto', to: '/dev', module: 'DEV' },
  { id: 'DELIVERIES', label: 'Entregas', hint: 'Só com alguma a caminho', to: '/entregas', module: 'DELIVERIES' },
  { id: 'VEHICLES', label: 'Veículos', hint: 'Só com algo perto de vencer', to: '/veiculos', module: 'VEHICLES' },
  { id: 'PRICES', label: 'Preços', hint: 'Só com algum item acompanhado', to: '/precos', module: 'PRICES' },
  { id: 'ARCHITECTURE', label: 'Arquitetura', hint: 'Só com algum projeto', to: '/arquitetura', module: 'ARCHITECTURE' },
  { id: 'ACCOUNTS', label: 'Contas ligadas', hint: 'Só com alguma conta ligada', to: '/integracoes', module: null },
]

const BY_ID = new Map(HOME_CARDS.map((c) => [c.id, c]))
export const DEFAULT_ORDER: HomeCardId[] = HOME_CARDS.map((c) => c.id)

export const homeCard = (id: HomeCardId) => BY_ID.get(id)!

const known = (id: string): id is HomeCardId => BY_ID.has(id as HomeCardId)

/** Layout do Início pronto para usar. */
export type HomeLayout = { order: HomeCardId[]; hidden: HomeCardId[] }

/** Os salvos na ordem (sem repetir) e, no fim, os que faltam na ordem padrão (como `HomeLayout.complete` da API). */
export function completeOrder(saved: readonly string[]): HomeCardId[] {
  const result = [...new Set(saved.filter(known))]
  return [...result, ...DEFAULT_ORDER.filter((id) => !result.includes(id))]
}

/** Layout da conta; sem ele (API antiga) = o padrão. Ids desconhecidos são ignorados. */
export function readLayout(view: HomeLayoutView | undefined): HomeLayout {
  return {
    order: completeOrder(view?.order ?? []),
    hidden: DEFAULT_ORDER.filter((id) => view?.hidden.includes(id)),
  }
}

export const DEFAULT_LAYOUT: HomeLayout = { order: DEFAULT_ORDER, hidden: [] }

/** Mesma ordem e mesmos escondidos (como conjunto: ligar e desligar o mesmo cartão volta a ser igual). */
export function sameLayout(a: HomeLayout, b: HomeLayout) {
  return a.order.join() === b.order.join() && a.hidden.length === b.hidden.length && a.hidden.every((id) => b.hidden.includes(id))
}

/** Cartão do módulo escondido no perfil não aparece, mesmo ligado no layout. */
export function moduleHidden(id: HomeCardId, hiddenModules: ReadonlySet<AppModule>) {
  const module = homeCard(id).module
  return module !== null && hiddenModules.has(module)
}

/** Layout do Início da pessoa logada. */
export function useHomeLayout(user: User | null): HomeLayout {
  const view = user?.preferences.homeLayout
  return useMemo(() => readLayout(view), [view])
}

/** Grava a ordem e os escondidos na conta (valem em todos os aparelhos). */
export function saveHomeLayout(layout: HomeLayout) {
  return api<User>('/api/users/me/home-layout', { method: 'PUT', body: { order: layout.order, hidden: layout.hidden } })
}
