import { useSortable } from '@dnd-kit/sortable'
import { CSS } from '@dnd-kit/utilities'
import { useQueryClient } from '@tanstack/react-query'
import {
  ArrowDownIcon,
  ArrowUpIcon,
  EyeOffIcon,
  GripVerticalIcon,
  Loader2Icon,
  MoreVerticalIcon,
  RotateCcwIcon,
  SaveIcon,
} from 'lucide-react'
import { useEffect, useRef, useState } from 'react'
import { Link, useBlocker } from 'react-router'
import { toast } from 'sonner'
import { navStyle } from '@/components/layout/nav-items'
import { SortableItems } from '@/components/SortableItems'
import {
  AlertDialog,
  AlertDialogAction,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogHeader,
  AlertDialogTitle,
} from '@/components/ui/alert-dialog'
import { Button } from '@/components/ui/button'
import { DropdownMenu, DropdownMenuContent, DropdownMenuItem, DropdownMenuTrigger } from '@/components/ui/dropdown-menu'
import { Switch } from '@/components/ui/switch'
import { useAuth } from '@/features/auth/auth-context'
import { useHiddenModules } from '@/features/auth/preferences'
import { ApiError } from '@/lib/api'
import { TONE_CLASS } from '@/lib/tones'
import { cn } from '@/lib/utils'
import {
  DEFAULT_LAYOUT,
  homeCard,
  type HomeCardId,
  type HomeLayout,
  moduleHidden,
  sameLayout,
  saveHomeLayout,
} from '../layout'

type Props = {
  saved: HomeLayout
  /** Ids escondidos que este front não conhece (mantidos ao salvar) */
  unknownHidden: string[]
  /** Sai do modo de edição (por Salvar ou Cancelar, sem o aviso de sair sem salvar) */
  onClose: () => void
}

