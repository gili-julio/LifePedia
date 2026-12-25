import {
  BriefcaseIcon,
  CalendarCheck2Icon,
  CarIcon,
  GraduationCapIcon,
  ListTodoIcon,
  NotebookPenIcon,
  PackageIcon,
  TrophyIcon,
  UsersIcon,
  WalletIcon,
  type LucideIcon,
} from 'lucide-react'
import type { Tone } from '@/lib/tones'
import type { Retrospective } from './types'

const integer = new Intl.NumberFormat('pt-BR')
const decimal = new Intl.NumberFormat('pt-BR', { minimumFractionDigits: 1, maximumFractionDigits: 2 })
const monthName = new Intl.DateTimeFormat('pt-BR', { month: 'long', timeZone: 'UTC' })

export function formatCount(value: number) {
  return integer.format(value)
}

export function formatDecimal(value: number) {
  return decimal.format(value)
}

/** Nome do mês de um `yyyy-MM` (sem fuso). */
export function monthLabel(yearMonth: string) {
  const [y, m] = yearMonth.split('-').map(Number)
  return monthName.format(new Date(Date.UTC(y, m - 1, 15)))
}

function plural(count: number, one: string, many: string) {
  return count === 1 ? one : many
}

/** Linha de detalhe; `money` = valor em reais (vira `R$ ••••` com os valores ocultos). */
export type Detail = { label: string; value: string } | { label: string; money: number; sign?: '+' | '−' }

export type BlockKey =
  | 'tasks' | 'contests' | 'finance' | 'vehicles' | 'school' | 'attendance' | 'notes' | 'deliveries' | 'groups' | 'achievements'

/**
 * Bloco da retrospectiva: o número grande nunca é dinheiro. `anonymous` = número e legenda sem nomes (categoria, curso),
 * usados na imagem compartilhada por padrão; ausente quando a legenda já não tem nomes.
 */
export type RetroBlock = {
  key: BlockKey
  title: string
  to: string
  icon: LucideIcon
  tone: Tone
  value: string
  label: string
  anonymous?: { value: string; label: string }
  details: Detail[]
}

