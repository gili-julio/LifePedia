import { HeartPulseIcon, type LucideIcon, TargetIcon, WalletIcon } from 'lucide-react'
import type { ReactNode } from 'react'
import { Logo } from '@/components/Logo'
import { TONE_CLASS, type Tone } from '@/lib/tones'
import { cn } from '@/lib/utils'
import { LegalLinks } from '@/features/legal/LegalLinks'

const highlights: { icon: LucideIcon; tone: Tone; title: string; text: string }[] = [
  { icon: WalletIcon, tone: 'teal', title: 'Finanças', text: 'Ganhos e despesas fixas, lançamentos do dia a dia e o saldo do mês.' },
  { icon: TargetIcon, tone: 'gray', title: 'Metas', text: 'Em breve: objetivos pessoais acompanhados de perto.' },
  { icon: HeartPulseIcon, tone: 'gray', title: 'Saúde e rotina', text: 'Em breve: hábitos, consultas e tudo que importa.' },
]

export function AuthLayout({ children }: { children: ReactNode }) {
  return (
    <div className="grid min-h-svh lg:grid-cols-2">
      <aside className="hidden flex-col justify-between border-r bg-sidebar p-10 lg:flex">
        <Logo className="text-lg" />
        <div className="max-w-md space-y-8">
          <div className="space-y-3">
            <h1 className="text-3xl font-semibold tracking-tight">Sua vida inteira, organizada num só lugar.</h1>
            <p className="text-muted-foreground">
              O LifePedia centraliza seus dados pessoais para você enxergar o todo e decidir melhor.
            </p>
          </div>
          <ul className="space-y-5">
            {highlights.map(({ icon: Icon, tone, title, text }) => (
              <li key={title} className="flex gap-3">
                <span className={cn('flex size-9 shrink-0 items-center justify-center rounded-lg', TONE_CLASS[tone].soft)}>
                  <Icon className={cn('size-4', TONE_CLASS[tone].icon)} aria-hidden />
                </span>
                <div>
                  <p className="font-medium">{title}</p>
                  <p className="text-sm text-muted-foreground">{text}</p>
                </div>
              </li>
            ))}
          </ul>
        </div>
        <p className="text-xs text-muted-foreground">© {new Date().getFullYear()} LifePedia</p>
      </aside>
      <main className="flex flex-col items-center justify-center gap-8 p-6">
        <Logo className="text-lg lg:hidden" />
        <div className="w-full max-w-sm">{children}</div>
        <LegalLinks />
      </main>
    </div>
  )
}