/** Modo "Editar Início": arrastar (mouse, toque, teclado) ou setas para a ordem, mostrar/esconder, restaurar, salvar ou cancelar. */
export function HomeLayoutEditor({ saved, unknownHidden, onClose }: Props) {
  const { setUser } = useAuth()
  const queryClient = useQueryClient()
  const hiddenModules = useHiddenModules()
  const [draft, setDraft] = useState(saved)
  const [saving, setSaving] = useState(false)
  const [discarding, setDiscarding] = useState(false)
  const [announcement, setAnnouncement] = useState('')
  const [restored, setRestored] = useState(0)
  const leaving = useRef(false)
  const headingRef = useRef<HTMLHeadingElement>(null)
  const saveRef = useRef<HTMLButtonElement>(null)
  const dirty = !sameLayout(draft, saved)
  const isDefault = sameLayout(draft, DEFAULT_LAYOUT)
  const shown = draft.order.filter((id) => !draft.hidden.includes(id) && !moduleHidden(id, hiddenModules)).length

  const blocker = useBlocker(({ currentLocation, nextLocation }) => dirty && !leaving.current
    && (currentLocation.pathname !== nextLocation.pathname || !new URLSearchParams(nextLocation.search).has('editar')))

  useEffect(() => {
    if (restored) (saveRef.current?.disabled ? headingRef.current : saveRef.current)?.focus()
  }, [restored])

  useEffect(() => {
    if (!dirty) return
    const onBeforeUnload = (event: BeforeUnloadEvent) => event.preventDefault()
    window.addEventListener('beforeunload', onBeforeUnload)
    return () => window.removeEventListener('beforeunload', onBeforeUnload)
  }, [dirty])

  function move(id: HomeCardId, delta: number) {
    const order = [...draft.order]
    const from = order.indexOf(id)
    const to = from + delta
    if (to < 0 || to >= order.length) return
    order.splice(from, 1)
    order.splice(to, 0, id)
    setDraft({ ...draft, order })
    setAnnouncement(`${homeCard(id).label} foi para o ${to + 1}º de ${order.length}.`)
  }

  function toggle(id: HomeCardId, visible: boolean) {
    setDraft((current) => ({
      ...current,
      hidden: visible ? current.hidden.filter((h) => h !== id) : [...current.hidden, id],
    }))
  }

  function restore() {
    setDraft(DEFAULT_LAYOUT)
    setAnnouncement('Ordem padrão restaurada, com todos os cartões ligados.')
    setRestored((n) => n + 1)
  }

  function close() {
    leaving.current = true
    onClose()
  }

  async function save() {
    setSaving(true)
    try {
      setUser(await saveHomeLayout({ order: draft.order, hidden: [...draft.hidden, ...unknownHidden] as HomeCardId[] }))
      void queryClient.invalidateQueries({ queryKey: ['notifications', 'settings'] })
      void queryClient.invalidateQueries({ queryKey: ['notifications', 'digest', 'today'] })
      toast.success('Início salvo.')
      close()
    } catch (error) {
      toast.error(error instanceof ApiError ? error.message : 'Não foi possível salvar o Início.')
    } finally {
      setSaving(false)
    }
  }

  return (
    <section aria-labelledby="edit-home" className="space-y-4">
      <div className="space-y-1">
        <h2 id="edit-home" ref={headingRef} tabIndex={-1} className="text-lg font-semibold tracking-tight outline-none">Editar Início</h2>
        <p className="text-sm text-muted-foreground">
          Arraste pela alça ou use as setas para mudar a ordem e desligue o que não quer ver. Vale para a sua conta, em todos os aparelhos.
        </p>
        <p className="text-xs text-muted-foreground" role="status">
          {shown} de {draft.order.length} cartões no Início. Cartão sem nada para mostrar (ex.: Entregas sem nenhuma a caminho) continua escondido.
        </p>
      </div>
      <p className="sr-only" aria-live="polite">{announcement}</p>

      <SortableItems ids={draft.order} label={(id) => homeCard(id as HomeCardId).label}
        onReorder={(ids) => setDraft((current) => ({ ...current, order: ids as HomeCardId[] }))}>
        <ol className="divide-y rounded-2xl border bg-card">
          {draft.order.map((id, index) => (
            <EditorRow key={id} id={id} index={index} count={draft.order.length} visible={!draft.hidden.includes(id)}
              blocked={moduleHidden(id, hiddenModules)} onMove={(delta) => move(id, delta)} onToggle={(v) => toggle(id, v)} />
          ))}
        </ol>
      </SortableItems>

      <div className="sticky bottom-0 z-10 -mx-4 flex flex-wrap items-center gap-x-2 gap-y-1 border-t bg-background/95 px-4 py-3 pb-[max(0.75rem,env(safe-area-inset-bottom))] backdrop-blur supports-[backdrop-filter]:bg-background/80">
        {dirty && (
          <p className="mr-auto text-sm whitespace-nowrap text-muted-foreground max-[359px]:w-full max-[359px]:text-xs" role="status">
            <span className="sm:hidden">Não salvo</span><span className="hidden sm:inline">Alterações não salvas.</span>
          </p>
        )}
        <div className="ml-auto flex shrink-0 items-center justify-end gap-2">
          <Button variant="ghost" className="min-h-11 px-3 sm:min-h-9" disabled={isDefault || saving} aria-label="Restaurar padrão"
            onClick={restore}>
            <RotateCcwIcon className="max-sm:hidden" /> <span className="sm:hidden">Padrão</span><span className="hidden sm:inline">Restaurar padrão</span>
          </Button>
          <Button variant="outline" className="min-h-11 sm:min-h-9" disabled={saving}
            onClick={() => (dirty ? setDiscarding(true) : close())}>Cancelar</Button>
          <Button ref={saveRef} className="min-h-11 sm:min-h-9" disabled={!dirty || saving} onClick={() => void save()}>
            {saving ? <Loader2Icon className="animate-spin" /> : <SaveIcon />} Salvar
          </Button>
        </div>
      </div>

      <AlertDialog open={blocker.state === 'blocked'} onOpenChange={(open) => { if (!open && !leaving.current) blocker.reset?.() }}>
        <AlertDialogContent>
          <AlertDialogHeader>
            <AlertDialogTitle>Sair sem salvar?</AlertDialogTitle>
            <AlertDialogDescription>As mudanças nos cartões do Início ainda não foram salvas e serão perdidas.</AlertDialogDescription>
          </AlertDialogHeader>
          <AlertDialogFooter>
            <AlertDialogCancel>Continuar editando</AlertDialogCancel>
            <AlertDialogAction variant="destructive" onClick={() => { leaving.current = true; blocker.proceed?.() }}>
              Sair sem salvar
            </AlertDialogAction>
          </AlertDialogFooter>
        </AlertDialogContent>
      </AlertDialog>

      <AlertDialog open={discarding} onOpenChange={setDiscarding}>
        <AlertDialogContent>
          <AlertDialogHeader>
            <AlertDialogTitle>Descartar as mudanças?</AlertDialogTitle>
            <AlertDialogDescription>A ordem e os cartões voltam a ser como estavam salvos.</AlertDialogDescription>
          </AlertDialogHeader>
          <AlertDialogFooter>
            <AlertDialogCancel>Continuar editando</AlertDialogCancel>
            <AlertDialogAction variant="destructive" onClick={close}>Descartar</AlertDialogAction>
          </AlertDialogFooter>
        </AlertDialogContent>
      </AlertDialog>
    </section>
  )
}

type RowProps = {
  id: HomeCardId
  index: number
  count: number
  visible: boolean
  /** Módulo escondido no perfil: o cartão não aparece de qualquer jeito */
  blocked: boolean
  onMove: (delta: number) => void
  onToggle: (visible: boolean) => void
}

