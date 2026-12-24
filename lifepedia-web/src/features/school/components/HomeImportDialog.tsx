import { CalendarPlusIcon, ClipboardPasteIcon, Loader2Icon, TriangleAlertIcon } from 'lucide-react'
import { useEffect, useState, type ReactNode } from 'react'
import { toast } from 'sonner'
import { DialogBody, DialogScrollContent } from '@/components/DialogLayout'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Checkbox } from '@/components/ui/checkbox'
import { Dialog, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { Label } from '@/components/ui/label'
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select'
import { Textarea } from '@/components/ui/textarea'
import { ApiError } from '@/lib/api'
import { formatDate, todayIso } from '@/lib/format'
import { useEnrollment, useImportHome, usePreviewHome } from '../api'
import { parseSigaaHome, type HomeRead } from '../import/sigaa-home'
import { ASSESSMENT_LABEL, formatGrade, isOngoing } from '../labels'
import type { Enrollment, HomeImportInput, HomeImportResult } from '../types'

type Props = { open: boolean; onOpenChange: (open: boolean) => void; enrollment: Enrollment }

const REMINDERS = [
  { value: 'none', label: 'Sem lembrete', minutes: null },
  { value: '60', label: '1 hora antes', minutes: 60 },
  { value: '180', label: '3 horas antes', minutes: 180 },
  { value: '1440', label: '1 dia antes', minutes: 1440 },
  { value: '2880', label: '2 dias antes', minutes: 2880 },
]
const DEFAULT_REMINDER = '1440'

/** Matéria escolhida na prévia: `id:<uuid>` (já cadastrada) ou `name:<turma>` (criada por esta importação). */
type Choice = string

/** Tela inicial do SIGAA colada: atividades viram provas e trabalhos, turmas ganham sala e horário, vínculo ganha os índices. */
export function HomeImportDialog({ open, onOpenChange, enrollment }: Props) {
  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogScrollContent className="sm:max-w-2xl">
        {open && <HomeImport enrollment={enrollment} onDone={() => onOpenChange(false)} />}
      </DialogScrollContent>
    </Dialog>
  )
}

function HomeImport({ enrollment, onDone }: { enrollment: Enrollment; onDone: () => void }) {
  const [read, setRead] = useState<HomeRead | null>(null)
  if (read) return <Review enrollment={enrollment} read={read} onBack={() => setRead(null)} onDone={onDone} />
  return <Paste onRead={setRead} onCancel={onDone} />
}

function Paste({ onRead, onCancel }: { onRead: (read: HomeRead) => void; onCancel: () => void }) {
  const [text, setText] = useState('')
  const [error, setError] = useState<string | null>(null)
  const canPaste = typeof navigator !== 'undefined' && !!navigator.clipboard?.readText

  function read(value: string) {
    try {
      const result = parseSigaaHome(value)
      if (!result.period) throw new Error('Não achei o "Semestre atual" no texto. Copie a tela inicial inteira (Ctrl + A).')
      onRead(result)
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Não foi possível ler o texto.')
    }
  }

  async function pasteAndRead() {
    try {
      const value = await navigator.clipboard.readText()
      if (!value.trim()) throw new Error('empty')
      setText(value)
      read(value)
    } catch {
      setError('Não consegui ler a área de transferência. Cole na caixa abaixo (Ctrl + V) e toque em Ler.')
    }
  }

  return (
    <>
      <DialogHeader>
        <DialogTitle>Colar a tela inicial do SIGAA</DialogTitle>
        <DialogDescription>
          No Portal do Discente, aperte Ctrl + A e copie. O texto é lido no seu navegador; só vai para o app o que você marcar na
          próxima tela.
        </DialogDescription>
      </DialogHeader>
      <DialogBody>
        {canPaste && (
          <Button type="button" className="w-full" onClick={() => void pasteAndRead()}>
            <ClipboardPasteIcon /> Colar da área de transferência e ler
          </Button>
        )}
        <Textarea aria-label="Texto da tela inicial do SIGAA" value={text} rows={canPaste ? 6 : 10} className="text-base md:text-sm"
          placeholder={canPaste ? 'Ou cole aqui o texto da tela inicial...' : 'Cole aqui o texto da tela inicial...'}
          onChange={(e) => { setText(e.target.value); setError(null) }} />
        {error && <p className="text-sm text-destructive" role="alert">{error}</p>}
      </DialogBody>
      <DialogFooter>
        <Button variant="outline" onClick={onCancel}>Cancelar</Button>
        <Button variant={canPaste ? 'outline' : 'default'} onClick={() => read(text)} disabled={!text.trim()}>Ler</Button>
      </DialogFooter>
    </>
  )
}

