/** Espelha `SchoolEnrollment.Kind`. */
export type EnrollmentKind = 'UNDERGRADUATE' | 'SECOND_DEGREE' | 'MASTERS' | 'DOCTORATE' | 'SPECIALIZATION' | 'TECHNICAL' | 'OTHER'

/** Espelha `SchoolEnrollment.Scale`. */
export type Scale = 'NUMERIC' | 'CONCEPT'

/** Espelha `SchoolCourse.Category`. */
export type Category = 'MANDATORY' | 'OPTIONAL' | 'ELECTIVE' | 'COMPLEMENTARY'

/** Espelha `SchoolCourse.Status` (siglas do SIGAA). */
export type CourseStatus =
  | 'MATR' | 'APR' | 'APRN' | 'REC' | 'REP' | 'REPF' | 'REPMF' | 'REPN' | 'REPNF' | 'CANC' | 'DISP' | 'TRANC' | 'TRANS'
  | 'INCORP' | 'CUMP'

/** Espelha `SchoolAssessment.Kind`. */
export type AssessmentKind = 'EXAM' | 'ASSIGNMENT' | 'PRESENTATION' | 'QUIZ' | 'OTHER'

/** Espelha `SchoolDtos.LinkKind`. */
export type LinkKind = 'DISCORD' | 'WHATSAPP' | 'TELEGRAM' | 'CLASSROOM' | 'DRIVE' | 'MEET' | 'SITE' | 'OTHER'

export type Rules = { scale: Scale; passAverage: number; lowAverage: number; minUnit: number; minAttendance: number }

export type Hours = { mandatory: number | null; optional: number | null; complementary: number | null }

export type SchoolLink = { label: string; url: string; kind: LinkKind }

export type Unit = { label: string; grade: number | null }

/** `fromAssessments` = nota veio das provas com nota daquela unidade. */
export type UnitView = { label: string; grade: number | null; typed: number | null; fromAssessments: boolean }

/** `remaining` = faltas que ainda cabem (negativo = passou). */
export type AttendanceView = { commitmentId: string; name: string; presences: number; absences: number; remaining: number }

export type ResultView = { partial: number | null; average: number | null; outcome: CourseStatus | null; gradeRisk: boolean; absenceRisk: boolean }

export type GroupRef = { id: string; name: string }

/** Índices (MC, IRA, MCN...) e carga horária pendente lidos da tela inicial do SIGAA. */
export type Official = {
  indices: Record<string, number>
  pendingMandatory: number | null
  pendingOptional: number | null
  pendingComplementary: number | null
  totalRequired: number | null
  percent: number | null
  readOn: string | null
}

/** Uma leitura dos índices do SIGAA (a do mesmo dia substitui). */
export type OfficialPoint = { readOn: string | null; indices: Record<string, number>; percent: number | null }

export type News = { date: string; text: string }

export type Assessment = {
  id: string
  title: string
  kind: AssessmentKind
  dueDate: string | null
  dueTime: string | null
  unit: number | null
  weight: number
  grade: number | null
  taskId: string | null
  /** Entregue em (instante); nulo = pendente */
  doneAt: string | null
  /** Veio das atividades da tela inicial do SIGAA */
  fromSigaa: boolean
}

export type Course = {
  id: string
  enrollmentId: string
  period: string | null
  code: string | null
  name: string
  hours: number | null
  classCode: string | null
  category: Category
  status: CourseStatus
  attendancePercent: number | null
  average: number | null
  concept: string | null
  units: UnitView[]
  recovery: number | null
  absences: number | null
  teacher: string | null
  teacherEmail: string | null
  room: string | null
  schedule: string | null
  links: SchoolLink[]
  group: GroupRef | null
  noteFolderId: string | null
  attendance: AttendanceView | null
  result: ResultView
  next: Assessment | null
  /** Novidades da turma (SIGAA), mais nova primeiro */
  news: News[]
  /** A importação trouxe novidade que ainda não foi vista na página da matéria */
  newsUnread: boolean
}

export type CourseDetail = { course: Course; assessments: Assessment[]; enrollmentName: string; scale: Scale }

export type Enrollment = {
  id: string
  kind: EnrollmentKind
  course: string
  institution: string | null
  registration: string | null
  startPeriod: string | null
  active: boolean
  color: string
  rules: Rules
  required: Hours
  complementaryDone: number
  /** Média final ponderada pela carga horária (calculada pela API) */
  index: number | null
  currentPeriod: string | null
  courses: number
  atRisk: number
  advisor: string | null
  official: Official | null
  /** Leituras dos índices, mais antiga primeiro */
  history: OfficialPoint[]
  /** Última importação da tela inicial do SIGAA (instante) */
  sigaaReadAt: string | null
}

