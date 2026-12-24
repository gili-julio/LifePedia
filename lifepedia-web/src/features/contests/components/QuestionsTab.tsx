import { FilterXIcon } from 'lucide-react'
import { useState } from 'react'
import { DataTablePagination } from '@/components/data-table/DataTablePagination'
import { useClampPage, useListState } from '@/components/data-table/list-state'
import { ListSearch } from '@/components/ListSearch'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
import { Skeleton } from '@/components/ui/skeleton'
import { useContestOptions, useQuestions } from '../api'
import { DIFFICULTY_LABEL, KIND_LABEL, MINE_LABEL, ORIGIN_LABEL, SORT_LABEL } from '../labels'
import type { Difficulty, Kind, Mine, Origin, QuestionFilter, QuestionSort } from '../types'
import { FilterSelect } from './FilterSelect'
import { QuestionCard } from './QuestionCard'
import { QuestionDialog } from './QuestionDialog'

const entries = <K extends string>(labels: Record<K, string>) => (Object.keys(labels) as K[]).map((k) => ({ value: k, label: labels[k] }))

/** Banco de questões com filtros (disciplina, assunto, dificuldade, origem, banca, ano, prova, situação) e resolução na hora. */
export function QuestionsTab() {
  const options = useContestOptions()
  const list = useListState({ field: 'exam', direction: 'asc' })
  const [filter, setFilter] = useState<QuestionFilter>({ mine: 'ALL', sort: 'exam' })
  const [open, setOpen] = useState<string | null>(null)
  const questions = useQuestions(filter, list.page, list.size)
  useClampPage(questions.data, list.setPage)

  const set = (patch: Partial<QuestionFilter>) => {
    setFilter((f) => ({ ...f, ...patch }))
    list.resetPage()
  }
  const o = options.data
  const subjects = filter.discipline ? o?.subjects[filter.discipline] ?? [] : []
  const exams = (o?.exams ?? []).filter((e) => (!filter.board || e.board === filter.board) && (!filter.year || e.year === filter.year))
  const filtered = Object.entries(filter).some(([k, v]) => !['mine', 'sort'].includes(k) && v !== undefined && v !== '')
    || filter.mine !== 'ALL'

  return (
    <div className="space-y-4">
      <Card size="sm">
        <CardContent className="space-y-3">
          <div className="flex flex-col gap-2 sm:flex-row sm:items-center">
            <ListSearch value={filter.q ?? ''} onChange={(q) => set({ q: q || undefined })} placeholder="Buscar no enunciado" className="sm:max-w-sm" />
            <p className="text-sm text-muted-foreground sm:ml-auto">
              {o ? `${o.total} questões na base · ${o.essays} discursivas` : ''}
            </p>
          </div>
          <div className="grid grid-cols-2 gap-2 sm:flex sm:flex-wrap">
            <FilterSelect label="Disciplina" allLabel="Todas as disciplinas" value={filter.discipline}
              onChange={(v) => set({ discipline: v, subject: undefined })}
              options={(o?.disciplines ?? []).map((d) => ({ value: d.value, label: `${d.value} (${d.count})` }))} />
            {subjects.length > 0 && (
              <FilterSelect label="Assunto" allLabel="Todos os assuntos" value={filter.subject} onChange={(v) => set({ subject: v })}
                options={subjects.map((s) => ({ value: s.value, label: `${s.value} (${s.count})` }))} />
            )}
            <FilterSelect label="Dificuldade" allLabel="Qualquer dificuldade" value={filter.difficulty}
              onChange={(v) => set({ difficulty: v as Difficulty | undefined })} options={entries(DIFFICULTY_LABEL)} />
            <FilterSelect label="Tipo" allLabel="Todos os tipos" value={filter.kind} onChange={(v) => set({ kind: v as Kind | undefined })}
              options={entries(KIND_LABEL)} />
            <FilterSelect label="Origem" allLabel="Qualquer origem" value={filter.origin} onChange={(v) => set({ origin: v as Origin | undefined })}
              options={entries(ORIGIN_LABEL)} />
            <FilterSelect label="Banca" allLabel="Todas as bancas" value={filter.board} onChange={(v) => set({ board: v, examId: undefined })}
              options={(o?.boards ?? []).map((b) => ({ value: b.value, label: `${b.value} (${b.count})` }))} />
            <FilterSelect label="Ano" allLabel="Todos os anos" value={filter.year ? String(filter.year) : undefined}
              onChange={(v) => set({ year: v ? Number(v) : undefined, examId: undefined })}
              options={(o?.years ?? []).map((y) => ({ value: String(y), label: String(y) }))} />
            {exams.length > 0 && (
              <FilterSelect label="Prova" allLabel="Todas as provas" value={filter.examId} onChange={(v) => set({ examId: v })}
                className="col-span-2 sm:max-w-80"
                options={exams.map((e) => ({ value: e.id, label: `${e.board} · ${e.agency} · ${e.year} · ${e.role ?? e.name}` }))} />
            )}
            <FilterSelect label="Situação" allLabel={MINE_LABEL.ALL} value={filter.mine === 'ALL' ? undefined : filter.mine}
              onChange={(v) => set({ mine: (v ?? 'ALL') as Mine })}
              options={entries(MINE_LABEL).filter((m) => m.value !== 'ALL')} />
            <FilterSelect label="Ordem" allLabel={SORT_LABEL.exam} value={filter.sort === 'exam' ? undefined : filter.sort}
              onChange={(v) => set({ sort: (v ?? 'exam') as QuestionSort })}
              options={entries(SORT_LABEL).filter((s) => s.value !== 'exam')} />
            {filtered && (
              <Button variant="ghost" size="sm" onClick={() => { setFilter({ mine: 'ALL', sort: filter.sort }); list.resetPage() }}>
                <FilterXIcon /> Limpar
              </Button>
            )}
          </div>
        </CardContent>
      </Card>

      {questions.isError ? <p className="text-sm text-destructive">Não foi possível carregar as questões.</p>
        : !questions.data ? <Skeleton className="h-96" />
        : questions.data.items.length === 0 ? (
          <p className="rounded-md border border-dashed p-8 text-center text-sm text-muted-foreground">
            {o?.total ? 'Nenhuma questão com esses filtros.' : 'A base de questões ainda está vazia. Um admin importa as provas na aba Base.'}
          </p>
        ) : (
          <div className="space-y-4">
            {questions.data.items.map((q, i) => (
              <QuestionCard key={q.id} question={q} index={list.page * list.size + i + 1} onEssay={setOpen} />
            ))}
          </div>
        )}
      <DataTablePagination data={questions.data} list={list} />
      <QuestionDialog questionId={open} onOpenChange={(v) => { if (!v) setOpen(null) }} />
    </div>
  )
}