function Review({ enrollment, read, onBack, onDone }: { enrollment: Enrollment; read: HomeRead; onBack: () => void; onDone: () => void }) {
  const preview = usePreviewHome()
  const save = useImportHome()
  const detail = useEnrollment(enrollment.id)
  const today = todayIso()
  const [withEnrollment, setWithEnrollment] = useState(true)
  const [withCourseName, setWithCourseName] = useState(false)
  const [withOfficial, setWithOfficial] = useState(!!read.official)
  const [commitments, setCommitments] = useState<ReadonlySet<number>>(new Set(read.classes.flatMap((c, i) => (c.meeting ? [i] : []))))
  const [tasks, setTasks] = useState<ReadonlySet<number>>(new Set(read.activities.flatMap((a, i) => (a.dueDate >= today ? [i] : []))))
  const [reminders, setReminders] = useState<string[]>(read.activities.map(() => DEFAULT_REMINDER))
  const [choices, setChoices] = useState<Record<number, Choice>>({})
  const [error, setError] = useState<string | null>(null)
  const period = read.period ?? ''
  const { mutate } = preview

  useEffect(() => {
    mutate({ enrollmentId: enrollment.id, ...input(read, period, true, false, true, new Set(), new Set(), [], {}) }, {
      // Já importada começa desmarcada (a tarefa que faltou só se a pessoa marcar).
      onSuccess: (data) => setTasks((s) => new Set([...s].filter((i) => !data.activities[i]?.existing))),
    })
  }, [mutate, enrollment.id, read, period])

  const result: HomeImportResult | undefined = preview.data
  const classMatch = (i: number) => result?.classes.find((c) => c.name === read.classes[i].name.trim())
  const ongoing = (detail.data?.courses ?? []).filter((c) => isOngoing(c.status))
  const newClasses = result ? read.classes.filter((_, i) => !classMatch(i)?.courseId) : []

  async function submit() {
    setError(null)
    try {
      const done = await save.mutateAsync({ enrollmentId: enrollment.id,
        ...input(read, period, withEnrollment, withCourseName, withOfficial, commitments, tasks, reminders, choices) })
      const parts = [
        done.activitiesCreated && `${done.activitiesCreated} atividade(s) nova(s)`,
        done.activitiesUpdated && `${done.activitiesUpdated} atualizada(s)`,
        done.coursesCreated && `${done.coursesCreated} matéria(s) nova(s)`,
        done.commitmentsCreated && `${done.commitmentsCreated} compromisso(s) na Frequência`,
      ].filter(Boolean)
      toast.success(parts.length ? `Importado: ${parts.join(', ')}.` : 'Tudo já estava em dia.')
      onDone()
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Não foi possível importar.')
    }
  }

  return (
    <>
      <DialogHeader>
        <DialogTitle>Conferir antes de importar</DialogTitle>
        <DialogDescription>Semestre {period} em {enrollment.course}. Desmarque o que não quiser.</DialogDescription>
      </DialogHeader>
      <DialogBody className="space-y-5">
        {(read.enrollment.course || read.enrollment.advisor || read.enrollment.startPeriod) && (
          <Section title="Vínculo">
            {(read.enrollment.startPeriod || read.enrollment.advisor) && (
              <CheckRow id="home-enrollment" checked={withEnrollment} onChange={setWithEnrollment} label="Guardar entrada e orientador">
                {[read.enrollment.startPeriod && `entrada ${read.enrollment.startPeriod}`,
                  read.enrollment.advisor && `orientador ${read.enrollment.advisor}`].filter(Boolean).join(' · ')}
              </CheckRow>
            )}
            {read.enrollment.course && read.enrollment.course !== enrollment.course && (
              <CheckRow id="home-course" checked={withCourseName} onChange={setWithCourseName} label="Trocar o nome do curso pelo do SIGAA">
                {enrollment.course} → {read.enrollment.course}
              </CheckRow>
            )}
          </Section>
        )}

        {read.official && (
          <Section title="Índices e carga horária">
            <CheckRow id="home-official" checked={withOfficial} onChange={setWithOfficial} label="Guardar os índices do SIGAA">
              {[...Object.entries(read.official.indices).map(([k, v]) => `${k} ${formatGrade(v)}`),
                read.official.percent != null && `${read.official.percent}% integralizado`,
                read.official.pendingMandatory != null && `${read.official.pendingMandatory} h obrigatórias pendentes`,
                read.official.pendingOptional != null && `${read.official.pendingOptional} h optativas pendentes`,
                read.official.pendingComplementary != null && `${read.official.pendingComplementary} h complementares pendentes`,
              ].filter(Boolean).join(' · ')}
            </CheckRow>
          </Section>
        )}

        {read.classes.length > 0 && (
          <Section title={`Turmas (${read.classes.length})`} hint="Sala e horário vão para a matéria. Marque as que devem virar compromisso na Frequência (aparecem na Agenda).">
            <ul className="divide-y rounded-xl border">
              {read.classes.map((c, i) => {
                const match = classMatch(i)
                const linked = !!match?.hasCommitment
                return (
                  <li key={i} className="space-y-1 p-3 text-sm">
                    <div className="flex flex-wrap items-center gap-2">
                      <span className="min-w-0 flex-1 font-medium">{c.name}</span>
                      {result && !match?.courseId && <Badge variant="secondary">Matéria nova</Badge>}
                    </div>
                    <p className="text-xs text-muted-foreground">{[c.room, c.schedule ?? c.code].filter(Boolean).join(' · ')}</p>
                    {c.note && <Warning>{c.note}</Warning>}
                    {!!match?.conflicts.length && <Warning>Mesmo horário de: {match.conflicts.join(', ')}.</Warning>}
                    {c.meeting && (linked ? <p className="text-xs text-muted-foreground">Já ligada a um compromisso da Frequência.</p> : (
                      <label className="flex items-center gap-2 pt-1 text-xs">
                        <Checkbox checked={commitments.has(i)} onCheckedChange={() => setCommitments((s) => toggle(s, i))} />
                        <CalendarPlusIcon className="size-3.5 text-muted-foreground" aria-hidden /> Criar compromisso na Frequência
                      </label>
                    ))}
                  </li>
                )
              })}
            </ul>
          </Section>
        )}

        {read.activities.length > 0 && (
          <Section title={`Atividades (${read.activities.length})`} hint="Cada uma vira prova ou trabalho da matéria. Marque as que devem virar tarefa.">
            <div className="flex flex-wrap items-center gap-2">
              <Label htmlFor="home-reminder" className="text-sm">Lembrete de todas</Label>
              <Select value={reminders.every((r) => r === reminders[0]) ? reminders[0] : ''}
                onValueChange={(v) => setReminders(read.activities.map(() => v))}>
                <SelectTrigger id="home-reminder" size="sm" className="w-40"><SelectValue placeholder="Cada uma com o seu" /></SelectTrigger>
                <SelectContent>{REMINDERS.map((r) => <SelectItem key={r.value} value={r.value}>{r.label}</SelectItem>)}</SelectContent>
              </Select>
              <span className="text-xs text-muted-foreground">Só nas que têm horário.</span>
            </div>
            <ul className="divide-y rounded-xl border">
              {read.activities.map((a, i) => {
                const match = result?.activities[i]
                const choice = choices[i]
                const missing = !!match && !match.matched && !choice
                const withTask = !!match?.existing && match.hasTask
                const canTask = !!match && !missing && !withTask
                return (
                  <li key={i} className="flex items-start gap-3 p-3 text-sm">
                    {canTask ? (
                      <Checkbox checked={tasks.has(i)} onCheckedChange={() => setTasks((s) => toggle(s, i))} className="mt-0.5"
                        aria-label={`Criar tarefa para ${a.title}`} />
                    ) : <span className="mt-0.5 size-4 shrink-0" aria-hidden />}
                    <div className="min-w-0 flex-1 space-y-1">
                      <p className="font-medium">{a.title}</p>
                      <p className="text-xs text-muted-foreground">
                        {ASSESSMENT_LABEL[a.kind]} · {formatDate(a.dueDate)}{a.dueTime ? ` ${a.dueTime}` : ''} · {a.courseName}
                      </p>
                      {a.note && <Warning>{a.note}</Warning>}
                      {match && !match.matched && (
                        <div className="space-y-1">
                          {!choice && <p className="text-xs text-destructive">Matéria não encontrada pelo nome. Escolha qual é, ou fica de fora.</p>}
                          <Select value={choice ?? ''} onValueChange={(v) => setChoices((c) => ({ ...c, [i]: v }))}>
                            <SelectTrigger size="sm" className="w-full max-w-72" aria-label={`Matéria de ${a.title}`}>
                              <SelectValue placeholder="Escolher matéria" />
                            </SelectTrigger>
                            <SelectContent>
                              {ongoing.map((c) => <SelectItem key={c.id} value={`id:${c.id}`}>{c.name}</SelectItem>)}
                              {newClasses.map((c) => <SelectItem key={c.name} value={`name:${c.name}`}>{c.name} (nova)</SelectItem>)}
                            </SelectContent>
                          </Select>
                        </div>
                      )}
                      {match?.existing && (
                        <p className="text-xs text-muted-foreground">
                          {withTask ? 'Já importada: o prazo da tarefa é atualizado e o lembrete fica como você deixou.'
                            : 'Já importada sem tarefa: marque para criar a tarefa agora.'}
                        </p>
                      )}
                      {canTask && tasks.has(i) && (a.dueTime ? (
                        <Select value={reminders[i]} onValueChange={(v) => setReminders((r) => r.map((x, j) => (j === i ? v : x)))}>
                          <SelectTrigger size="sm" className="w-40" aria-label={`Lembrete de ${a.title}`}><SelectValue /></SelectTrigger>
                          <SelectContent>{REMINDERS.map((r) => <SelectItem key={r.value} value={r.value}>{r.label}</SelectItem>)}</SelectContent>
                        </Select>
                      ) : <p className="text-xs text-muted-foreground">Sem horário: a tarefa fica sem lembrete.</p>)}
                    </div>
                    {a.dueDate < today && !missing && <Badge variant="outline" className="shrink-0">Prazo passou</Badge>}
                  </li>
                )
              })}
            </ul>
          </Section>
        )}

        {read.news.length > 0 && (
          <p className="text-sm text-muted-foreground">
            {read.news.length} novidade(s) das turmas{result ? ` (${result.newsAdded} nova(s))` : ''} vão para a página da matéria.
          </p>
        )}
        <p className="text-sm" aria-live="polite">
          {preview.isPending ? 'Conferindo com as suas matérias...'
            : preview.isError ? (preview.error instanceof ApiError ? preview.error.message : 'Não foi possível conferir.')
            : result ? `${result.activitiesCreated} atividade(s) nova(s), ${result.activitiesUpdated} já importada(s), ${result.coursesCreated} matéria(s) nova(s).`
            : null}
        </p>
        {error && <p className="text-sm text-destructive" role="alert">{error}</p>}
      </DialogBody>
      <DialogFooter>
        <Button variant="outline" onClick={onBack}>Voltar</Button>
        <Button onClick={() => void submit()} disabled={save.isPending || !result}>
          {save.isPending && <Loader2Icon className="animate-spin" />} Importar
        </Button>
      </DialogFooter>
    </>
  )
}

