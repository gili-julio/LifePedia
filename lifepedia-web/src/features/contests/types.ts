/** Espelho de `contest/ContestDtos`, `ContestQuestion` e `ContestRules` da API. */

export type Kind = 'MULTIPLE_CHOICE' | 'TRUE_FALSE' | 'ESSAY'
export type Origin = 'EXAM' | 'ORIGINAL' | 'GENERATED'
export type Status = 'PUBLISHED' | 'DRAFT'
export type Difficulty = 'EASY' | 'MEDIUM' | 'HARD'
export type Mine = 'ALL' | 'NEW' | 'WRONG' | 'RIGHT'
export type QuestionSort = 'exam' | 'recent' | 'difficulty' | 'random'

export type OptionItem = { letter: string; text: string }
export type Criterion = { name: string; points: number }

export type ExamRef = {
  id: string
  board: string
  boardName: string | null
  agency: string
  agencyName: string | null
  role: string | null
  year: number
  name: string
  examUrl: string | null
  answersUrl: string | null
}

/** `lockedAttemptId`: simulado em andamento com a questão (gabarito só depois de terminar) */
export type MyState = {
  answered: number
  lastCorrect: boolean | null
  lastAnswer: string | null
  inReview: boolean
  essayDone: boolean
  lockedAttemptId: string | null
}

export type QuestionView = {
  id: string
  kind: Kind
  origin: Origin
  status: Status
  difficulty: Difficulty
  discipline: string
  subjects: string[]
  supportText: string | null
  statement: string
  options: OptionItem[]
  number: number | null
  exam: ExamRef | null
  style: string | null
  sourceNote: string | null
  cancelled: boolean
  outdated: boolean
  maxLines: number | null
  maxPoints: number | null
  answersCount: number
  correctRate: number | null
  mine: MyState | null
}

export type Reveal = {
  answer: string | null
  explanation: string | null
  expectedAnswer: string | null
  criteria: Criterion[]
  distribution: Record<string, number> | null
}

export type AnswerResult = { correct: boolean; reveal: Reveal; reviewDue: string | null }

export type Facet = { value: string; count: number }
export type Options = {
  disciplines: Facet[]
  subjects: Record<string, Facet[]>
  boards: Facet[]
  years: number[]
  exams: ExamRef[]
  total: number
  essays: number
}

export type CriterionScore = { name: string; score: number; max: number; comment: string | null }
export type EssayFeedback = { criteria: CriterionScore[]; strengths: string[]; missing: string[]; summary: string | null }
export type EssayView = {
  id: string
  questionId: string
  text: string
  score: number
  maxPoints: number
  feedback: EssayFeedback
  createdAt: string
}
export type EssayQuota = { enabled: boolean; unlimited: boolean; dayUsed: number; dayLimit: number; monthUsed: number; monthLimit: number }
export type EssayResult = { essay: EssayView; reveal: Reveal; quota: EssayQuota }
/** `revealLocked`: questão num simulado em andamento, gabarito só depois de terminar */
export type QuestionDetail = { question: QuestionView; reveal: Reveal | null; essays: EssayView[]; quota: EssayQuota; revealLocked: boolean }

export type QuestionFilter = {
  discipline?: string
  subject?: string
  difficulty?: Difficulty
  kind?: Kind
  origin?: Origin
  board?: string
  year?: number
  examId?: string
  q?: string
  mine?: Mine
  sort?: QuestionSort
}

export type BlockView = { label: string; disciplines: string[]; count: number; minCorrect: number | null; available: number }
export type ModelView = {
  id: string
  name: string
  board: string
  description: string | null
  durationMinutes: number
  penalty: boolean
  blocks: BlockView[]
  essays: number
  essayPoints: number
  essayMin: number | null
  minCorrect: number | null
  essaysAvailable: number
}

