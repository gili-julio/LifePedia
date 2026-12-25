import { CalendarCheck2Icon, ClipboardPasteIcon, EllipsisVerticalIcon, LinkIcon, NotebookPenIcon, PencilIcon, PlusIcon, Trash2Icon } from 'lucide-react'
import { useState } from 'react'
import { useNavigate } from 'react-router'
import { toast } from 'sonner'
import { ActionSheet, type SheetAction } from '@/components/ActionSheet'
import { ConfirmDelete } from '@/components/ConfirmDelete'
import { PageHeader } from '@/components/PageHeader'
import { Button } from '@/components/ui/button'
import { Card, CardAction, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { DropdownMenu, DropdownMenuContent, DropdownMenuItem, DropdownMenuTrigger } from '@/components/ui/dropdown-menu'
import { Skeleton } from '@/components/ui/skeleton'
import { useIsMobile } from '@/hooks/use-mobile'
import { ApiError } from '@/lib/api'
import { formatDate } from '@/lib/format'
import { scheduleLabel, upcomingLabel } from '../absences'
import { useCommitments, useDeleteCommitment } from '../api'
import { AbsenceMeter } from '../components/AbsenceMeter'
import { CommitmentDialog } from '../components/CommitmentDialog'
import { DaysDialog } from '../components/DaysDialog'
import { SigaaImportDialog } from '../components/SigaaImportDialog'
import type { Commitment } from '../types'

/** Frequência: compromissos (ex.: matérias) com dias, horário e limite de faltas. */
export function AttendancePage() {
  const { data, isLoading, isError } = useCommitments()
  const remove = useDeleteCommitment()
  const [editing, setEditing] = useState<{ open: boolean; item?: Commitment }>({ open: false })
  const [days, setDays] = useState<Commitment | null>(null)
  const [menu, setMenu] = useState<{ open: boolean; item?: Commitment }>({ open: false })
  const [deleting, setDeleting] = useState<{ open: boolean; item?: Commitment }>({ open: false })
  const [importing, setImporting] = useState(false)
  const navigate = useNavigate()
  const narrow = useIsMobile()
  const actionsFor = (item?: Commitment): SheetAction[] => [
    { label: 'Editar', icon: PencilIcon, onSelect: () => setEditing({ open: true, item }) },
    { label: 'Notas', icon: NotebookPenIcon, onSelect: () => item && navigate(`/notas?compromisso=${item.id}`) },
    { label: 'Excluir', icon: Trash2Icon, destructive: true, onSelect: () => setDeleting({ open: true, item }) },
  ]

  async function onDelete(item: Commitment) {
    try {
      await remove.mutateAsync(item.id)
      toast.success('Compromisso excluído.')
    } catch (error) {
      toast.error(error instanceof ApiError ? error.message : 'Não foi possível excluir.')
    }
  }

  return (
    <div className="space-y-6">
      <PageHeader title="Frequência" description="Seus compromissos com presença, faltas e o limite de cada um."
        actions={[
          { label: 'Novo compromisso', icon: PlusIcon, primary: true, onSelect: () => setEditing({ open: true }) },
          { label: 'Importar do SIGAA', icon: ClipboardPasteIcon, onSelect: () => setImporting(true) },
        ]} />

      {isError ? <p className="text-sm text-destructive">Não foi possível carregar a frequência.</p>
        : isLoading || !data ? (
          <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
            {Array.from({ length: 3 }, (_, i) => <Skeleton key={i} className="h-52 w-full rounded-xl" />)}
          </div>
        ) : data.length === 0 ? (
          <Card>
            <CardContent className="flex flex-col items-center gap-3 py-10 text-center">
              <CalendarCheck2Icon className="size-8 text-muted-foreground" aria-hidden />
              <div className="space-y-1">
                <p className="font-medium">Nenhum compromisso ainda</p>
                <p className="text-sm text-muted-foreground">
                  Cadastre uma matéria ou outro compromisso fixo para acompanhar presenças e faltas.
                </p>
              </div>
              <div className="flex flex-wrap justify-center gap-2">
                <Button onClick={() => setEditing({ open: true })}><PlusIcon /> Novo compromisso</Button>
                <Button variant="outline" onClick={() => setImporting(true)}><ClipboardPasteIcon /> Importar do SIGAA</Button>
              </div>
            </CardContent>
          </Card>
        ) : (
          <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
            {data.map((c) => (
              <CommitmentCard key={c.id} commitment={c} onDays={() => setDays(c)} actions={narrow ? undefined : actionsFor(c)}
                onMenu={() => setMenu({ open: true, item: c })} />
            ))}
          </div>
        )}

      <CommitmentDialog open={editing.open} commitment={editing.item}
        onOpenChange={(open) => setEditing((s) => ({ ...s, open }))} />
      <SigaaImportDialog open={importing} onOpenChange={setImporting} commitments={data ?? []} />
      <DaysDialog commitment={days} onOpenChange={(open) => !open && setDays(null)} />
      <ActionSheet open={menu.open} onOpenChange={(open) => setMenu((s) => ({ ...s, open }))} title={menu.item?.name ?? ''}
        actions={actionsFor(menu.item)} />
      <ConfirmDelete open={deleting.open} onOpenChange={(open) => setDeleting((s) => ({ ...s, open }))}
        title="Excluir compromisso?" description="As presenças e faltas registradas também serão apagadas. A tarefa ligada continua."
        onConfirm={() => deleting.item && void onDelete(deleting.item)} />
    </div>
  )
}

/** Cartão do compromisso; com `actions` (desktop) o ⋮ abre um menu, senão a folha de opções do celular. */
function CommitmentCard({ commitment: c, onDays, onMenu, actions }: {
  commitment: Commitment; onDays: () => void; onMenu: () => void; actions?: SheetAction[]
}) {
  const { stats } = c
  return (
    <Card>
      <CardHeader>
        <CardTitle className="flex min-w-0 items-center gap-2">
          <span className="size-3 shrink-0 rounded-full" style={{ background: c.color }} aria-hidden />
          <span className="truncate">{c.name}</span>
        </CardTitle>
        <CardDescription className="tabular-nums">
          {scheduleLabel(c.weekdays, c.time, c.durationMinutes)}
          <br />
          {c.endDate ? `${formatDate(c.startDate)} a ${formatDate(c.endDate)}` : `Desde ${formatDate(c.startDate)}`}
        </CardDescription>
        <CardAction>
          {actions ? (
            <DropdownMenu modal={false}>
              <DropdownMenuTrigger asChild>
                <Button variant="ghost" size="icon-sm" aria-label={`Opções de ${c.name}`}><EllipsisVerticalIcon /></Button>
              </DropdownMenuTrigger>
              <DropdownMenuContent align="end">
                {actions.map((a) => (
                  <DropdownMenuItem key={a.label} variant={a.destructive ? 'destructive' : 'default'} onSelect={a.onSelect}>
                    {a.icon && <a.icon />} {a.label}
                  </DropdownMenuItem>
                ))}
              </DropdownMenuContent>
            </DropdownMenu>
          ) : (
            <Button variant="ghost" size="icon-sm" aria-label={`Opções de ${c.name}`} onClick={onMenu}>
              <EllipsisVerticalIcon />
            </Button>
          )}
        </CardAction>
      </CardHeader>
      <CardContent className="space-y-3">
        <AbsenceMeter absences={stats.absences} max={c.maxAbsences} />
        <p className="flex flex-wrap gap-x-3 gap-y-1 text-xs text-muted-foreground tabular-nums">
          {stats.upcoming !== null && <span className="font-medium text-foreground">{upcomingLabel(stats.upcoming)}</span>}
          <span>{stats.presences} {stats.presences === 1 ? 'presença' : 'presenças'}</span>
          {stats.canceled > 0 && <span>{stats.canceled} sem aula</span>}
          {stats.pending > 0 && (
            <span className="font-medium text-warning-text">
              {stats.pending} {stats.pending === 1 ? 'pendente' : 'pendentes'}
            </span>
          )}
        </p>
        {c.task && (
          <p className="flex min-w-0 items-center gap-1.5 text-xs text-muted-foreground">
            <LinkIcon className="size-3.5 shrink-0" aria-hidden />
            <span className="truncate">Tarefa: {c.task.title}</span>
          </p>
        )}
        <Button variant={stats.pending > 0 ? 'default' : 'outline'} size="sm" className="w-full" onClick={onDays}>
          {stats.pending > 0 ? 'Marcar pendentes' : 'Ver dias'}
        </Button>
      </CardContent>
    </Card>
  )
}