function Section({ title, hint, children }: { title: string; hint?: string; children: ReactNode }) {
  return (
    <section className="space-y-2">
      <h3 className="text-sm font-semibold">{title}</h3>
      {hint && <p className="text-xs text-muted-foreground">{hint}</p>}
      {children}
    </section>
  )
}

function Warning({ children }: { children: ReactNode }) {
  return (
    <p className="flex items-start gap-1.5 text-xs text-warning-text">
      <TriangleAlertIcon className="mt-0.5 size-3.5 shrink-0" aria-hidden />{children}
    </p>
  )
}

function CheckRow({ id, checked, onChange, label, children }: {
  id: string
  checked: boolean
  onChange: (value: boolean) => void
  label: string
  children: ReactNode
}) {
  return (
    <div className="flex items-start gap-3 rounded-xl border p-3">
      <Checkbox id={id} checked={checked} onCheckedChange={(v) => onChange(v === true)} className="mt-0.5" />
      <div className="min-w-0 space-y-0.5">
        <Label htmlFor={id} className="text-sm">{label}</Label>
        <p className="text-xs text-muted-foreground">{children}</p>
      </div>
    </div>
  )
}

function toggle(set: ReadonlySet<number>, index: number) {
  const next = new Set(set)
  if (next.has(index)) next.delete(index)
  else next.add(index)
  return next
}

