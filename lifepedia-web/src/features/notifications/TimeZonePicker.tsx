import { CheckIcon, ChevronsUpDownIcon } from 'lucide-react'
import { useEffect, useId, useMemo, useState, type KeyboardEvent } from 'react'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Popover, PopoverContent, PopoverTrigger } from '@/components/ui/popover'
import { normalizeText } from '@/lib/search-text'
import { cn } from '@/lib/utils'
import { timeZones, zoneName, zoneOffset } from './preferences'

const SHOWN = 60

type Props = {
  id: string
  value: string
  onChange: (zone: string) => void
}

/** Escolha do fuso horário com busca (lista do navegador; a API confere de novo). */
export function TimeZonePicker({ id, value, onChange }: Props) {
  const [open, setOpen] = useState(false)
  const [query, setQuery] = useState('')
  const [active, setActive] = useState(0)
  const listId = useId()
  const all = useMemo(() => timeZones(value), [value])
  const matches = useMemo(() => {
    const words = normalizeText(query.replaceAll('_', ' ')).split(/\s+/).filter(Boolean)
    if (!words.length) return [value, ...all.filter((zone) => zone !== value)]
    return all.filter((zone) => {
      const parts = normalizeText(zoneName(zone).replaceAll('/', ' ')).split(/\s+/)
      return words.every((w) => parts.some((part) => part.startsWith(w)))
    })
  }, [all, query, value])
  const shown = matches.slice(0, SHOWN)

  useEffect(() => {
    if (open) document.getElementById(`${listId}-${active}`)?.scrollIntoView({ block: 'nearest' })
  }, [open, active, listId])

  function changeOpen(next: boolean) {
    setOpen(next)
    setQuery('')
    setActive(0)
  }

  function pick(zone: string) {
    onChange(zone)
    setOpen(false)
  }

  function onKeyDown(event: KeyboardEvent<HTMLInputElement>) {
    if (event.key === 'ArrowDown') {
      event.preventDefault()
      setActive((i) => Math.min(i + 1, shown.length - 1))
    } else if (event.key === 'ArrowUp') {
      event.preventDefault()
      setActive((i) => Math.max(i - 1, 0))
    } else if (event.key === 'Enter' && shown[active]) {
      event.preventDefault()
      pick(shown[active])
    }
  }

  return (
    <Popover open={open} onOpenChange={changeOpen}>
      <PopoverTrigger asChild>
        <Button id={id} type="button" variant="outline" role="combobox" aria-expanded={open} aria-controls={listId}
          className="h-auto min-h-11 w-full justify-between whitespace-normal text-left font-normal sm:min-h-9 sm:w-80">
          <span className="min-w-0 break-words">
            {zoneName(value)} <span className="text-muted-foreground">{zoneOffset(value)}</span>
          </span>
          <ChevronsUpDownIcon className="shrink-0 opacity-60" aria-hidden />
        </Button>
      </PopoverTrigger>
      <PopoverContent align="start" className="w-[min(20rem,calc(100vw-2rem))] gap-2 p-2">
        <Input autoFocus value={query} placeholder="Buscar cidade ou região" aria-label="Buscar fuso horário"
          role="combobox" aria-expanded aria-controls={listId} aria-autocomplete="list"
          aria-activedescendant={shown[active] ? `${listId}-${active}` : undefined}
          className="text-base md:text-sm" onKeyDown={onKeyDown}
          onChange={(e) => { setQuery(e.target.value); setActive(0) }} />
        <ul id={listId} role="listbox" aria-label="Fusos horários" className="max-h-64 overflow-y-auto">
          {shown.map((zone, index) => (
            <li key={zone} id={`${listId}-${index}`} role="option" aria-selected={zone === value}
              className={cn(
                'flex min-h-11 cursor-pointer items-center gap-2 rounded-lg px-2 text-sm sm:min-h-8',
                index === active && 'bg-muted',
                zone === value && 'font-semibold',
              )}
              onMouseEnter={() => setActive(index)} onMouseDown={(e) => e.preventDefault()} onClick={() => pick(zone)}>
              <CheckIcon className={cn('size-4 shrink-0 text-brand', zone !== value && 'invisible')} aria-hidden />
              <span className="min-w-0 flex-1 break-words">{zoneName(zone)}</span>
              <span className="shrink-0 text-xs text-muted-foreground">{zoneOffset(zone)}</span>
            </li>
          ))}
        </ul>
        <p className="px-2 text-xs text-muted-foreground" aria-live="polite">
          {!matches.length
            ? 'Nenhum fuso com esse nome.'
            : matches.length > SHOWN ? `Mostrando ${SHOWN} de ${matches.length}. Digite para achar mais rápido.` : null}
        </p>
      </PopoverContent>
    </Popover>
  )
}