function EditorRow({ id, index, count, visible, blocked, onMove, onToggle }: RowProps) {
  const { attributes, listeners, setNodeRef, setActivatorNodeRef, transform, transition, isDragging } = useSortable({ id })
  const upRef = useRef<HTMLButtonElement>(null)
  const downRef = useRef<HTMLButtonElement>(null)
  const pendingFocus = useRef<HTMLButtonElement | null>(null)
  const info = homeCard(id)
  const style = navStyle(info.to)
  const Icon = style?.icon ?? info.icon
  const switchId = `home-card-${id}`
  const noteId = `home-card-${id}-note`
  const off = blocked || !visible
  const first = index === 0
  const last = index === count - 1

  useEffect(() => {
    pendingFocus.current?.focus()
    pendingFocus.current = null
  }, [index])

  /** Seta que chega na ponta fica desligada: o foco passa para a outra. */
  function moveBy(delta: number) {
    const target = index + delta === 0 ? downRef : index + delta === count - 1 ? upRef : null
    pendingFocus.current = target?.current ?? null
    onMove(delta)
  }

  return (
    <li ref={setNodeRef} style={{ transform: CSS.Translate.toString(transform), transition }}
      className={cn('relative flex items-center gap-1 bg-card py-1.5 pr-3 pl-1 first:rounded-t-2xl last:rounded-b-2xl sm:gap-2 sm:py-2',
        isDragging && 'z-10 rounded-xl border-brand-border bg-brand-soft shadow-lg ring-2 ring-brand')}>
      <button ref={setActivatorNodeRef} type="button" {...attributes} {...listeners}
        aria-label={`Arrastar ${info.label} para mudar a ordem`}
        className="flex size-11 shrink-0 cursor-grab touch-none items-center justify-center rounded-lg text-muted-foreground outline-none hover:text-foreground focus-visible:ring-[3px] focus-visible:ring-ring/50 active:cursor-grabbing sm:size-9">
        <GripVerticalIcon className="size-4" aria-hidden />
      </button>
      <div className="flex min-w-0 flex-1 items-center gap-2">
        {Icon ? (
          <Icon className={cn('size-4 shrink-0 max-[359px]:hidden', !off && style?.tone ? TONE_CLASS[style.tone].icon : 'text-muted-foreground')}
            aria-hidden />
        ) : <span className="size-4 shrink-0 max-[359px]:hidden" aria-hidden />}
        <div className="min-w-0 flex-1">
          <div className="flex flex-wrap items-center gap-x-2 gap-y-0.5">
            <label htmlFor={switchId} className="cursor-pointer text-sm font-medium break-words">{info.label}</label>
            {!visible && !blocked && (
              <span className="rounded-full bg-muted px-2 py-0.5 text-[11px] font-medium text-muted-foreground">Escondido</span>
            )}
          </div>
          {blocked ? (
            <p className="flex items-start gap-1 text-xs text-muted-foreground">
              <EyeOffIcon className="mt-px size-3.5 shrink-0" aria-hidden />
              <Link id={noteId} to="/perfil#modulos"
                className="relative min-w-0 underline underline-offset-2 after:absolute after:inset-x-0 after:-inset-y-3.5 hover:text-foreground">
                <span className="line-clamp-2">Escondido no perfil</span>
              </Link>
            </p>
          ) : <p className="line-clamp-2 text-xs text-muted-foreground">{info.hint}</p>}
        </div>
      </div>
      <div className="flex shrink-0 items-center max-[359px]:hidden">
        <Button ref={upRef} variant="ghost" size="icon" className="h-11 w-9 sm:size-8" aria-label={`Subir ${info.label}`}
          disabled={first} onClick={() => moveBy(-1)}>
          <ArrowUpIcon />
        </Button>
        <Button ref={downRef} variant="ghost" size="icon" className="h-11 w-9 sm:size-8" aria-label={`Descer ${info.label}`}
          disabled={last} onClick={() => moveBy(1)}>
          <ArrowDownIcon />
        </Button>
      </div>
      <DropdownMenu>
        <DropdownMenuTrigger asChild>
          <Button variant="ghost" size="icon" className="size-11 shrink-0 min-[360px]:hidden" aria-label={`Mover ${info.label}`}>
            <MoreVerticalIcon />
          </Button>
        </DropdownMenuTrigger>
        <DropdownMenuContent align="end">
          <DropdownMenuItem className="min-h-11" disabled={first} onSelect={() => onMove(-1)}><ArrowUpIcon /> Subir</DropdownMenuItem>
          <DropdownMenuItem className="min-h-11" disabled={last} onSelect={() => onMove(1)}><ArrowDownIcon /> Descer</DropdownMenuItem>
        </DropdownMenuContent>
      </DropdownMenu>
      <Switch id={switchId} checked={visible && !blocked} disabled={blocked} onCheckedChange={onToggle}
        aria-label={`Mostrar ${info.label} no Início`} aria-describedby={blocked ? noteId : undefined}
        className="ml-3 shrink-0 after:-inset-x-2.5 after:-inset-y-3.5" />
    </li>
  )
}