/** Monta o pedido com o que ficou marcado (turmas sempre vão: sala e horário; compromisso só nas marcadas). */
function input(read: HomeRead, period: string, withEnrollment: boolean, withCourseName: boolean, withOfficial: boolean,
  commitments: ReadonlySet<number>, tasks: ReadonlySet<number>, reminders: string[], choices: Record<number, Choice>): HomeImportInput {
  const course = withCourseName ? read.enrollment.course : null
  return {
    period,
    enrollment: withEnrollment || course ? {
      course,
      startPeriod: withEnrollment ? read.enrollment.startPeriod : null,
      advisor: withEnrollment ? read.enrollment.advisor : null,
    } : null,
    official: withOfficial ? read.official : null,
    classes: read.classes.map((c, i) => ({
      name: c.name, room: c.room, schedule: c.schedule, meeting: c.meeting, createCommitment: commitments.has(i),
    })),
    activities: read.activities.map((a, i) => {
      const choice = choices[i]
      return {
        courseName: choice?.startsWith('name:') ? choice.slice(5) : a.courseName,
        courseId: choice?.startsWith('id:') ? choice.slice(3) : null,
        kind: a.kind,
        title: a.title,
        dueDate: a.dueDate,
        dueTime: a.dueTime,
        createTask: tasks.has(i),
        reminderMinutes: REMINDERS.find((r) => r.value === (reminders[i] ?? DEFAULT_REMINDER))?.minutes ?? null,
      }
    }),
    news: read.news,
    reminderMinutes: null,
  }
}
