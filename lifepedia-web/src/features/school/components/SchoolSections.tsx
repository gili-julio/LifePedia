import { BriefcaseIcon, GraduationCapIcon } from 'lucide-react'
import { NavLink } from 'react-router'
import { cn } from '@/lib/utils'

const SECTIONS = [
  { to: '/escola', label: 'Faculdade', icon: GraduationCapIcon, end: true },
  { to: '/escola/concursos', label: 'Concursos', icon: BriefcaseIcon, end: false },
]

/** Troca entre as duas partes da Escola: faculdade (SIGAA) e concursos. */
export function SchoolSections() {
  return (
    <nav aria-label="Partes da Escola" className="inline-flex rounded-lg border bg-card p-1 text-sm">
      {SECTIONS.map(({ to, label, icon: Icon, end }) => (
        <NavLink key={to} to={to} end={end}
          className={({ isActive }) => cn(
            'flex items-center gap-1.5 rounded-md px-3 py-1.5 font-medium outline-none transition-colors focus-visible:ring-[3px] focus-visible:ring-ring/50',
            isActive ? 'bg-brand-soft text-brand-soft-foreground' : 'text-muted-foreground hover:text-foreground',
          )}>
          <Icon className="size-4" aria-hidden /> {label}
        </NavLink>
      ))}
    </nav>
  )
}
