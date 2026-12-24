import { CheckCheckIcon, FlameIcon, PenLineIcon, TargetIcon } from 'lucide-react'
import { useState } from 'react'
import { Bar, BarChart, CartesianGrid, XAxis, YAxis } from 'recharts'
import { StatCard } from '@/components/StatCard'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { ChartContainer, ChartLegend, ChartLegendContent, ChartTooltip, ChartTooltipContent, type ChartConfig } from '@/components/ui/chart'
import { Skeleton } from '@/components/ui/skeleton'
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table'
import { Tabs, TabsList, TabsTrigger } from '@/components/ui/tabs'
import { formatDate } from '@/lib/format'
import { cn } from '@/lib/utils'
import { useStats } from '../api'
import type { DisciplineStat } from '../types'

const PERIODS = [7, 30, 90, 365]
const config = {
  correct: { label: 'Acertos', color: 'var(--income)' },
  wrong: { label: 'Erros', color: 'var(--expense)' },
} satisfies ChartConfig

/** Desempenho: acertos no período, sequência, semanas, por disciplina e os assuntos mais fracos. */
export function StatsTab() {
  const [days, setDays] = useState(30)
  const stats = useStats(days)
  const s = stats.data

  return (
    <div className="space-y-4">
      <Tabs value={String(days)} onValueChange={(v) => setDays(Number(v))}>
        <TabsList>
          {PERIODS.map((p) => <TabsTrigger key={p} value={String(p)}>{p === 365 ? '1 ano' : `${p} dias`}</TabsTrigger>)}
        </TabsList>
      </Tabs>
      {stats.isError ? <p className="text-sm text-destructive">Não foi possível carregar o desempenho.</p>
        : !s ? <Skeleton className="h-96" />
        : (
          <>
            <div className="grid grid-cols-2 gap-3 lg:grid-cols-4">
              <StatCard label="Acerto" tone="data" accent="pink" icon={TargetIcon} hint={`${s.correct} de ${s.answered} questões`}>
                {s.rate == null ? '-' : `${s.rate}%`}
              </StatCard>
              <StatCard label="Hoje" tone={s.today >= s.dailyGoal ? 'income' : 'data'} accent="pink" icon={CheckCheckIcon} hint={`Meta: ${s.dailyGoal} por dia`}>
                {s.today}
              </StatCard>
              <StatCard label="Sequência" tone="data" accent="pink" icon={FlameIcon} hint="Dias seguidos resolvendo">
                {s.streak} dia{s.streak === 1 ? '' : 's'}
              </StatCard>
              <StatCard label="Discursivas" tone="data" accent="pink" icon={PenLineIcon} hint={s.essayRate == null ? 'Nenhuma corrigida' : `Nota média: ${s.essayRate}% dos pontos`}>
                {s.essays}
              </StatCard>
            </div>

            <Card>
              <CardHeader>
                <CardTitle>Últimas 12 semanas</CardTitle>
                <CardDescription>Questões resolvidas por semana.</CardDescription>
              </CardHeader>
              <CardContent>
                <ChartContainer config={config} className="aspect-auto h-56 w-full">
                  <BarChart data={s.weeks.map((w) => ({ ...w, wrong: w.answered - w.correct, label: formatDate(w.week).slice(0, 5) }))}
                    margin={{ top: 8, left: 4, right: 8 }}>
                    <CartesianGrid vertical={false} strokeDasharray="3 3" />
                    <XAxis dataKey="label" tickLine={false} axisLine={false} tickMargin={8} minTickGap={8} />
                    <YAxis tickLine={false} axisLine={false} width={32} allowDecimals={false} />
                    <ChartTooltip cursor={{ fill: 'var(--muted)', opacity: 0.5 }} content={<ChartTooltipContent />} />
                    <ChartLegend content={<ChartLegendContent />} />
                    <Bar dataKey="correct" stackId="a" fill="var(--color-correct)" maxBarSize={32} />
                    <Bar dataKey="wrong" stackId="a" fill="var(--color-wrong)" radius={[4, 4, 0, 0]} maxBarSize={32} />
                  </BarChart>
                </ChartContainer>
              </CardContent>
            </Card>

            <div className="grid gap-4 lg:grid-cols-2">
              <Card>
                <CardHeader>
                  <CardTitle>Por disciplina</CardTitle>
                  <CardDescription>No período escolhido.</CardDescription>
                </CardHeader>
                <CardContent>
                  {s.disciplines.length === 0 ? <p className="text-sm text-muted-foreground">Resolva questões para ver aqui.</p> : (
                    <Table>
                      <TableHeader>
                        <TableRow><TableHead>Disciplina</TableHead><TableHead className="text-right">Questões</TableHead><TableHead className="w-40">Acerto</TableHead></TableRow>
                      </TableHeader>
                      <TableBody>
                        {s.disciplines.map((d) => <DisciplineRow key={d.discipline} stat={d} />)}
                      </TableBody>
                    </Table>
                  )}
                </CardContent>
              </Card>
              <Card>
                <CardHeader>
                  <CardTitle>Assuntos para reforçar</CardTitle>
                  <CardDescription>Menor acerto, com pelo menos 3 respostas.</CardDescription>
                </CardHeader>
                <CardContent>
                  {s.weak.length === 0 ? <p className="text-sm text-muted-foreground">Ainda sem dados suficientes.</p> : (
                    <ul className="divide-y text-sm">
                      {s.weak.map((w) => (
                        <li key={`${w.discipline}|${w.subject}`} className="flex items-center justify-between gap-2 py-2">
                          <span className="min-w-0">
                            <span className="block truncate">{w.subject}</span>
                            <span className="block truncate text-xs text-muted-foreground">{w.discipline}</span>
                          </span>
                          <span className="shrink-0 text-right text-xs tabular-nums">
                            <span className={cn('block font-medium', w.rate < 50 ? 'text-expense' : 'text-foreground')}>{w.rate}%</span>
                            <span className="text-muted-foreground">{w.correct}/{w.answered}</span>
                          </span>
                        </li>
                      ))}
                    </ul>
                  )}
                </CardContent>
              </Card>
            </div>
          </>
        )}
    </div>
  )
}

function DisciplineRow({ stat: d }: { stat: DisciplineStat }) {
  return (
    <TableRow>
      <TableCell className="max-w-48 truncate">{d.discipline}</TableCell>
      <TableCell className="text-right tabular-nums">{d.answered}</TableCell>
      <TableCell>
        <div className="flex items-center gap-2">
          <div className="h-1.5 flex-1 overflow-hidden rounded-full bg-track" aria-hidden>
            <div className="h-full rounded-full bg-cat-pink" style={{ width: `${d.rate}%` }} />
          </div>
          <span className="w-9 text-right text-xs tabular-nums">{d.rate}%</span>
        </div>
      </TableCell>
    </TableRow>
  )
}