/** Blocos com dados, na ordem de destaque (o primeiro é o destaque do ano). */
export function buildBlocks(r: Retrospective): RetroBlock[] {
  const blocks: RetroBlock[] = []
  const { tasks, contests, finance, vehicles, school, attendance, notes, deliveries, groups, achievements } = r

  if (tasks) {
    const details: Detail[] = []
    if (tasks.groupDone > 0) details.push({ label: 'Em grupos', value: formatCount(tasks.groupDone) })
    if (tasks.bestMonth) {
      const best = tasks.byMonth[Number(tasks.bestMonth.slice(5)) - 1]
      details.push({ label: 'Mês mais produtivo', value: `${monthLabel(tasks.bestMonth)} (${formatCount(best)})` })
    }
    if (tasks.habit) {
      details.push({ label: `Maior sequência: ${tasks.habit.title}`, value: `${formatCount(tasks.habit.best)} ${plural(tasks.habit.best, 'dia', 'dias')}` })
    }
    const habitDays = `${formatCount(tasks.habitDays)}\u00a0${plural(tasks.habitDays, 'dia', 'dias')} de hábito`
    blocks.push(tasks.done > 0
      ? { key: 'tasks', title: 'Tarefas', to: '/tarefas', icon: ListTodoIcon, tone: 'blue', value: formatCount(tasks.done),
        label: `${plural(tasks.done, 'tarefa concluída', 'tarefas concluídas')}${tasks.habitDays > 0 ? ` e ${habitDays}` : ''}`,
        details }
      : tasks.habitDays > 0
        ? { key: 'tasks', title: 'Tarefas', to: '/tarefas?aba=habitos', icon: ListTodoIcon, tone: 'blue',
          value: formatCount(tasks.habitDays), label: plural(tasks.habitDays, 'dia de hábito feito', 'dias de hábito feitos'), details }
        : { key: 'tasks', title: 'Tarefas', to: '/tarefas?aba=habitos', icon: ListTodoIcon, tone: 'blue',
          value: formatCount(tasks.habit?.best ?? 0), label: 'dias seguidos no seu melhor hábito', details })
  }

  if (contests) {
    const details: Detail[] = []
    if (contests.rate != null) details.push({ label: 'Acertos', value: `${formatCount(contests.correct)} (${contests.rate}%)` })
    if (contests.essays > 0) details.push({ label: 'Discursivas corrigidas', value: formatCount(contests.essays) })
    if (contests.attempts > 0) details.push({ label: 'Simulados terminados', value: formatCount(contests.attempts) })
    blocks.push(contests.answered > 0
      ? { key: 'contests', title: 'Concursos', to: '/escola/concursos', icon: BriefcaseIcon, tone: 'pink',
        value: formatCount(contests.answered), label: plural(contests.answered, 'questão resolvida', 'questões resolvidas'), details }
      : { key: 'contests', title: 'Concursos', to: '/escola/concursos', icon: BriefcaseIcon, tone: 'pink',
        value: formatCount(contests.essays + contests.attempts), label: 'discursivas e simulados', details })
  }

  if (finance) {
    const details: Detail[] = [
      { label: 'Ganhos', money: finance.income, sign: '+' },
      { label: 'Gastos', money: finance.expense, sign: '−' },
    ]
    if (finance.invested > 0) details.push({ label: 'Investido', money: finance.invested })
    details.push({ label: 'Saldo do ano', money: Math.abs(finance.balance), sign: finance.balance < 0 ? '−' : '+' })
    const top = finance.categories[0]
    const saved = finance.savedPercent
    blocks.push({
      key: 'finance', title: 'Financeiro', to: '/financeiro', icon: WalletIcon, tone: 'teal',
      value: saved != null ? `${Math.abs(saved)}%` : top ? `${top.percent}%` : formatCount(finance.entries),
      label: saved != null
        ? saved >= 0 ? 'dos ganhos sobraram no ano' : 'a mais de gastos do que de ganhos'
        : top ? `dos gastos foram em ${top.name}` : plural(finance.entries, 'lançamento no ano', 'lançamentos no ano'),
      anonymous: saved == null && top ? { value: `${top.percent}%`, label: 'dos gastos na maior categoria' } : undefined,
      details,
    })
  }

  if (vehicles) {
    const details: Detail[] = []
    if (vehicles.fuelUps > 0) {
      details.push({ label: 'Abastecimentos', value: `${formatCount(vehicles.fuelUps)} (${formatDecimal(vehicles.liters)} L)` })
    }
    if (vehicles.spent > 0) details.push({ label: 'Gasto com veículos', money: vehicles.spent })
    blocks.push(vehicles.km > 0
      ? { key: 'vehicles', title: 'Veículos', to: '/veiculos', icon: CarIcon, tone: 'yellow', value: formatCount(vehicles.km),
        label: 'km rodados', details }
      : { key: 'vehicles', title: 'Veículos', to: '/veiculos', icon: CarIcon, tone: 'yellow', value: formatCount(vehicles.fuelUps),
        label: plural(vehicles.fuelUps, 'abastecimento', 'abastecimentos'), details })
  }

  if (school) {
    const details: Detail[] = [{ label: 'Matérias no ano', value: formatCount(school.courses) }]
    if (school.passed > 0) details.push({ label: 'Aprovadas', value: `${formatCount(school.passed)} (${formatCount(school.hours)} h)` })
    if (school.index != null) details.push({ label: 'Índice até o fim do ano', value: formatDecimal(school.index) })
    blocks.push(school.average != null
      ? { key: 'school', title: 'Escola', to: '/escola', icon: GraduationCapIcon, tone: 'orange', value: formatDecimal(school.average),
        label: `de média no ano em ${school.course}`, anonymous: { value: formatDecimal(school.average), label: 'de média no ano' }, details }
      : { key: 'school', title: 'Escola', to: '/escola', icon: GraduationCapIcon, tone: 'orange', value: formatCount(school.courses),
        label: `${plural(school.courses, 'matéria', 'matérias')} em ${school.course}`,
        anonymous: { value: formatCount(school.courses), label: plural(school.courses, 'matéria no ano', 'matérias no ano') }, details })
  }

  if (attendance) {
    const details: Detail[] = [
      { label: 'Presenças', value: formatCount(attendance.present) },
      { label: 'Faltas', value: formatCount(attendance.absent) },
    ]
    if (attendance.canceled > 0) details.push({ label: 'Sem aula', value: formatCount(attendance.canceled) })
    blocks.push({
      key: 'attendance', title: 'Frequência', to: '/frequencia', icon: CalendarCheck2Icon, tone: 'blue',
      value: attendance.rate != null ? `${attendance.rate}%` : formatCount(attendance.canceled),
      label: attendance.rate != null ? 'de presença nos compromissos' : 'dias sem aula marcados',
      details,
    })
  }

  if (notes) {
    blocks.push({ key: 'notes', title: 'Notas', to: '/notas', icon: NotebookPenIcon, tone: 'yellow', value: formatCount(notes.created),
      label: plural(notes.created, 'nota criada', 'notas criadas'), details: [] })
  }

  if (deliveries) {
    blocks.push({
      key: 'deliveries', title: 'Entregas', to: '/entregas', icon: PackageIcon, tone: 'yellow',
      value: formatCount(deliveries.delivered),
      label: plural(deliveries.delivered, 'entrega recebida', 'entregas recebidas'),
      details: [{ label: 'Acompanhadas no ano', value: formatCount(deliveries.tracked) }],
    })
  }

  if (groups) {
    const details: Detail[] = [{ label: 'Grupos hoje', value: formatCount(groups.total) }]
    if (groups.messages > 0 && groups.joined > 0) details.unshift({ label: 'Grupos novos', value: formatCount(groups.joined) })
    blocks.push(groups.messages > 0
      ? { key: 'groups', title: 'Grupos', to: '/grupos', icon: UsersIcon, tone: 'pink', value: formatCount(groups.messages),
        label: plural(groups.messages, 'mensagem nos grupos', 'mensagens nos grupos'), details }
      : { key: 'groups', title: 'Grupos', to: '/grupos', icon: UsersIcon, tone: 'pink', value: formatCount(groups.joined),
        label: plural(groups.joined, 'grupo novo', 'grupos novos'), details })
  }

  if (achievements) {
    blocks.push({ key: 'achievements', title: 'Conquistas', to: '/amigos?aba=conquistas', icon: TrophyIcon, tone: 'pink',
      value: formatCount(achievements.unlocked),
      label: plural(achievements.unlocked, 'nível de conquista alcançado', 'níveis de conquista alcançados'), details: [] })
  }

  return blocks
}