export type PeriodView = { period: string; average: number | null; hours: number; courses: number }

export type ProgressView = {
  mandatoryDone: number
  optionalDone: number
  complementaryDone: number
  ongoing: number
  totalDone: number
  totalRequired: number | null
  termsLeft: number | null
}

export type EnrollmentDetail = { enrollment: Enrollment; courses: Course[]; periods: PeriodView[]; progress: ProgressView }

export type SharedCourse = {
  id: string
  name: string
  code: string | null
  period: string | null
  ownerName: string
  group: GroupRef
  teacher: string | null
  teacherEmail: string | null
  room: string | null
  schedule: string | null
  links: SchoolLink[]
  upcoming: { title: string; kind: AssessmentKind; dueDate: string; dueTime: string | null }[]
}

/** Atividade pendente: atrasada (até 30 dias) ou dos próximos 7 dias, já em ordem de prazo. */
export type WeekItem = {
  id: string
  courseId: string
  courseName: string
  courseCode: string | null
  color: string
  title: string
  kind: AssessmentKind
  dueDate: string
  dueTime: string | null
  overdue: boolean
}

export type Overview = { enrollments: Enrollment[]; shared: SharedCourse[]; aiEnabled: boolean; week: WeekItem[] }

export type EnrollmentInput = {
  kind: EnrollmentKind
  course: string
  institution: string | null
  registration: string | null
  startPeriod: string | null
  active: boolean
  color: string
  rules: Rules
  required: Hours | null
  complementaryDone: number | null
  advisor: string | null
}

export type CourseInput = {
  period: string | null
  code: string | null
  name: string
  hours: number | null
  classCode: string | null
  category: Category
  status: CourseStatus
  teacher: string | null
  teacherEmail: string | null
  room: string | null
  schedule: string | null
  links: SchoolLink[]
  commitmentId: string | null
  groupId: string | null
}

export type GradesInput = {
  units: Unit[]
  recovery: number | null
  absences: number | null
  average?: number | null
  attendance?: number | null
  concept?: string | null
  status?: CourseStatus | null
}

/** Matéria lida do histórico (PDF do SIGAA no navegador ou IA). */
export type ImportCourse = {
  period: string | null
  code: string | null
  name: string
  hours: number | null
  classCode: string | null
  category: Category
  status: CourseStatus
  attendance: number | null
  average: number | null
  concept: string | null
  teacher: string | null
}

export type HistoryRead = { course: string | null; institution: string | null; required: Hours | null; courses: ImportCourse[] }

export type ImportResult = { created: number; updated: number }

export type AssessmentInput = {
  title: string
  kind: AssessmentKind
  dueDate: string | null
  dueTime: string | null
  unit: number | null
  weight: number
  grade: number | null
  createTask: boolean
  reminderMinutes: number | null
}

/** O que vai para a API depois da prévia da tela inicial do SIGAA. */
export type HomeImportInput = {
  period: string
  enrollment: { course: string | null; startPeriod: string | null; advisor: string | null } | null
  official: Omit<Official, 'readOn'> | null
  classes: {
    name: string
    room: string | null
    schedule: string | null
    meeting: { weekdays: number[]; time: string; durationMinutes: number; startDate: string; endDate: string | null } | null
    createCommitment: boolean
  }[]
  activities: {
    courseName: string
    /** Matéria escolhida na prévia (vale mais que o nome) */
    courseId: string | null
    kind: AssessmentKind
    title: string
    dueDate: string
    dueTime: string | null
    createTask: boolean
    reminderMinutes: number | null
  }[]
  news: { courseName: string; date: string; text: string }[]
  reminderMinutes: number | null
}

/**
 * `courseId` nulo = matéria nova; `conflicts` = compromissos e turmas no mesmo horário; `matched` = achou a matéria;
 * `existing` = atividade já importada; `hasTask` = a já importada tem tarefa.
 */
export type HomeImportResult = {
  classes: { name: string; courseId: string | null; hasCommitment: boolean; commitmentCreated: boolean; conflicts: string[] }[]
  activities: { courseName: string; title: string; matched: boolean; existing: boolean; hasTask: boolean; taskCreated: boolean }[]
  newsAdded: number
  coursesCreated: number
  activitiesCreated: number
  activitiesUpdated: number
  commitmentsCreated: number
}
