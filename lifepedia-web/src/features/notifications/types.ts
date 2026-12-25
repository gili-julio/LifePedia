import type { AppModule } from '@/features/auth/types'

/** Espelha `NotificationType` da API; tipo novo = texto novo em `notification-content.tsx`. */
export type NotificationType =
  | 'GROUP_INVITE'
  | 'MEMBER_ACCOUNT_DELETED'
  | 'TASK_ASSIGNED'
  | 'TASK_TURN'
  | 'TASK_COMPLETED'
  | 'TASK_COMMENT'
  | 'TASK_OVERDUE'
  | 'TASK_REMINDER'
  | 'FRIEND_REQUEST'
  | 'FRIEND_ACCEPTED'
  | 'FINANCING_DUE'
  | 'FINANCING_COST_DUE'
  | 'IMPORT_READY'
  | 'IMPORT_FAILED'
  | 'SYSTEM_MESSAGE'
  | 'ARCHITECTURE_SHARED'
  | 'ARCHITECTURE_COMMENT'
  | 'INTEGRATION_FAILED'
  | 'INTEGRATION_EXPIRING'
  | 'DEV_PIPELINE_FAILED'
  | 'DEV_MR_APPROVED'
  | 'DEV_MR_MERGED'
  | 'DEV_MR_COMMENTED'
  | 'DEV_REVIEW_REQUESTED'
  | 'DEV_ISSUE_STUCK'
  | 'DELIVERY_UPDATE'
  | 'VEHICLE_SHARED'
  | 'VEHICLE_REMINDER'
  | 'CARD_REMINDER'
  | 'PRICE_ALERT'
  | 'SCHOOL_RISK'
  | 'DAILY_DIGEST'
  | 'WEEKLY_DIGEST'

export type AppNotification = {
  id: string
  type: NotificationType
  /** Parâmetros do texto, gravados no envio */
  data: Record<string, string>
  groupId: string | null
  /** Imagem do grupo, se houver */
  imageUrl: string | null
  read: boolean
  /** Guardada no horário de silêncio: aparece no sino sem aviso na tela */
  held: boolean
  createdAt: string
}

/** Espelha `NotificationMode` da API. */
export type NotificationMode = 'IMMEDIATE' | 'DIGEST' | 'OFF'

/** Por que o tipo não muda (espelha `NotificationType.Lock`; `SYSTEM` não aparece nas preferências). */
export type NotificationLock = 'ACCOUNT' | 'ADMIN'

export type TypeSetting = {
  type: NotificationType
  /** Módulo do aviso; nulo nos travados */
  module: AppModule | null
  mode: NotificationMode
  lock: NotificationLock | null
}

/** Espelha `notification.digest.DigestSection`: partes do resumo do dia que dá para tirar. */
export type DigestSection = 'TASKS' | 'HABITS' | 'EVENTS' | 'BILLS' | 'DELIVERIES' | 'SCHOOL' | 'VEHICLES'

/** Espelha `NotificationSettingsDtos.SettingsResponse`; horários em "HH:mm" no fuso `timeZone`. */
export type NotificationSettings = {
  quietEnabled: boolean
  quietStart: string
  quietEnd: string
  digestTime: string
  timeZone: string
  types: TypeSetting[]
  /** Próximo resumo do dia: quando (no fuso da pessoa) e quantos avisos guardados */
  /** `at` = quando aparece no sino (fim do silêncio se `quiet`) */
  next: { at: string; count: number; quiet: boolean }
  /** Partes tiradas do resumo do dia */
  digestOff: DigestSection[]
  weeklyEnabled: boolean
  /** Dia do resumo da semana: 1 = segunda a 7 = domingo */
  weeklyDay: number
  /** Cartão "Seu dia" no Início */
  homeCard: boolean
  /** Próximo resumo da semana (nulo com ele desligado) */
  nextWeekly: { at: string; quiet: boolean } | null
}

export type NotificationSettingsRequest = Omit<NotificationSettings, 'types' | 'next' | 'nextWeekly'> & {
  modes: Partial<Record<NotificationType, NotificationMode>>
}

/** Espelha `DigestItem.Kind`: define o link e o ícone do item. */
export type DigestItemKind =
  | 'TASK'
  | 'HABIT'
  | 'EVENT'
  | 'COMMITMENT'
  | 'CLASS'
  | 'BILL'
  | 'DELIVERY'
  | 'ASSESSMENT'
  | 'VEHICLE_DOCUMENT'
  | 'VEHICLE_REVISION'

/** Espelha `notification.digest.DigestItem` (calculado na hora, nada é guardado). */
export type DigestItem = {
  section: DigestSection
  module: AppModule
  kind: DigestItemKind
  refId: string
  /** Grupo da tarefa, matéria da avaliação/aula ou veículo */
  parentId: string | null
  title: string
  /** yyyy-MM-dd */
  date: string
  /** "HH:mm" no fuso da pessoa; nulo = sem horário */
  time: string | null
  /** Só fixos e documentos de veículo; mostrar sempre pelo "ocultar valores" */
  amount: number | null
  /** Situação da entrega, tipo da avaliação ou nome do veículo */
  detail: string | null
}

/** Espelha `WeekRecapQueries.WeekRecap`; nulo = módulo escondido. */
export type WeekRecap = {
  from: string
  to: string
  tasksDone: number | null
  habitsDone: number | null
  notesCreated: number | null
  questions: number | null
  correct: number | null
  spent: number | null
  monthSpent: number | null
}

/** Espelha `DigestDtos.DigestResponse`. */
export type DigestView = {
  /** Nulo em "hoje" e "esta semana" (não geram aviso) */
  id: string | null
  kind: 'DAY' | 'WEEK'
  from: string
  to: string
  createdAt: string | null
  read: boolean
  /** Avisos guardados que entraram no resumo */
  count: number
  groups: { module: AppModule | null; items: AppNotification[] }[]
  sections: { section: DigestSection; total: number; items: DigestItem[] }[]
  recap: WeekRecap | null
  /** Avisos esperando o próximo resumo (só em "hoje") */
  pending: number
  homeCard: boolean
}