export type CustomBlock = { disciplines: string[]; count: number }
export type AttemptInput = {
  modelId?: string
  name?: string
  blocks?: CustomBlock[]
  essays?: number
  durationMinutes?: number
  penalty?: boolean
  kind?: Kind | null
  difficulty?: Difficulty | null
  onlyNew?: boolean
}
export type ItemUpdate = { answer?: string | null; marked?: boolean; essayText?: string | null }

export type ItemView = {
  id: string
  position: number
  block: string
  question: QuestionView
  answer: string | null
  marked: boolean
  essayText: string | null
  correct: boolean | null
  reveal: Reveal | null
  essay: EssayView | null
}

export type BlockResult = { label: string; total: number; answered: number; correct: number; minCorrect: number | null; passed: boolean }
export type Result = {
  blocks: BlockResult[]
  total: number
  answered: number
  correct: number
  wrong: number
  objectiveScore: number
  essayScore: number
  essayMax: number
  essays: number
  essaysCorrected: number
  score: number
  maxScore: number
  passed: boolean | null
  failed: string[]
}

export type AttemptSummary = {
  id: string
  name: string
  modelId: string | null
  startedAt: string
  deadline: string
  finishedAt: string | null
  questions: number
  answered: number
  result: Result | null
}

export type AttemptDetail = {
  id: string
  name: string
  modelId: string | null
  durationMinutes: number
  penalty: boolean
  startedAt: string
  deadline: string
  finishedAt: string | null
  now: string
  /** Quando a resposta chegou (relógio do aparelho), para o cronômetro seguir o servidor. */
  receivedAt?: number
  items: ItemView[]
  result: Result | null
  warnings: string[]
  quota: EssayQuota
}

export type DisciplineStat = { discipline: string; answered: number; correct: number; rate: number }
export type SubjectStat = { discipline: string; subject: string; answered: number; correct: number; rate: number }
export type WeekStat = { week: string; answered: number; correct: number }
export type Stats = {
  days: number
  answered: number
  correct: number
  rate: number | null
  today: number
  dailyGoal: number
  streak: number
  disciplines: DisciplineStat[]
  weak: SubjectStat[]
  weeks: WeekStat[]
  reviewsDue: number
  essays: number
  essayRate: number | null
}

export type ReviewItem = { question: QuestionView; stage: number; dueOn: string }
export type Reviews = { due: number; upcoming: number; items: ReviewItem[] }

export type PlanDiscipline = { name: string; weight: number }
export type PlanInput = { name: string; modelId: string | null; examDate: string | null; dailyGoal: number; disciplines: PlanDiscipline[] }
export type WeekGoal = { discipline: string; target: number; done: number }
export type PlanView = {
  id: string
  name: string
  modelId: string | null
  examDate: string | null
  daysLeft: number | null
  dailyGoal: number
  disciplines: PlanDiscipline[]
  weekStart: string
  week: WeekGoal[]
  tasksCreated: boolean
}
export type Summary = { today: number; dailyGoal: number; reviewsDue: number; plan: PlanView | null; openAttemptId: string | null }

export type AdminQuestion = {
  question: QuestionView
  reveal: Reveal
  baseDifficulty: Difficulty
  difficultySet: boolean
  createdAt: string
}
export type QuestionInput = {
  kind: Kind
  discipline: string
  subjects: string[]
  supportText: string | null
  statement: string
  options: OptionItem[]
  answer: string | null
  explanation: string | null
  expectedAnswer: string | null
  criteria: Criterion[]
  maxLines: number | null
  difficulty: Difficulty
  cancelled: boolean
  outdated: boolean
  sourceNote: string | null
}
export type ImportResult = { created: number; updated: number; skipped: number; exams: number; warnings: string[] }
export type GenerateInput = { kind: Kind; discipline: string; subject: string | null; difficulty: Difficulty; board: string; count: number }
export type Settings = {
  essayDayLimit: number
  essayMonthLimit: number
  corrections24h: number
  corrections30d: number
  aiEnabled: boolean
  published: number
  drafts: number
  essays: number
  unclassified: number
}
