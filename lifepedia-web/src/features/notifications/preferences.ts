import { BellOffIcon, BellRingIcon, NewspaperIcon, ShieldCheckIcon, type LucideIcon } from 'lucide-react'
import { NAV_SECTIONS } from '@/components/layout/nav-items'
import type { AppModule } from '@/features/auth/types'
import { MODULES } from '@/features/auth/preferences'
import type { Tone } from '@/lib/tones'
import type { NotificationLock, NotificationMode, NotificationSettingsRequest, NotificationType } from './types'

/** Nome de cada tipo de aviso na tela de preferências. */
export const TYPE_LABEL: Record<NotificationType, string> = {
  GROUP_INVITE: 'Convite para um grupo',
  MEMBER_ACCOUNT_DELETED: 'Membro saiu ao excluir a conta',
  TASK_ASSIGNED: 'Você ficou responsável por uma tarefa',
  TASK_TURN: 'Sua vez no rodízio',
  TASK_COMPLETED: 'Alguém concluiu uma tarefa sua',
  TASK_COMMENT: 'Comentário numa tarefa',
  TASK_OVERDUE: 'Tarefa de grupo atrasada',
  TASK_REMINDER: 'Lembrete de tarefa',
  FRIEND_REQUEST: 'Pedido de amizade',
  FRIEND_ACCEPTED: 'Pedido de amizade aceito',
  FINANCING_DUE: 'Parcela perto do vencimento',
  FINANCING_COST_DUE: 'Gasto do bem perto do vencimento',
  IMPORT_READY: 'Importação pronta para revisar',
  IMPORT_FAILED: 'Importação que não deu certo',
  CARD_REMINDER: 'Fatura do cartão: fechamento, vencimento e meta',
  SYSTEM_MESSAGE: 'Avisos da administração',
  ARCHITECTURE_SHARED: 'Projeto compartilhado com você',
  ARCHITECTURE_COMMENT: 'Comentário na maquete',
  INTEGRATION_FAILED: 'Conta conectada parou de sincronizar',
  INTEGRATION_EXPIRING: 'Token de conta conectada perto de vencer',
  DEV_PIPELINE_FAILED: 'Pipeline falhou',
  DEV_MR_APPROVED: 'MR aprovado',
  DEV_MR_MERGED: 'MR aceito',
  DEV_MR_COMMENTED: 'Comentários novos no MR',
  DEV_REVIEW_REQUESTED: 'Pediram sua revisão',
  DEV_ISSUE_STUCK: 'Issue parada numa raia',
  SCHOOL_RISK: 'Matéria em risco',
  DELIVERY_UPDATE: 'Novidade numa entrega',
  VEHICLE_SHARED: 'Veículo compartilhado com você',
  VEHICLE_REMINDER: 'Manutenção, revisão ou documento',
  PRICE_ALERT: 'Preço-alvo ou queda de preço',
  DAILY_DIGEST: 'Resumo do dia',
  WEEKLY_DIGEST: 'Resumo da semana',
}

/** Modos de cada aviso; `short` é o rótulo no celular (o nome acessível é sempre o `label`). */
export const MODES: { value: NotificationMode; label: string; short: string; icon: LucideIcon }[] = [
  { value: 'IMMEDIATE', label: 'Na hora', short: 'Na hora', icon: BellRingIcon },
  { value: 'DIGEST', label: 'Só no resumo', short: 'Resumo', icon: NewspaperIcon },
  { value: 'OFF', label: 'Desligado', short: 'Desligado', icon: BellOffIcon },
]

/** Explicação dos avisos travados. */
export const LOCK_TEXT: Record<NotificationLock, string> = {
  ACCOUNT: 'Avisos de segurança e das contas conectadas sempre chegam na hora, para você não perder acesso.',
  ADMIN: 'Avisos da administração do LifePedia sempre chegam na hora (manutenção, mudanças importantes).',
}

export type ModuleMeta = { label: string; icon: LucideIcon; tone: Tone }

