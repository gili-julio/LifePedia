import type { AssessmentKind } from '../types'

/** Dias, horário e período de aula para o compromisso da Frequência (dias: 1 = segunda ... 7 = domingo). */
export type Meeting = { weekdays: number[]; time: string; durationMinutes: number; startDate: string; endDate: string | null }

export type HomeClassRead = {
  name: string
  room: string | null
  /** Código do SIGAA como veio (ex.: 24T34 (10/08/2026 - 04/12/2026)) */
  code: string | null
  /** Horário para quem lê (ex.: "Seg e qua, 14:55 às 16:35 (24T34)") */
  schedule: string | null
  meeting: Meeting | null
  /** O que fica de fora do compromisso (outro horário no mesmo dia, dias extras numa parte do semestre) */
  note: string | null
}

export type HomeActivityRead = {
  courseName: string
  kind: AssessmentKind
  title: string
  dueDate: string
  dueTime: string | null
  /** Prazo tirado do título quando difere do que o SIGAA mostra (ex.: "até 03/12 às 10:00") */
  note: string | null
}

export type HomeNewsRead = { courseName: string; date: string; text: string }

export type HomeOfficial = {
  indices: Record<string, number>
  pendingMandatory: number | null
  pendingOptional: number | null
  pendingComplementary: number | null
  totalRequired: number | null
  percent: number | null
}

export type HomeRead = {
  period: string | null
  enrollment: { course: string | null; level: string | null; startPeriod: string | null; advisor: string | null }
  official: HomeOfficial | null
  classes: HomeClassRead[]
  activities: HomeActivityRead[]
  news: HomeNewsRead[]
}

/** Início de cada aula de 50 min na UFRN (M1..M6, T1..T6, N1..N4). */
const SLOT_STARTS: Record<string, string[]> = {
  M: ['07:00', '07:50', '08:55', '09:45', '10:50', '11:40'],
  T: ['13:00', '13:50', '14:55', '15:45', '16:50', '17:40'],
  N: ['18:45', '19:35', '20:35', '21:25'],
}
const CLASS_MINUTES = 50
const DAY_NAMES = ['seg', 'ter', 'qua', 'qui', 'sex', 'sáb', 'dom']
const DAY_FULL = ['segunda', 'terça', 'quarta', 'quinta', 'sexta', 'sábado', 'domingo']
const INDICES = ['MC', 'IRA', 'MCN', 'IECH', 'IEPL', 'IEA', 'IEAN', 'ISPL', 'IECHP']
const ACTIVITY_KIND: Record<string, AssessmentKind> = {
  tarefa: 'ASSIGNMENT',
  avaliação: 'EXAM',
  avaliacao: 'EXAM',
  questionário: 'QUIZ',
  questionario: 'QUIZ',
}

/** Lê o texto copiado (Ctrl + A) da tela inicial do SIGAA; erro com mensagem em pt-BR se não for essa tela. */
export function parseSigaaHome(text: string): HomeRead {
  const lines = text.split(/\r?\n/).map((l) => l.replace(/\s+$/, ''))
  const period = text.match(/Semestre atual:\s*(\d{4}\.[1-4])/)?.[1] ?? null
  const classes = parseClasses(lines)
  const activities = parseActivities(lines)
  if (!period && !classes.length && !activities.length) {
    throw new Error('Não encontrei a tela inicial do SIGAA no texto. Abra o Portal do Discente, aperte Ctrl + A, copie e cole aqui.')
  }
  return {
    period,
    enrollment: {
      course: field(lines, 'Curso'),
      level: field(lines, 'Nível'),
      startPeriod: field(lines, 'Entrada')?.match(/^\d{4}\.[1-4]$/)?.[0] ?? null,
      advisor: field(lines, 'Orientador Acadêmico'),
    },
    official: parseOfficial(lines, text),
    classes,
    activities,
    news: parseNews(lines),
  }
}

