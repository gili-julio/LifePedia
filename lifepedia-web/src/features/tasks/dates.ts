import { formatDate } from '@/lib/format'
import type { Priority, RepeatRule } from './types'

const pad = (n: number) => String(n).padStart(2, '0')

function toDate(iso: string) {
  const [y, m, d] = iso.split('-').map(Number)
  return new Date(y, m - 1, d)
}

function toIso(date: Date) {
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`
}

export function addDays(iso: string, days: number) {
  const date = toDate(iso)
  date.setDate(date.getDate() + days)
  return toIso(date)
}

/** Próxima segunda depois de `iso`. */
export function nextMonday(iso: string) {
  return addDays(iso, 8 - isoWeekday(iso))
}

/** 1 = segunda ... 7 = domingo. */
export function isoWeekday(iso: string) {
  return toDate(iso).getDay() || 7
}

export const WEEKDAYS_SHORT = ['seg', 'ter', 'qua', 'qui', 'sex', 'sáb', 'dom']
const WEEKDAYS_LONG = ['segunda', 'terça', 'quarta', 'quinta', 'sexta', 'sábado', 'domingo']

/** "Hoje", "Amanhã", "Ontem" ou "qua, 01/10". */
export function dayLabel(iso: string, today: string) {
  if (iso === today) return 'Hoje'
  if (iso === addDays(today, 1)) return 'Amanhã'
  if (iso === addDays(today, -1)) return 'Ontem'
  return `${WEEKDAYS_SHORT[isoWeekday(iso) - 1]}, ${formatDate(iso).slice(0, 5)}`
}

/** "3ª terça" do dia (5ª vira "última", como na API). */
export function nthWeekday(iso: string) {
  const nth = Math.floor((toDate(iso).getDate() - 1) / 7) + 1
  const name = WEEKDAYS_LONG[isoWeekday(iso) - 1]
  return nth >= 5 ? `última ${name}` : `${nth}ª ${name}`
}

export const UNIT_LABEL: Record<RepeatRule['unit'], [string, string]> = {
  DAY: ['dia', 'dias'],
  WEEK: ['semana', 'semanas'],
  MONTH: ['mês', 'meses'],
  YEAR: ['ano', 'anos'],
}

/** Texto da regra: "Toda semana: seg, qua", "Todo mês no dia 10", "3 dias após concluir"... */
export function describeRepeat(rule: RepeatRule, start: string | null) {
  const [one, many] = UNIT_LABEL[rule.unit]
  let text = rule.interval === 1
    ? `${rule.unit === 'WEEK' ? 'Toda' : 'Todo'} ${one}`
    : `A cada ${rule.interval} ${many}`
  if (rule.fromCompletion) {
    text = `${rule.interval} ${rule.interval === 1 ? one : many} após concluir`
  } else if (rule.unit === 'WEEK' && rule.weekdays.length) {
    text += `: ${rule.weekdays.map((d) => WEEKDAYS_SHORT[d - 1]).join(', ')}`
  } else if (rule.unit === 'MONTH' && start) {
    if (rule.monthMode === 'LAST_DAY') text += ' no último dia'
    else if (rule.monthMode === 'WEEKDAY') text += ` na ${nthWeekday(start)}`
    else text += ` no dia ${Number(start.slice(8))}`
  } else if (rule.unit === 'YEAR' && start) {
    text += ` em ${formatDate(start).slice(0, 5)}`
  }
  if (rule.until) text += ` · até ${formatDate(rule.until)}`
  if (rule.count) text += ` · ${rule.count} ${rule.count === 1 ? 'vez' : 'vezes'}`
  return text
}

/** "09:30 · 45 min" / "09:30 · 1h30". */
export function formatTime(time: string | null, minutes: number | null) {
  if (!time) return null
  if (!minutes) return time
  const h = Math.floor(minutes / 60)
  const m = minutes % 60
  return `${time} · ${h ? `${h}h${m ? pad(m) : ''}` : `${m} min`}`
}

export const PRIORITY_LABEL: Record<Priority, string> = {
  NONE: 'Nenhuma',
  LOW: 'Baixa',
  MEDIUM: 'Média',
  HIGH: 'Alta',
}

/** Cor da marca de prioridade (borda do círculo, bandeira): baixa azul, média amarela, alta vermelho de status; nunca em texto nem sozinha (sempre com o rótulo). */
export const PRIORITY_COLOR: Record<Priority, string | null> = {
  NONE: null,
  LOW: 'var(--cat-blue)',
  MEDIUM: 'var(--cat-yellow)',
  HIGH: 'var(--expense)',
}

/** "Prioridade alta" (para leitor de tela e dica); sem prioridade, nada. */
export function priorityText(priority: Priority) {
  return priority === 'NONE' ? null : `Prioridade ${PRIORITY_LABEL[priority].toLowerCase()}`
}

/** Opções de lembrete (minutos antes do horário; a API aceita até 30 dias). */
export const REMINDERS: { minutes: number; label: string }[] = [
  { minutes: 0, label: 'Na hora' },
  { minutes: 5, label: '5 min antes' },
  { minutes: 15, label: '15 min antes' },
  { minutes: 30, label: '30 min antes' },
  { minutes: 60, label: '1 hora antes' },
  { minutes: 1440, label: '1 dia antes' },
  { minutes: 7 * 1440, label: '7 dias antes' },
  { minutes: 15 * 1440, label: '15 dias antes' },
  { minutes: 30 * 1440, label: '30 dias antes' },
]

export function reminderLabel(minutes: number) {
  return REMINDERS.find((r) => r.minutes === minutes)?.label ?? `${minutes} min antes`
}

/** Segunda-feira da semana de `iso`. */
export function mondayOf(iso: string) {
  return addDays(iso, 1 - isoWeekday(iso))
}

/** "09:30" → minutos desde 0h. */
export function toMinutes(time: string) {
  const [h, m] = time.split(':').map(Number)
  return h * 60 + m
}

/** Minutos desde 0h → "09:30" (24:00 vira "24:00"). */
export function fromMinutes(minutes: number) {
  return `${pad(Math.floor(minutes / 60))}:${pad(minutes % 60)}`
}

/** Fim do bloco ("09:30" + 45 → "10:15"), sem passar da meia-noite. */
export function endTime(time: string, minutes: number) {
  return fromMinutes(Math.min(toMinutes(time) + minutes, 24 * 60))
}