/** Nome, ícone e cor de um módulo (os do menu); nulo = "Conta e sistema". */
export function moduleMeta(module: AppModule | null): ModuleMeta {
  if (!module) return { label: 'Conta e sistema', icon: ShieldCheckIcon, tone: 'gray' }
  const item = NAV_SECTIONS.flatMap((section) => section.items).find((i) => i.module === module)
  return {
    label: MODULES.find((m) => m.id === module)?.label ?? module,
    icon: item?.icon ?? ShieldCheckIcon,
    tone: item?.tone ?? 'gray',
  }
}

/** Ordem dos módulos na tela (a do menu), com "Conta e sistema" no fim. */
export function moduleOrder(module: AppModule | null) {
  const index = MODULES.findIndex((m) => m.id === module)
  return index < 0 ? MODULES.length : index
}

/** "Amigos e Entregas" a partir de "FRIENDS,DELIVERIES". */
export function moduleList(modules: string | undefined) {
  const labels = (modules ?? '').split(',').filter(Boolean).map((m) => moduleMeta(m as AppModule).label)
  if (labels.length <= 1) return labels.join('')
  return `${labels.slice(0, -1).join(', ')} e ${labels[labels.length - 1]}`
}

/** Fuso deste aparelho (IANA). */
export function deviceTimeZone() {
  return Intl.DateTimeFormat().resolvedOptions().timeZone
}

/** Fusos que o navegador conhece, com os escolhidos sempre na lista. */
export function timeZones(...extra: string[]) {
  return [...new Set([...Intl.supportedValuesOf('timeZone'), 'UTC', ...extra.filter(Boolean)])].sort()
}

/** "America/Sao Paulo" a partir de "America/Sao_Paulo". */
export function zoneName(zone: string) {
  return zone.replaceAll('_', ' ')
}

/** Diferença para UTC agora ("GMT-3"), ou vazio se o navegador não souber. */
export function zoneOffset(zone: string) {
  try {
    const parts = new Intl.DateTimeFormat('en-US', { timeZone: zone, timeZoneName: 'shortOffset' }).formatToParts(new Date())
    return parts.find((p) => p.type === 'timeZoneName')?.value ?? ''
  } catch {
    return ''
  }
}

/** Padrão do app: tudo na hora, sem silêncio, resumo às 8h com todas as partes, sem o da semana (o fuso fica o escolhido). */
export function defaultSettings(timeZone: string): NotificationSettingsRequest {
  return {
    quietEnabled: false,
    quietStart: '22:00',
    quietEnd: '07:00',
    digestTime: '08:00',
    timeZone,
    modes: {},
    digestOff: [],
    weeklyEnabled: false,
    weeklyDay: 1,
    homeCard: true,
  }
}

/** "hoje às 08:00", "amanhã às 08:00", "em 27/12 às 08:00" ou "em instantes", no fuso da pessoa (meio de frase). */
export function digestWhen(at: string, timeZone: string) {
  const date = new Date(at)
  const now = new Date()
  if (date.getTime() <= now.getTime()) return 'em instantes'
  const day = new Intl.DateTimeFormat('en-CA', { timeZone, year: 'numeric', month: '2-digit', day: '2-digit' })
  const time = new Intl.DateTimeFormat('pt-BR', { timeZone, hour: '2-digit', minute: '2-digit' }).format(date)
  const target = day.format(date)
  const today = day.format(now)
  const tomorrow = day.format(new Date(now.getTime() + 24 * 60 * 60 * 1000))
  if (target === today) return `hoje às ${time}`
  if (target === tomorrow) return `amanhã às ${time}`
  const [, month, dayOfMonth] = target.split('-')
  return `em ${dayOfMonth}/${month} às ${time}`
}

/** "3 avisos" / "1 aviso". */
export function noticeCount(count: number) {
  return `${count} ${count === 1 ? 'aviso' : 'avisos'}`
}