/** Traduz o código de horário do SIGAA ("24T34 (10/08/2026 - 04/12/2026), 247T34 (...)") para o compromisso. */
export function parseSchedule(code: string): { meeting: Meeting | null; schedule: string | null; note: string | null } {
  const segments = [...code.matchAll(/([^()]*?)\((\d{2})\/(\d{2})\/(\d{4})\s*-\s*(\d{2})\/(\d{2})\/(\d{4})\)/g)].map((m) => ({
    blocks: blocks(m[1]),
    start: `${m[4]}-${m[3]}-${m[2]}`,
    end: `${m[7]}-${m[6]}-${m[5]}`,
  }))
  if (!segments.length) {
    const only = blocks(code)
    if (!only.length) return { meeting: null, schedule: null, note: null }
    segments.push({ blocks: only, start: '', end: '' })
  }
  const main = segments.reduce((a, b) => (span(b) > span(a) ? b : a))
  const block = main.blocks.reduce((a, b) => (b.slots.length > a.slots.length ? b : a))
  const notes: string[] = []
  const others = main.blocks.filter((b) => b !== block)
  if (others.length) notes.push(`Só o horário ${block.code} entra na Frequência; ${others.map((b) => b.code).join(', ')} fica de fora.`)
  for (const s of segments) {
    if (s === main) continue
    const extra = s.blocks.flatMap((b) => b.days).filter((d) => !block.days.includes(d))
    if (extra.length) notes.push(`De ${br(s.start)} a ${br(s.end)} as aulas incluem ${dayList([...new Set(extra)], DAY_FULL)}, que fica de fora.`)
  }
  const starts = SLOT_STARTS[block.shift]
  const first = starts[block.slots[0] - 1]
  const last = starts[block.slots[block.slots.length - 1] - 1]
  if (!first || !last) return { meeting: null, schedule: null, note: null }
  const duration = minutes(last) + CLASS_MINUTES - minutes(first)
  const startDate = segments.map((s) => s.start).filter(Boolean).sort()[0] ?? ''
  const endDate = segments.map((s) => s.end).filter(Boolean).sort().at(-1) ?? null
  const schedule = `${capitalize(dayList(block.days))}, ${first} às ${time(minutes(first) + duration)} (${block.code})`
  return {
    meeting: startDate ? { weekdays: block.days, time: first, durationMinutes: duration, startDate, endDate } : null,
    schedule: schedule.slice(0, 80),
    note: notes.join(' ') || null,
  }
}

function parseClasses(lines: string[]): HomeClassRead[] {
  const from = lines.findIndex((l) => /^Componente Curricular\s+Local\s+Horário/i.test(l.trim()))
  if (from < 0) return []
  const result: HomeClassRead[] = []
  let current: { name: string; room: string | null; code: string | null } | null = null
  const flush = () => {
    if (!current) return
    const parsed = current.code ? parseSchedule(current.code) : { meeting: null, schedule: null, note: null }
    result.push({ name: current.name, room: current.room, code: current.code, ...parsed })
    current = null
  }
  for (const raw of lines.slice(from + 1)) {
    const line = raw.trim()
    if (!line || /^\d{4}\.[1-4]$/.test(line)) continue
    if (/^Ver turmas anteriores/i.test(line) || /^Comunidades Virtuais/i.test(line)) break
    if (/\b[2-7]+[MTN][1-6]+\b/.test(line)) {
      if (current) current.code = line
      continue
    }
    if (current && !current.room && !current.code) {
      current.room = line
      continue
    }
    flush()
    current = { name: line, room: null, code: null }
  }
  flush()
  return result
}

function parseActivities(lines: string[]): HomeActivityRead[] {
  const from = lines.findIndex((l) => /^Data\s+Atividade$/i.test(l.trim()))
  if (from < 0) return []
  const result: HomeActivityRead[] = []
  let pending: { courseName: string; dueDate: string; dueTime: string | null } | null = null
  for (const raw of lines.slice(from + 1)) {
    const line = raw.trim()
    if (/^Minhas avaliações não aparecem/i.test(line) || /^FÓRUM/i.test(line)) break
    const head = line.match(/^(?:Atividade na Semana\s+)?(\d{2})\/(\d{2})\/(\d{4})(?:\s+(\d{2}:\d{2}))?(?:\s*\(\d+\s+dias?\))?\s+(.+)$/i)
    if (head) {
      pending = { dueDate: `${head[3]}-${head[2]}-${head[1]}`, dueTime: head[4] ?? null, courseName: head[5].trim() }
      continue
    }
    const body = line.match(/^([A-Za-zÀ-ÿ]+)\s*:\s*(.+)$/)
    if (pending && body) {
      const title = body[2].trim().slice(0, 120)
      result.push({ ...pending, ...titleDeadline(title, pending.dueDate, pending.dueTime), kind: ACTIVITY_KIND[body[1].toLowerCase()] ?? 'OTHER', title })
      pending = null
    }
  }
  return result
}

