import { BookOpenCheckIcon, CalendarClockIcon, ClipboardListIcon, PlayIcon, RepeatIcon } from 'lucide-react'
import { Link, useSearchParams } from 'react-router'
import { PageHeader } from '@/components/PageHeader'
import { ScrollTabsList } from '@/components/ScrollTabsList'
import { Button } from '@/components/ui/button'
import { Tabs, TabsContent, TabsTrigger } from '@/components/ui/tabs'
import { useAuth } from '@/features/auth/auth-context'
import { SchoolSections } from '@/features/school/components/SchoolSections'
import { useContestSummary } from '../api'
import { AdminTab } from '../components/AdminTab'
import { AttemptsTab } from '../components/AttemptsTab'
import { PlanTab } from '../components/PlanTab'
import { QuestionsTab } from '../components/QuestionsTab'
import { ReviewTab } from '../components/ReviewTab'
import { StatsTab } from '../components/StatsTab'

const TABS = [
  { value: 'questoes', label: 'Questões' },
  { value: 'simulados', label: 'Simulados' },
  { value: 'revisao', label: 'Revisão' },
  { value: 'desempenho', label: 'Desempenho' },
  { value: 'plano', label: 'Plano' },
] as const

/** Concursos: banco de questões, simulados no modelo da banca, revisão dos erros, desempenho, plano e a base (admin). */
export function ContestsPage() {
  const { user } = useAuth()
  const [params, setParams] = useSearchParams()
  const admin = !!user?.admin
  const tabs = admin ? [...TABS, { value: 'base', label: 'Base' } as const] : TABS
  const tab = tabs.some((t) => t.value === params.get('aba')) ? params.get('aba')! : 'questoes'
  const select = (v: string) => setParams((p) => { p.set('aba', v); return p }, { replace: true })
  const summary = useContestSummary()
  const s = summary.data

  return (
    <div className="space-y-6">
      <PageHeader title="Concursos" description="Questões de provas, inéditas e geradas, simulados no modelo da banca e correção de discursivas pela IA." />
      <SchoolSections />

      {s && (
        <div className="flex flex-wrap items-center gap-2 text-sm">
          <span className="flex items-center gap-1.5 rounded-md border px-3 py-1.5">
            <BookOpenCheckIcon className="size-4 text-cat-pink-icon" aria-hidden />
            Hoje <strong className="tabular-nums">{s.today}/{s.dailyGoal}</strong>
          </span>
          {s.reviewsDue > 0 && (
            <button type="button" onClick={() => select('revisao')} className="flex items-center gap-1.5 rounded-md border px-3 py-1.5 hover:bg-muted/50">
              <RepeatIcon className="size-4 text-expense" aria-hidden /> {s.reviewsDue} para revisar
            </button>
          )}
          {s.plan?.daysLeft != null && s.plan.daysLeft >= 0 && (
            <span className="flex items-center gap-1.5 rounded-md border px-3 py-1.5">
              <CalendarClockIcon className="size-4 text-cat-pink-icon" aria-hidden /> {s.plan.daysLeft} dias para {s.plan.name}
            </span>
          )}
          {s.openAttemptId && (
            <Button asChild size="sm"><Link to={`/escola/concursos/simulados/${s.openAttemptId}`}><PlayIcon /> Continuar simulado</Link></Button>
          )}
        </div>
      )}

      <Tabs value={tab} onValueChange={select}>
        <ScrollTabsList value={tab}>
          {tabs.map((t) => (
            <TabsTrigger key={t.value} value={t.value}>
              {t.value === 'base' && <ClipboardListIcon aria-hidden />}{t.label}
              {t.value === 'revisao' && !!s?.reviewsDue && <span className="text-xs text-expense tabular-nums">{s.reviewsDue}</span>}
            </TabsTrigger>
          ))}
        </ScrollTabsList>
        <TabsContent value="questoes" className="pt-2"><QuestionsTab /></TabsContent>
        <TabsContent value="simulados" className="pt-2"><AttemptsTab /></TabsContent>
        <TabsContent value="revisao" className="pt-2"><ReviewTab /></TabsContent>
        <TabsContent value="desempenho" className="pt-2"><StatsTab /></TabsContent>
        <TabsContent value="plano" className="pt-2"><PlanTab /></TabsContent>
        {admin && <TabsContent value="base" className="pt-2"><AdminTab /></TabsContent>}
      </Tabs>
    </div>
  )
}
