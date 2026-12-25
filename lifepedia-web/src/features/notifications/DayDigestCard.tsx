import { ArrowRightIcon, NewspaperIcon } from 'lucide-react'
import { useEffect, useState } from 'react'
import { Link } from 'react-router'
import { Button } from '@/components/ui/button'
import { Card, CardAction, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Skeleton } from '@/components/ui/skeleton'
import { TONE_CLASS } from '@/lib/tones'
import { cn } from '@/lib/utils'
import { useDigestToday, useNotificationSettings } from './api'
import { itemLink, SECTIONS } from './digest'
import { noticeCount } from './preferences'

const LINK = '/notificacoes/resumo/hoje'
const PREFERENCES = '/notificacoes/preferencias'
const NEXT_SHOWN = 3
const FOCUS = 'transition-colors focus-visible:ring-3 focus-visible:ring-ring/50 focus-visible:outline-none motion-reduce:transition-none'

/**
 * Cartão "Seu dia" do Início (carregado sob demanda; ligado ou não pelo layout do Início): contagem por parte e os próximos
 * itens com horário, só de agora em diante no fuso da conta.
 */
export default function DayDigestCard({ className }: { className?: string }) {
  const settings = useNotificationSettings()
  const { data, isLoading, isError } = useDigestToday()
  const now = useNowIn(settings.data?.timeZone)
  if (isError || (data && !data.homeCard)) return null

  const next = (data?.sections ?? []).flatMap((s) => s.items)
    .filter((i) => i.time && i.date === data?.from && i.time >= now)
    .sort((a, b) => a.time!.localeCompare(b.time!))
    .slice(0, NEXT_SHOWN)

  return (
    <Card className={className}>
      <CardHeader>
        <CardTitle className="flex min-w-0 items-center gap-2">
          <NewspaperIcon className="size-4 shrink-0 text-muted-foreground" aria-hidden />
          <span className="min-w-0 truncate">Seu dia</span>
        </CardTitle>
        <CardDescription>O que você tem hoje nos módulos do resumo.</CardDescription>
        <CardAction>
          <Button asChild variant="ghost" size="sm">
            <Link to={LINK} aria-label="Abrir seu dia"><span className="lg:max-xl:hidden">Abrir</span> <ArrowRightIcon /></Link>
          </Button>
        </CardAction>
      </CardHeader>
      <CardContent className="space-y-3">
        {isLoading || !data ? (
          <Skeleton className="h-15" />
        ) : !data.sections.length && !data.pending ? (
          <div className="flex flex-col items-start gap-2">
            <p className="text-sm text-muted-foreground">Nada marcado para hoje.</p>
            <Button asChild variant="outline" size="sm" className="min-h-11 sm:min-h-8">
              <Link to={PREFERENCES}>Escolher o que entra no resumo</Link>
            </Button>
          </div>
        ) : (
          <>
            <ul className="flex flex-wrap gap-2" aria-label="Partes do dia">
              {data.sections.map((section) => {
                const meta = SECTIONS[section.section]
                return (
                  <li key={section.section}>
                    <Link to={`${LINK}#${section.section}`}
                      className={cn('inline-flex min-h-11 items-center gap-1.5 rounded-full px-3 text-xs font-medium hover:brightness-95 sm:min-h-8 dark:hover:brightness-125',
                        TONE_CLASS[meta.tone].chip, FOCUS)}>
                      <meta.icon className="size-3.5 shrink-0" aria-hidden />
                      {section.total} {meta.count[section.total === 1 ? 0 : 1]}
                    </Link>
                  </li>
                )
              })}
              {data.pending > 0 && (
                <li className="inline-flex min-h-11 items-center rounded-full bg-muted px-3 text-xs font-medium text-muted-foreground sm:min-h-8">
                  {noticeCount(data.pending)} para o resumo
                </li>
              )}
            </ul>
            {next.length > 0 && (
              <ul className="divide-y" aria-label="Próximos de hoje">
                {next.map((item) => {
                  const meta = SECTIONS[item.section]
                  return (
                    <li key={`${item.kind}-${item.refId}`}>
                      <Link to={itemLink(item)} className={cn('-mx-2 flex min-h-11 items-center gap-3 rounded-xl px-2 py-1.5 hover:bg-muted', FOCUS)}>
                        <meta.icon className={cn('size-4 shrink-0', TONE_CLASS[meta.tone].icon)} aria-hidden />
                        <span className="w-12 shrink-0 text-xs text-muted-foreground tabular-nums">{item.time}</span>
                        <span className="min-w-0 flex-1 truncate text-sm">{item.title}</span>
                      </Link>
                    </li>
                  )
                })}
              </ul>
            )}
          </>
        )}
      </CardContent>
    </Card>
  )
}

/** "HH:mm" de agora no fuso da conta, atualizado a cada minuto. */
function useNowIn(timeZone: string | undefined) {
  const [now, setNow] = useState(() => new Date())
  useEffect(() => {
    const id = window.setInterval(() => setNow(new Date()), 60_000)
    return () => window.clearInterval(id)
  }, [])
  return clock(now, timeZone)
}

function clock(now: Date, timeZone: string | undefined) {
  const options: Intl.DateTimeFormatOptions = { hour: '2-digit', minute: '2-digit', hourCycle: 'h23' }
  try {
    return new Intl.DateTimeFormat('en-GB', { ...options, timeZone }).format(now)
  } catch {
    return new Intl.DateTimeFormat('en-GB', options).format(now)
  }
}
