import { CheckIcon, FileUpIcon, Loader2Icon, PencilIcon, PlusIcon, SparklesIcon, Trash2Icon, Undo2Icon, WandSparklesIcon } from 'lucide-react'
import { useState } from 'react'
import { toast } from 'sonner'
import { ConfirmDelete } from '@/components/ConfirmDelete'
import { DataTablePagination } from '@/components/data-table/DataTablePagination'
import { useClampPage, useListState } from '@/components/data-table/list-state'
import { ListSearch } from '@/components/ListSearch'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardFooter, CardHeader, CardTitle } from '@/components/ui/card'
import { Field, FieldLabel } from '@/components/ui/field'
import { Input } from '@/components/ui/input'
import { Skeleton } from '@/components/ui/skeleton'
import { Tabs, TabsList, TabsTrigger } from '@/components/ui/tabs'
import { ApiError } from '@/lib/api'
import { useAdminQuestions, useAdminSettings, useClassifyQuestions, useContestOptions, useDeleteQuestion, useQuestionStatus, useSaveSettings, type AdminFilter } from '../api'
import { DIFFICULTY_LABEL, KIND_LABEL, ORIGIN_LABEL } from '../labels'
import type { AdminQuestion, Difficulty, Kind, Origin, Settings, Status } from '../types'
import { FilterSelect } from './FilterSelect'
import { GenerateDialog } from './GenerateDialog'
import { ImportDialog } from './ImportDialog'
import { QuestionMeta, QuestionText, RevealPanel } from './parts'
import { QuestionEditDialog } from './QuestionEditDialog'

const entries = <K extends string>(labels: Record<K, string>) => (Object.keys(labels) as K[]).map((k) => ({ value: k, label: labels[k] }))

/** Base de questões (só admin): importar provas, gerar com IA, revisar rascunhos, editar e limite das correções. */
export function AdminTab() {
  const settings = useAdminSettings(true)
  const options = useContestOptions()
  const list = useListState({ field: 'recent', direction: 'desc' })
  const [filter, setFilter] = useState<AdminFilter>({ status: 'PUBLISHED' })
  const questions = useAdminQuestions(filter, list.page, list.size, true)
  useClampPage(questions.data, list.setPage)
  const status = useQuestionStatus()
  const remove = useDeleteQuestion()
  const classify = useClassifyQuestions()
  const [dialog, setDialog] = useState<'import' | 'generate' | 'new' | null>(null)
  const [editing, setEditing] = useState<AdminQuestion | null>(null)
  const [deleting, setDeleting] = useState<AdminQuestion | null>(null)
  const set = (patch: Partial<AdminFilter>) => { setFilter((f) => ({ ...f, ...patch })); list.resetPage() }
  const s = settings.data

  function changeStatus(q: AdminQuestion, next: Status) {
    status.mutate({ id: q.question.id, status: next }, {
      onSuccess: () => toast.success(next === 'PUBLISHED' ? 'Publicada.' : 'Voltou para rascunho.'),
      onError: (e) => toast.error(e instanceof ApiError ? e.message : 'Não foi possível mudar.'),
    })
  }

  return (
    <div className="space-y-4">
      <div className="grid gap-4 lg:grid-cols-[1fr_minmax(0,22rem)]">
        <Card>
          <CardHeader>
            <CardTitle>Base de questões</CardTitle>
            <CardDescription>
              {s ? `${s.published} publicadas · ${s.drafts} rascunhos · ${s.essays} discursivas · ${s.unclassified} com dificuldade padrão` : 'Carregando...'}
            </CardDescription>
          </CardHeader>
          <CardFooter className="flex-wrap gap-2">
            <Button onClick={() => setDialog('import')}><FileUpIcon /> Importar JSON</Button>
            <Button variant="outline" onClick={() => setDialog('generate')} disabled={s ? !s.aiEnabled : true}><SparklesIcon /> Gerar com IA</Button>
            <Button variant="outline" onClick={() => setDialog('new')}><PlusIcon /> Nova questão</Button>
            <Button variant="outline" disabled={!s?.aiEnabled || !s.unclassified || classify.isPending}
              onClick={() => classify.mutate({ discipline: null, limit: 30 }, {
                onSuccess: (r) => toast.success(`${r.classified} classificadas. Faltam ${r.remaining}.`),
                onError: (e) => toast.error(e instanceof ApiError ? e.message : 'Não foi possível classificar.'),
              })}>
              {classify.isPending ? <Loader2Icon className="animate-spin" /> : <WandSparklesIcon />} Classificar dificuldade (30)
            </Button>
          </CardFooter>
        </Card>
        {s ? <LimitsCard settings={s} /> : <Skeleton className="h-40" />}
      </div>

      <Tabs value={filter.status} onValueChange={(v) => set({ status: v as Status })}>
        <TabsList>
          <TabsTrigger value="PUBLISHED">Publicadas</TabsTrigger>
          <TabsTrigger value="DRAFT">Rascunhos{s?.drafts ? ` (${s.drafts})` : ''}</TabsTrigger>
        </TabsList>
      </Tabs>
      <div className="grid grid-cols-2 gap-2 sm:flex sm:flex-wrap">
        <ListSearch value={filter.q ?? ''} onChange={(q) => set({ q: q || undefined })} placeholder="Buscar no enunciado" className="col-span-2 sm:max-w-xs" />
        <FilterSelect label="Disciplina" allLabel="Todas as disciplinas" value={filter.discipline} onChange={(v) => set({ discipline: v })}
          options={(options.data?.disciplines ?? []).map((d) => ({ value: d.value, label: d.value }))} />
        <FilterSelect label="Tipo" allLabel="Todos os tipos" value={filter.kind} onChange={(v) => set({ kind: v as Kind | undefined })} options={entries(KIND_LABEL)} />
        <FilterSelect label="Origem" allLabel="Qualquer origem" value={filter.origin} onChange={(v) => set({ origin: v as Origin | undefined })} options={entries(ORIGIN_LABEL)} />
        <FilterSelect label="Dificuldade" allLabel="Qualquer dificuldade" value={filter.difficulty}
          onChange={(v) => set({ difficulty: v as Difficulty | undefined })} options={entries(DIFFICULTY_LABEL)} />
      </div>

      {questions.isError ? <p className="text-sm text-destructive">Não foi possível carregar a base.</p>
        : !questions.data ? <Skeleton className="h-96" />
        : questions.data.items.length === 0 ? <p className="rounded-md border border-dashed p-8 text-center text-sm text-muted-foreground">Nada aqui.</p>
        : (
          <div className="space-y-4">
            {questions.data.items.map((q) => (
              <Card key={q.question.id}>
                <CardContent className="space-y-3">
                  <QuestionMeta question={q.question} />
                  <QuestionText question={q.question} />
                  {q.question.kind === 'MULTIPLE_CHOICE' && (
                    <ol className="space-y-1 text-sm">
                      {q.question.options.map((o) => (
                        <li key={o.letter} className={o.letter === q.reveal.answer ? 'font-medium text-income' : ''}>{o.letter}) {o.text}</li>
                      ))}
                    </ol>
                  )}
                  <RevealPanel question={q.question} reveal={q.reveal} />
                  <div className="flex flex-wrap gap-2">
                    {q.question.status === 'DRAFT'
                      ? <Button size="sm" onClick={() => changeStatus(q, 'PUBLISHED')} disabled={status.isPending}><CheckIcon /> Publicar</Button>
                      : <Button size="sm" variant="outline" onClick={() => changeStatus(q, 'DRAFT')} disabled={status.isPending}><Undo2Icon /> Rascunho</Button>}
                    <Button size="sm" variant="outline" onClick={() => setEditing(q)}><PencilIcon /> Editar</Button>
                    <Button size="sm" variant="ghost" onClick={() => setDeleting(q)}><Trash2Icon /> Excluir</Button>
                  </div>
                </CardContent>
              </Card>
            ))}
          </div>
        )}
      <DataTablePagination data={questions.data} list={list} />

      <ImportDialog open={dialog === 'import'} onOpenChange={(v) => setDialog(v ? 'import' : null)} />
      <GenerateDialog open={dialog === 'generate'} onOpenChange={(v) => setDialog(v ? 'generate' : null)} />
      <QuestionEditDialog open={dialog === 'new' || !!editing} question={editing}
        onOpenChange={(v) => { if (!v) { setDialog(null); setEditing(null) } }} />
      <ConfirmDelete open={!!deleting} onOpenChange={(v) => { if (!v) setDeleting(null) }} title="Excluir questão?"
        description="Some da base, dos simulados e das respostas de todos. Para só esconder, volte para rascunho."
        onConfirm={() => deleting && remove.mutate(deleting.question.id, {
          onSuccess: () => toast.success('Questão excluída.'),
          onError: (e) => toast.error(e instanceof ApiError ? e.message : 'Não foi possível excluir.'),
        })} />
    </div>
  )
}

