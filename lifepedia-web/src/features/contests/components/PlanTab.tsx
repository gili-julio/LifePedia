import { CalendarClockIcon, ListTodoIcon, Loader2Icon, PencilIcon, PlusIcon, Trash2Icon, XIcon } from 'lucide-react'
import { useState } from 'react'
import { toast } from 'sonner'
import { ConfirmDelete } from '@/components/ConfirmDelete'
import { DatePicker } from '@/components/DatePicker'
import { Button } from '@/components/ui/button'
import { Card, CardAction, CardContent, CardDescription, CardFooter, CardHeader, CardTitle } from '@/components/ui/card'
import { Field, FieldDescription, FieldGroup, FieldLabel } from '@/components/ui/field'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select'
import { Skeleton } from '@/components/ui/skeleton'
import { ApiError } from '@/lib/api'
import { formatDate } from '@/lib/format'
import { cn } from '@/lib/utils'
import { useContestOptions, useDeletePlan, useModels, usePlan, usePlanTasks, useSavePlan } from '../api'
import type { ModelView, PlanDiscipline, PlanView } from '../types'

const NONE = '__none__'
const WEIGHTS = [1, 2, 3]

/** Plano até a prova: meta diária dividida pelo peso de cada disciplina na semana, contagem regressiva e tarefas. */
export function PlanTab() {
  const plan = usePlan()
  const [editing, setEditing] = useState(false)

  if (plan.isError) return <p className="text-sm text-destructive">Não foi possível carregar o plano.</p>
  if (plan.isLoading) return <Skeleton className="h-96" />
  if (!plan.data || editing) return <PlanForm plan={plan.data ?? null} onDone={() => setEditing(false)} />
  return <PlanSummary plan={plan.data} onEdit={() => setEditing(true)} />
}

function PlanSummary({ plan, onEdit }: { plan: PlanView; onEdit: () => void }) {
  const tasks = usePlanTasks()
  const remove = useDeletePlan()
  const [deleting, setDeleting] = useState(false)
  const target = plan.week.reduce((s, w) => s + w.target, 0)
  const done = plan.week.reduce((s, w) => s + Math.min(w.done, w.target), 0)

  return (
    <Card>
      <CardHeader>
        <CardTitle>{plan.name}</CardTitle>
        <CardDescription>
          {plan.examDate ? `Prova em ${formatDate(plan.examDate)}` : 'Sem data da prova'} · meta de {plan.dailyGoal} questões por dia
        </CardDescription>
        <CardAction className="flex gap-1">
          <Button variant="ghost" size="icon-sm" aria-label="Editar plano" onClick={onEdit}><PencilIcon /></Button>
          <Button variant="ghost" size="icon-sm" aria-label="Excluir plano" onClick={() => setDeleting(true)}><Trash2Icon /></Button>
        </CardAction>
      </CardHeader>
      <CardContent className="space-y-4">
        {plan.daysLeft != null && (
          <p className="flex items-center gap-2 text-2xl font-semibold tabular-nums">
            <CalendarClockIcon className="size-6 text-cat-pink-icon" aria-hidden />
            {plan.daysLeft > 0 ? `${plan.daysLeft} dia${plan.daysLeft === 1 ? '' : 's'}` : plan.daysLeft === 0 ? 'É hoje' : 'Prova já passou'}
          </p>
        )}
        <div className="space-y-1">
          <div className="flex justify-between text-sm">
            <span className="font-medium">Semana de {formatDate(plan.weekStart)}</span>
            <span className="tabular-nums text-muted-foreground">{done} de {target}</span>
          </div>
          <div className="h-2 overflow-hidden rounded-full bg-track" aria-hidden>
            <div className="h-full rounded-full bg-cat-pink" style={{ width: `${target ? (done / target) * 100 : 0}%` }} />
          </div>
        </div>
        <ul className="divide-y text-sm">
          {plan.week.map((w) => (
            <li key={w.discipline} className="flex items-center gap-3 py-2">
              <span className="min-w-0 flex-1 truncate">{w.discipline}</span>
              <div className="hidden h-1.5 w-32 overflow-hidden rounded-full bg-track sm:block" aria-hidden>
                <div className={cn('h-full rounded-full', w.done >= w.target ? 'bg-income' : 'bg-cat-pink')}
                  style={{ width: `${w.target ? Math.min(100, (w.done / w.target) * 100) : 0}%` }} />
              </div>
              <span className={cn('w-16 shrink-0 text-right tabular-nums', w.done >= w.target && 'text-income')}>{w.done}/{w.target}</span>
            </li>
          ))}
        </ul>
      </CardContent>
      <CardFooter className="flex-wrap gap-2">
        <Button variant="outline" disabled={plan.tasksCreated || tasks.isPending}
          onClick={() => tasks.mutate(undefined, {
            onSuccess: (r) => toast.success(`${r.created} tarefa(s) criadas para a semana.`),
            onError: (e) => toast.error(e instanceof ApiError ? e.message : 'Não foi possível criar as tarefas.'),
          })}>
          {tasks.isPending ? <Loader2Icon className="animate-spin" /> : <ListTodoIcon />}
          {plan.tasksCreated ? 'Tarefas da semana criadas' : 'Criar tarefas da semana'}
        </Button>
        <p className="text-xs text-muted-foreground">Uma tarefa por disciplina, com a meta, para domingo.</p>
      </CardFooter>
      <ConfirmDelete open={deleting} onOpenChange={setDeleting} title="Excluir plano?"
        description="Some o plano e as metas; suas respostas e simulados continuam."
        onConfirm={() => remove.mutate(undefined, { onError: (e) => toast.error(e instanceof ApiError ? e.message : 'Não foi possível excluir.') })} />
    </Card>
  )
}

