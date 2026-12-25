import {
  CalendarClockIcon,
  CarIcon,
  FlameIcon,
  GraduationCapIcon,
  ListTodoIcon,
  PackageIcon,
  ReceiptTextIcon,
  type LucideIcon,
} from 'lucide-react'
import type { AppModule } from '@/features/auth/types'
import { STATUS_LABEL } from '@/features/deliveries/labels'
import type { DeliveryStatus } from '@/features/deliveries/types'
import { ASSESSMENT_LABEL } from '@/features/school/labels'
import type { AssessmentKind } from '@/features/school/types'
import type { Tone } from '@/lib/tones'
import type { DigestItem, DigestItemKind, DigestSection } from './types'

export type SectionMeta = {
  label: string
  /** Texto curto das preferências ("o que entra") */
  hint: string
  icon: LucideIcon
  tone: Tone
  /** Espelha `DigestSection.modules()`: todos escondidos = a parte some */
  modules: AppModule[]
  /** Nome no texto do aviso (singular, plural), como em `PushTexts` */
  count: [string, string]
}

/** Partes do resumo na ordem da API (`DigestSection`), com a cor do módulo de onde vêm. */
export const SECTIONS: Record<DigestSection, SectionMeta> = {
  TASKS: { label: 'Tarefas', hint: 'Tarefas do dia, com o horário', icon: ListTodoIcon, tone: 'blue', modules: ['TASKS'], count: ['tarefa', 'tarefas'] },
  HABITS: { label: 'Hábitos', hint: 'Hábitos para marcar no dia', icon: FlameIcon, tone: 'blue', modules: ['TASKS'], count: ['hábito', 'hábitos'] },
  EVENTS: {
    label: 'Agenda e compromissos',
    hint: 'Eventos da agenda conectada e compromissos da Frequência',
    icon: CalendarClockIcon,
    tone: 'blue',
    modules: ['AGENDA', 'ATTENDANCE'],
    count: ['compromisso', 'compromissos'],
  },
  BILLS: {
    label: 'Contas e fixos',
    hint: 'Fixos de despesa que vencem hoje e nos próximos 3 dias (o aviso nunca mostra valores)',
    icon: ReceiptTextIcon,
    tone: 'teal',
    modules: ['FINANCE'],
    count: ['conta vencendo', 'contas vencendo'],
  },
  DELIVERIES: {
    label: 'Entregas',
    hint: 'Entregas com previsão para o dia ou com novidade',
    icon: PackageIcon,
    tone: 'yellow',
    modules: ['DELIVERIES'],
    count: ['entrega', 'entregas'],
  },
  SCHOOL: {
    label: 'Escola',
    hint: 'Aulas, provas e entregas das matérias',
    icon: GraduationCapIcon,
    tone: 'orange',
    modules: ['SCHOOL'],
    count: ['item da Escola', 'itens da Escola'],
  },
  VEHICLES: {
    label: 'Veículos',
    hint: 'Documentos e revisões com data',
    icon: CarIcon,
    tone: 'yellow',
    modules: ['VEHICLES'],
    count: ['lembrete de veículo', 'lembretes de veículo'],
  },
}

export const SECTION_ORDER = Object.keys(SECTIONS) as DigestSection[]

/** Ordem das partes no texto do aviso (espelha `PushTexts.PART_LABELS`). */
const TEXT_ORDER: DigestSection[] = ['EVENTS', 'TASKS', 'HABITS', 'BILLS', 'SCHOOL', 'DELIVERIES', 'VEHICLES']
const MAX_PARTS = 3

/** Dias da semana ISO (1 = segunda). */
export const WEEKDAYS = ['Segunda', 'Terça', 'Quarta', 'Quinta', 'Sexta', 'Sábado', 'Domingo'].map((label, i) => ({ value: i + 1, label }))

/** "segunda-feira", "sábado" (meio de frase). */
export function weekdayName(day: number) {
  const label = WEEKDAYS[day - 1]?.label.toLowerCase() ?? ''
  return day <= 5 ? `${label}-feira` : label
}

/** A parte some das preferências quando todos os módulos dela estão escondidos. */
export function sectionVisible(section: DigestSection, hidden: ReadonlySet<AppModule>) {
  return SECTIONS[section].modules.some((m) => !hidden.has(m))
}

/** "3 compromissos", "1 conta vencendo" e "mais 2 itens" (espelha `PushTexts.partTexts`). */
export function partTexts(parts: string | undefined) {
  const counts = new Map<string, number>()
  for (const pair of (parts ?? '').split(',')) {
    const [key, value] = pair.split(':')
    if (key && value) counts.set(key, Number(value) || 0)
  }
  const texts: string[] = []
  let rest = 0
  for (const section of TEXT_ORDER) {
    const n = counts.get(section) ?? 0
    if (n <= 0) continue
    if (texts.length < MAX_PARTS) texts.push(`${n} ${SECTIONS[section].count[n === 1 ? 0 : 1]}`)
    else rest += n
  }
  if (rest > 0) texts.push(`mais ${rest} ${rest === 1 ? 'item' : 'itens'}`)
  return texts
}

/** "a, b e c". */
export function joinParts(items: string[]) {
  if (!items.length) return 'nada novo'
  if (items.length === 1) return items[0]
  return `${items.slice(0, -1).join(', ')} e ${items[items.length - 1]}`
}