function LimitsCard({ settings }: { settings: Settings }) {
  const save = useSaveSettings()
  const [day, setDay] = useState(String(settings.essayDayLimit))
  const [month, setMonth] = useState(String(settings.essayMonthLimit))
  const changed = Number(day) !== settings.essayDayLimit || Number(month) !== settings.essayMonthLimit
  return (
    <Card>
      <CardHeader>
        <CardTitle>Correção de discursivas</CardTitle>
        <CardDescription>
          Limite por pessoa (admin não tem limite). Últimas 24 h: {settings.corrections24h} · 30 dias: {settings.corrections30d}.
          {!settings.aiEnabled && ' IA desligada neste servidor.'}
        </CardDescription>
      </CardHeader>
      <CardContent className="grid grid-cols-2 gap-3">
        <Field>
          <FieldLabel htmlFor="limit-day">Por dia</FieldLabel>
          <Input id="limit-day" type="number" min={0} max={100} value={day} onChange={(e) => setDay(e.target.value)} />
        </Field>
        <Field>
          <FieldLabel htmlFor="limit-month">Em 30 dias</FieldLabel>
          <Input id="limit-month" type="number" min={0} max={1000} value={month} onChange={(e) => setMonth(e.target.value)} />
        </Field>
      </CardContent>
      <CardFooter>
        <Button size="sm" disabled={!changed || save.isPending}
          onClick={() => save.mutate({ essayDayLimit: Number(day), essayMonthLimit: Number(month) }, {
            onSuccess: () => toast.success('Limites salvos.'),
            onError: (e) => toast.error(e instanceof ApiError ? e.message : 'Não foi possível salvar.'),
          })}>
          {save.isPending && <Loader2Icon className="animate-spin" />} Salvar limites
        </Button>
      </CardFooter>
    </Card>
  )
}
