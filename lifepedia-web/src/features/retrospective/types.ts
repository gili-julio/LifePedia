/** Espelha `RetrospectiveDtos` da API. Bloco nulo = módulo escondido no perfil ou sem nada no ano. */
export type Retrospective = {
  year: number
  /** Do mais novo ao mais antigo (do cadastro da conta até o atual) */
  years: number[]
  /** yyyy-MM-dd */
  from: string
  /** Último dia contado (hoje, se o ano não acabou) */
  to: string
  complete: boolean
  finance: RetroFinance | null
  tasks: RetroTasks | null
  notes: { created: number } | null
  attendance: RetroAttendance | null
  school: RetroSchool | null
  contests: RetroContests | null
  vehicles: RetroVehicles | null
  deliveries: { delivered: number; tracked: number } | null
  achievements: { unlocked: number } | null
  groups: { joined: number; total: number; messages: number } | null
}

export type RetroFinance = {
  income: number
  /** Sem investimento */
  expense: number
  invested: number
  balance: number
  /** Saldo / ganhos (para baixo, nunca 0 ou 100 se não for exato), nulo sem ganhos */
  savedPercent: number | null
  entries: number
  /** Até 5, da maior para a menor; `percent` = parte dos gastos */
  categories: { name: string; color: string; total: number; percent: number }[]
}

export type RetroTasks = {
  /** Tarefas concluídas, sem os hábitos */
  done: number
  groupDone: number
  /** Dias de hábito marcados como feitos */
  habitDays: number
  /** Tarefas por mês (sem hábitos), 12 posições, janeiro primeiro */
  byMonth: number[]
  /** yyyy-MM */
  bestMonth: string | null
  habit: { title: string; best: number } | null
}

export type RetroAttendance = { present: number; absent: number; canceled: number; rate: number | null }

export type RetroSchool = {
  course: string
  courses: number
  passed: number
  hours: number
  average: number | null
  index: number | null
}

export type RetroContests = { answered: number; correct: number; rate: number | null; essays: number; attempts: number }

export type RetroVehicles = { km: number; fuelUps: number; liters: number; spent: number }