function PlanForm({ plan, onDone }: { plan: PlanView | null; onDone: () => void }) {
  const options = useContestOptions()
  const models = useModels()
  const save = useSavePlan()
  const [name, setName] = useState(plan?.name ?? '')
  const [modelId, setModelId] = useState(plan?.modelId ?? NONE)
  const [examDate, setExamDate] = useState<string | null>(plan?.examDate ?? null)
  const [goal, setGoal] = useState(String(plan?.dailyGoal ?? 20))
  const [disciplines, setDisciplines] = useState<PlanDiscipline[]>(plan?.disciplines ?? [])
  const [adding, setAdding] = useState('')
  const all = options.data?.disciplines.map((d) => d.value) ?? []
  const free = all.filter((d) => !disciplines.some((p) => p.name === d))

  function fromModel(id: string) {
    setModelId(id)
    const model = models.data?.find((m) => m.id === id)
    if (!model) return
    if (!name.trim()) setName(model.name)
    if (!disciplines.length) setDisciplines(weightsOf(model, all))
  }

  function submit() {
    save.mutate({ name: name.trim(), modelId: modelId === NONE ? null : modelId, examDate, dailyGoal: Number(goal), disciplines }, {
      onSuccess: () => { toast.success('Plano salvo.'); onDone() },
      onError: (e) => toast.error(e instanceof ApiError ? e.message : 'Não foi possível salvar.'),
    })
  }

  return (
    <Card>
      <CardHeader>
        <CardTitle>{plan ? 'Editar plano' : 'Plano até a prova'}</CardTitle>
        <CardDescription>Escolha a prova, a data e a meta diária; as questões da semana se dividem pelo peso de cada disciplina.</CardDescription>
      </CardHeader>
      <CardContent>
        <FieldGroup>
          <div className="grid gap-4 sm:grid-cols-2">
            <Field>
              <FieldLabel>Modelo da prova</FieldLabel>
              <Select value={modelId} onValueChange={fromModel}>
                <SelectTrigger className="w-full"><SelectValue /></SelectTrigger>
                <SelectContent>
                  <SelectItem value={NONE}>Nenhum</SelectItem>
                  {(models.data ?? []).map((m) => <SelectItem key={m.id} value={m.id}>{m.name}</SelectItem>)}
                </SelectContent>
              </Select>
            </Field>
            <Field>
              <FieldLabel htmlFor="plan-name">Nome</FieldLabel>
              <Input id="plan-name" value={name} onChange={(e) => setName(e.target.value)} maxLength={160} placeholder="Ex.: TJ-RN 2027" />
            </Field>
            <Field>
              <FieldLabel htmlFor="plan-date">Data da prova</FieldLabel>
              <DatePicker id="plan-date" value={examDate ?? ''} onChange={(v) => setExamDate(v || null)} placeholder="Ainda sem data" />
              <FieldDescription>Sem edital ainda? Deixe em branco e preencha depois.</FieldDescription>
            </Field>
            <Field>
              <FieldLabel htmlFor="plan-goal">Questões por dia</FieldLabel>
              <Input id="plan-goal" type="number" min={1} max={500} value={goal} onChange={(e) => setGoal(e.target.value)} />
            </Field>
          </div>
          <div className="space-y-2">
            <Label>Disciplinas e peso</Label>
            {disciplines.length === 0 && <p className="text-sm text-muted-foreground">Escolha um modelo ou adicione as disciplinas.</p>}
            <ul className="space-y-2">
              {disciplines.map((d) => (
                <li key={d.name} className="flex items-center gap-2 text-sm">
                  <span className="min-w-0 flex-1 truncate">{d.name}</span>
                  <Select value={String(d.weight)}
                    onValueChange={(v) => setDisciplines((ds) => ds.map((x) => (x.name === d.name ? { ...x, weight: Number(v) } : x)))}>
                    <SelectTrigger size="sm" className="w-28" aria-label={`Peso de ${d.name}`}><SelectValue /></SelectTrigger>
                    <SelectContent>{WEIGHTS.map((w) => <SelectItem key={w} value={String(w)}>Peso {w}</SelectItem>)}</SelectContent>
                  </Select>
                  <Button variant="ghost" size="icon-sm" aria-label={`Tirar ${d.name}`}
                    onClick={() => setDisciplines((ds) => ds.filter((x) => x.name !== d.name))}><XIcon /></Button>
                </li>
              ))}
            </ul>
            {free.length > 0 && disciplines.length < 20 && (
              <div className="flex gap-2">
                <Select value={adding} onValueChange={setAdding}>
                  <SelectTrigger size="sm" className="min-w-0 flex-1" aria-label="Disciplina para adicionar"><SelectValue placeholder="Adicionar disciplina" /></SelectTrigger>
                  <SelectContent>{free.map((d) => <SelectItem key={d} value={d}>{d}</SelectItem>)}</SelectContent>
                </Select>
                <Button variant="outline" size="sm" disabled={!adding}
                  onClick={() => { setDisciplines((ds) => [...ds, { name: adding, weight: 1 }]); setAdding('') }}><PlusIcon /> Adicionar</Button>
              </div>
            )}
          </div>
        </FieldGroup>
      </CardContent>
      <CardFooter className="justify-end gap-2">
        {plan && <Button variant="outline" onClick={onDone}>Cancelar</Button>}
        <Button onClick={submit} disabled={save.isPending || !name.trim() || !disciplines.length}>
          {save.isPending && <Loader2Icon className="animate-spin" />} Salvar plano
        </Button>
      </CardFooter>
    </Card>
  )
}

/** Disciplinas do modelo com peso pelo número de questões (as de mais questões pesam mais). */
function weightsOf(model: ModelView, known: string[]): PlanDiscipline[] {
  const byName = new Map<string, number>()
  for (const b of model.blocks) {
    const names = b.disciplines.filter((d) => known.includes(d))
    for (const d of names.length ? names : b.disciplines) byName.set(d, (byName.get(d) ?? 0) + b.count / Math.max(1, b.disciplines.length))
  }
  const max = Math.max(...byName.values(), 1)
  return [...byName.entries()].slice(0, 20).map(([name, n]) => ({ name, weight: Math.max(1, Math.round((n / max) * 3)) }))
}
