import type { Difficulty, EssayQuota, Kind, Mine, Origin, QuestionSort, QuestionView } from './types'

export const DIFFICULTY_LABEL: Record<Difficulty, string> = { EASY: 'Fácil', MEDIUM: 'Média', HARD: 'Difícil' }
export const DIFFICULTY_TONE: Record<Difficulty, string> = {
  EASY: 'bg-income/15 text-income-text',
  MEDIUM: 'bg-warning/15 text-warning-text',
  HARD: 'bg-expense/15 text-expense',
}
export const KIND_LABEL: Record<Kind, string> = { MULTIPLE_CHOICE: 'Múltipla escolha', TRUE_FALSE: 'Certo ou errado', ESSAY: 'Discursiva' }
export const ORIGIN_LABEL: Record<Origin, string> = { EXAM: 'Prova', ORIGINAL: 'Inédita', GENERATED: 'Gerada pelo LifePedia' }
export const MINE_LABEL: Record<Mine, string> = { ALL: 'Todas', NEW: 'Não resolvidas', WRONG: 'Errei', RIGHT: 'Acertei' }
export const SORT_LABEL: Record<QuestionSort, string> = {
  exam: 'Por prova', recent: 'Mais novas', difficulty: 'Mais fáceis primeiro', random: 'Aleatória do dia',
}
export const TRUE_FALSE_OPTIONS = [{ letter: 'C', text: 'Certo' }, { letter: 'E', text: 'Errado' }]
export const BOARDS = ['FGV', 'CESPE/CEBRASPE', 'FCC', 'VUNESP', 'CESGRANRIO', 'IBFC', 'IDECAN', 'COMPERVE']

/** De onde veio: "FGV · TJ-RN · 2023 · Analista · Questão 12", ou a nota da questão inédita/gerada. */
export function sourceLabel(q: QuestionView) {
  if (q.exam) {
    const parts = [q.exam.board, q.exam.agency, String(q.exam.year), q.exam.role ?? q.exam.name]
    return parts.filter(Boolean).join(' · ') + (q.number != null ? ` · Questão ${q.number}` : '')
  }
  return q.sourceNote ?? ORIGIN_LABEL[q.origin] + (q.style ? ` (estilo ${q.style})` : '')
}

export function formatPoints(value: number | null | undefined) {
  if (value == null) return '-'
  return value.toLocaleString('pt-BR', { maximumFractionDigits: 2 })
}

export function answerLabel(kind: Kind, answer: string | null) {
  if (!answer) return '-'
  if (answer === 'X') return 'Anulada'
  if (kind === 'TRUE_FALSE') return answer === 'C' ? 'Certo' : 'Errado'
  return answer
}

/** Minutos em "4 h 30 min". */
export function formatDuration(minutes: number) {
  const h = Math.floor(minutes / 60)
  const m = minutes % 60
  return [h ? `${h} h` : '', m ? `${m} min` : ''].filter(Boolean).join(' ') || '0 min'
}

/** Segundos em "01:23:45". */
export function formatClock(seconds: number) {
  const s = Math.max(0, Math.floor(seconds))
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${pad(Math.floor(s / 3600))}:${pad(Math.floor((s % 3600) / 60))}:${pad(s % 60)}`
}

/** Quantas correções ainda dá para pedir. */
export function quotaText(quota: EssayQuota) {
  if (!quota.enabled) return 'A correção pela IA não está ligada neste servidor.'
  if (quota.unlimited) return 'Admin: correções sem limite por pessoa.'
  return `Correções pela IA: ${quota.dayUsed} de ${quota.dayLimit} hoje · ${quota.monthUsed} de ${quota.monthLimit} em 30 dias.`
}

export function canCorrect(quota: EssayQuota) {
  return quota.enabled && (quota.unlimited || (quota.dayUsed < quota.dayLimit && quota.monthUsed < quota.monthLimit))
}

/** Linhas da folha: cada parágrafo ocupa ao menos uma, com ~70 caracteres por linha. */
export function estimateLines(text: string) {
  if (!text.trim()) return 0
  return text.split('\n').reduce((sum, p) => sum + Math.max(1, Math.ceil(p.length / 70)), 0)
}