/** Prazo escrito no título ("até 03/12 às 10:00") vale mais que o do SIGAA, se cair a até 31 dias dele. */
export function titleDeadline(title: string, dueDate: string, dueTime: string | null): { dueDate: string; dueTime: string | null; note: string | null } {
  const m = title.match(/at[ée]\s+(?:o\s+dia\s+)?(\d{1,2})\/(\d{1,2})(?:\/(\d{4}|\d{2}))?(?:\s*,?\s*(?:às|as)\s*(\d{1,2})(?:[:h](\d{2}))?\s*h?)?/i)
  const keep = { dueDate, dueTime, note: null }
  if (!m) return keep
  const [year, month] = dueDate.split('-').map(Number)
  const day = Number(m[1])
  const titleMonth = Number(m[2])
  let titleYear = m[3] ? Number(m[3].length === 2 ? `20${m[3]}` : m[3]) : year
  if (!m[3] && titleMonth < month - 6) titleYear++
  if (!m[3] && titleMonth > month + 6) titleYear--
  const date = new Date(Date.UTC(titleYear, titleMonth - 1, day))
  if (date.getUTCMonth() !== titleMonth - 1 || date.getUTCDate() !== day) return keep
  const iso = date.toISOString().slice(0, 10)
  const hour = m[4] ? Number(m[4]) : null
  const at = hour != null && hour < 24 ? `${String(hour).padStart(2, '0')}:${m[5] ?? '00'}` : dueTime
  if (Math.abs(date.getTime() - Date.parse(`${dueDate}T00:00:00Z`)) > 31 * 86_400_000) return keep
  if (iso === dueDate && at === dueTime) return keep
  const shown = (d: string, t: string | null) => `${br(d)}${t ? ` às ${t}` : ''}`
  return { dueDate: iso, dueTime: at, note: `Prazo do título: ${shown(iso, at)} (o SIGAA mostra ${shown(dueDate, dueTime)}).` }
}

function parseNews(lines: string[]): HomeNewsRead[] {
  const from = lines.findIndex((l) => /^Últimas Atualizações/i.test(l.trim()))
  if (from < 0) return []
  const result: HomeNewsRead[] = []
  for (let i = from + 1; i < lines.length; i++) {
    const line = lines[i].trim()
    if (/^Componente Curricular/i.test(line)) break
    const m = line.match(/^(\d{2})\/(\d{2})\/(\d{4})\s*-\s*(.+?)\s*\(\d{4}\.[1-4]\)$/)
    const next = lines[i + 1]?.trim()
    if (m && next) result.push({ date: `${m[3]}-${m[2]}-${m[1]}`, courseName: m[4], text: next.slice(0, 300) })
  }
  return result
}

function parseOfficial(lines: string[], text: string): HomeOfficial | null {
  const indices: Record<string, number> = {}
  for (const name of INDICES) {
    const value = field(lines, name)
    const number = value == null ? Number.NaN : Number(value.replace(',', '.'))
    if (Number.isFinite(number)) indices[name] = number
  }
  const hours = (label: RegExp) => {
    const m = text.match(label)
    return m ? Number(m[1]) : null
  }
  const official = {
    indices,
    pendingMandatory: hours(/CH\. Obrigatória Pendente\s+(\d+)/i),
    pendingOptional: hours(/CH\. Optativa Pendente\s+(\d+)/i),
    pendingComplementary: hours(/CH\. Complementar Pendente\s+(\d+)/i),
    totalRequired: hours(/CH\. Total Currículo\s+(\d+)/i),
    percent: hours(/(\d+)%\s*Integralizado/i),
  }
  const empty = !Object.keys(indices).length && Object.values(official).every((v) => v == null || typeof v === 'object')
  return empty ? null : official
}

/** Valor de "Rótulo:<tab>valor" ou, se vazio, da próxima linha com texto. */
function field(lines: string[], label: string): string | null {
  const pattern = new RegExp(`^${label}:\\s*(.*)$`, 'i')
  for (let i = 0; i < lines.length; i++) {
    const m = lines[i].trim().match(pattern)
    if (!m) continue
    if (m[1].trim()) return m[1].trim()
    const next = lines.slice(i + 1, i + 3).map((l) => l.trim()).find(Boolean)
    return next && !next.endsWith(':') ? next : null
  }
  return null
}

type Block = { code: string; days: number[]; shift: string; slots: number[] }

/** "24T34 7N12" → blocos com os dias (1 = segunda), o turno e as aulas. */
function blocks(text: string): Block[] {
  return [...text.matchAll(/\b([2-7]+)([MTN])([1-6]+)\b/g)].map((m) => ({
    code: m[0],
    days: [...m[1]].map((d) => Number(d) - 1),
    shift: m[2],
    slots: [...m[3]].map(Number),
  }))
}

function span(s: { start: string; end: string }) {
  return s.start && s.end ? new Date(s.end).getTime() - new Date(s.start).getTime() : 0
}

function dayList(days: number[], labels = DAY_NAMES) {
  const names = days.map((d) => labels[d - 1])
  return names.length > 1 ? `${names.slice(0, -1).join(', ')} e ${names.at(-1)}` : names[0] ?? ''
}

function capitalize(text: string) {
  return text.charAt(0).toUpperCase() + text.slice(1)
}

function br(iso: string) {
  return iso.split('-').reverse().slice(0, 2).join('/')
}

function minutes(hhmm: string) {
  const [h, m] = hhmm.split(':').map(Number)
  return h * 60 + m
}

function time(total: number) {
  return `${String(Math.floor(total / 60)).padStart(2, '0')}:${String(total % 60).padStart(2, '0')}`
}
