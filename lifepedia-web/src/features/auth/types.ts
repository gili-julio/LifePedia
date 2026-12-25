export type User = {
  id: string
  name: string
  /** Sem @; nulo em contas antigas até completarem o perfil */
  username: string | null
  email: string
  /** Nula sem foto; traz `?v=` (versão) */
  imageUrl: string | null
  createdAt: string
  /** false = falta dado obrigatório; o app leva ao perfil */
  profileComplete: boolean
  googleLinked: boolean
  /** false = conta criada pelo Google, entra só por ele */
  hasPassword: boolean
  /** Aceitou a versão vigente dos Termos e da Política (`LegalGate` pede quando false) */
  termsAccepted: boolean
  /** Acesso ao painel `/admin` (a API confere de novo em cada chamada) */
  admin: boolean
  /** Menu só com ícones (computador), módulos escondidos do menu e do Início e cartões do Início; valem em todos os aparelhos */
  preferences: { sidebarIcons: boolean; hiddenModules: AppModule[]; homeLayout?: HomeLayoutView }
}

/** Cartões do Início vindos da API (`HomeLayout`): `order` completa, `hidden` escondidos; id desconhecido é ignorado no front. */
export type HomeLayoutView = { order: string[]; hidden: string[]; custom: boolean }

/** Espelha `AppModule` da API. */
export type AppModule = 'FINANCE' | 'FINANCING' | 'TASKS' | 'AGENDA' | 'ATTENDANCE' | 'NOTES' | 'GROUPS' | 'FRIENDS'
  | 'ARCHITECTURE' | 'DEV' | 'DELIVERIES' | 'VEHICLES' | 'PRICES' | 'SCHOOL'

/** O token fica no cookie, não no corpo. */
export type AuthResponse = {
  expiresAt: string
  /** "Lembrar de mim": cookie persistente */
  remember: boolean
  user: User
  /** Login com Google que vinculou uma conta com senha: a senha foi apagada e os outros aparelhos saíram */
  passwordRemoved?: boolean
  /** O dono comprovado do e-mail assumiu a conta: o Google vinculado antes e os outros aparelhos saíram */
  googleReplaced?: boolean
}

export type LoginRequest = {
  email: string
  password: string
  remember?: boolean
}

export type RegisterRequest = Omit<LoginRequest, 'remember'> & {
  name: string
  username: string
  /** Caixa "Li e aceito" do cadastro (obrigatória) */
  acceptTerms: boolean
}

/** Configuração pública da tela de login; sem `googleClientId` não há botão do Google. */
export type AuthConfig = { googleClientId: string | null }

export type ProfileRequest = { name: string; username: string }

/** Trocar a senha (`currentPassword`) ou criar, em conta sem senha (`googleCredential` recente da conta vinculada). */
export type PasswordChangeRequest = { currentPassword?: string; newPassword: string; googleCredential?: string }

/** Outras sessões abertas (outros aparelhos ou navegadores). */
export type SessionsInfo = { others: number }