/** Link do item do resumo (cada tipo abre a tela de onde veio). */
export function itemLink(item: DigestItem) {
  const id = encodeURIComponent(item.refId)
  const parent = item.parentId ? encodeURIComponent(item.parentId) : null
  switch (item.kind) {
    case 'TASK':
    case 'HABIT':
      return parent ? `/grupos/${parent}?aba=tarefas&tarefa=${id}` : `/tarefas?tarefa=${id}`
    case 'EVENT':
      return '/agenda'
    case 'COMMITMENT':
      return '/frequencia'
    case 'CLASS':
    case 'ASSESSMENT':
      return parent ? `/escola/materias/${parent}` : '/escola'
    case 'BILL':
      return '/financeiro/fixos'
    case 'DELIVERY':
      return `/entregas/${id}`
    case 'VEHICLE_DOCUMENT':
    case 'VEHICLE_REVISION':
      return parent ? `/veiculos/${parent}` : '/veiculos'
  }
}

/** Complemento do item, sem dado sensível: situação da entrega, tipo da avaliação, veículo. */
export function itemDetail(item: DigestItem) {
  if (!item.detail) return item.kind === 'CLASS' ? 'Aula' : null
  if (item.kind === 'DELIVERY') return STATUS_LABEL[item.detail as DeliveryStatus] ?? null
  if (item.kind === 'ASSESSMENT') return ASSESSMENT_LABEL[item.detail as AssessmentKind] ?? null
  if (item.kind === 'VEHICLE_REVISION') return `Revisão · ${item.detail}`
  return item.detail
}

/** Itens com vencimento: sem horário mostram "Vence ..." em vez de "Dia todo". */
const DUE_KINDS: ReadonlySet<DigestItemKind> = new Set(['BILL', 'VEHICLE_DOCUMENT', 'VEHICLE_REVISION'])

/** Item com valor a pagar (fixo de despesa, documento do veículo): o valor leva "−". */
export function isPayable(item: DigestItem) {
  return item.amount !== null && (item.kind === 'BILL' || item.kind === 'VEHICLE_DOCUMENT')
}

/**
 * Quando: "09:30", "Vence hoje", "Vence dom. 27/12", "qua. 30/12 · 19:00" ou "Dia todo".
 * @param day dia do resumo (o que é dele não repete a data)
 * @param grouped já está sob o cabeçalho do dia (semana)
 */
export function itemWhen(item: DigestItem, day: string, grouped = false) {
  const due = DUE_KINDS.has(item.kind)
  let date: string | null
  if (grouped) date = due ? 'Vence' : null
  else if (item.date === day) date = due ? 'Vence hoje' : null
  else date = due ? `Vence ${shortDay(item.date)}` : shortDay(item.date)
  const parts = [date, item.time].filter(Boolean)
  if (parts.length) return parts.join(' · ')
  return item.kind === 'HABIT' && !grouped ? 'Hoje' : 'Dia todo'
}

export type RepeatedItem = { item: DigestItem; when: string }
export type DayGroup = { date: string; items: DigestItem[] }

/**
 * Semana: o que se repete (mesmo item e horário em 2 dias ou mais) uma vez só, com os dias ("Todo dia às 19:00"), e o
 * resto agrupado por dia, na ordem da API.
 * @param days quantos dias tem o período (7 = "Todo dia")
 */
export function groupWeek(items: DigestItem[], days: number) {
  const byKey = new Map<string, DigestItem[]>()
  for (const item of items) {
    const key = `${item.kind}|${item.refId}|${item.time ?? ''}`
    byKey.set(key, [...(byKey.get(key) ?? []), item])
  }
  const repeated: RepeatedItem[] = []
  const groups = new Map<string, DigestItem[]>()
  const seen = new Set<string>()
  for (const item of items) {
    const key = `${item.kind}|${item.refId}|${item.time ?? ''}`
    const same = byKey.get(key) ?? []
    if (same.length > 1) {
      if (seen.has(key)) continue
      seen.add(key)
      const dates = [...new Set(same.map((i) => i.date))].sort()
      const list = joinParts(dates.map(weekdayShort))
      const label = dates.length >= days ? 'Todo dia' : list.charAt(0).toUpperCase() + list.slice(1)
      repeated.push({ item, when: item.time ? `${label} às ${item.time}` : label })
      continue
    }
    groups.set(item.date, [...(groups.get(item.date) ?? []), item])
  }
  const byDay: DayGroup[] = [...groups.entries()].sort(([a], [b]) => a.localeCompare(b)).map(([date, list]) => ({ date, items: list }))
  return { repeated, byDay }
}

/** "seg." a partir de "2026-12-28". */
function weekdayShort(iso: string) {
  return shortDay(iso).split(' ')[0]
}

/** "seg. 28/12" a partir de "2026-12-28" (texto, sem fuso). */
export function shortDay(iso: string) {
  const [year, month, day] = iso.split('-').map(Number)
  const weekday = new Date(Date.UTC(year, month - 1, day)).toLocaleDateString('pt-BR', { weekday: 'short', timeZone: 'UTC' })
  return `${weekday} ${String(day).padStart(2, '0')}/${String(month).padStart(2, '0')}`
}
