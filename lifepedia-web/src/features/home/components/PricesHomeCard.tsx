import { ShoppingBagIcon, TargetIcon } from 'lucide-react'
import { Link } from 'react-router'
import { Button } from '@/components/ui/button'
import { usePriceWatches } from '@/features/prices/api'
import { ChangeBadge } from '@/features/prices/components/ChangeBadge'
import type { WatchSummary } from '@/features/prices/types'
import { useMoney } from '@/lib/hide-values'
import { HomeCard } from './HomeCard'

const SHOWN = 3

const change = (w: WatchSummary) => w.change7 ?? w.change30
const swing = (w: WatchSummary) => Math.abs(change(w) ?? 0)
const plural = (n: number, one: string, many: string) => `${n} ${n === 1 ? one : many}`

/**
 * Preços no Início (carregado sob demanda; só com algum item): primeiro os itens no alvo, depois os que mais mudaram, com o
 * menor preço visto. Tudo pausado ou sem preço ainda tem texto próprio. Sem a lista ainda, não desenha nada (não pisca para
 * quem não acompanha item).
 */
export default function PricesHomeCard({ className }: { className?: string }) {
  const { formatCurrency } = useMoney()
  const { data, isError } = usePriceWatches()
  if (!data && !isError) return null
  if (data && data.length === 0) return null

  const active = (data ?? []).filter((w) => w.active)
  const priced = active.filter((w) => w.bestPrice !== null)
  const paused = (data?.length ?? 0) - active.length
  const atTarget = priced.filter((w) => w.atTarget).length
  const items = [...priced].sort((a, b) => Number(b.atTarget) - Number(a.atTarget) || swing(b) - swing(a)).slice(0, SHOWN)
  const description = !data ? 'Menor preço e variação'
    : active.length === 0 ? plural(paused, 'item pausado', 'itens pausados')
    : `${plural(active.length, 'item acompanhado', 'itens acompanhados')}${atTarget ? ` · ${atTarget} no alvo` : ''}`

  return (
    <HomeCard title="Preços" to="/precos" description={description} className={className}>
      {isError ? <p className="text-sm text-destructive">Não foi possível carregar os preços.</p>
        : !data ? null
        : items.length === 0 ? (
          <div className="flex flex-col items-start gap-3">
            <p className="text-sm text-muted-foreground">
              {active.length === 0 ? 'Todos os itens estão pausados. Ligue de novo para acompanhar o preço.'
                : 'Ainda sem preço para mostrar. A primeira consulta aparece aqui.'}
            </p>
            <Button asChild variant="outline" size="sm"><Link to="/precos">Ver itens</Link></Button>
          </div>
        ) : (
          <ul className="divide-y">
            {items.map((w) => (
              <li key={w.id}>
                <Link to={`/precos/${w.id}`}
                  className="flex min-h-11 items-center gap-3 rounded-md py-2 text-sm outline-none hover:bg-muted/50 focus-visible:ring-[3px] focus-visible:ring-ring/50">
                  <span className="flex size-9 shrink-0 items-center justify-center overflow-hidden rounded-lg bg-muted">
                    {w.imageUrl ? <img src={w.imageUrl} alt="" loading="lazy" className="size-full object-contain" />
                      : <ShoppingBagIcon className="size-4 text-muted-foreground" aria-hidden />}
                  </span>
                  <span className="min-w-0 flex-1 space-y-0.5">
                    <span className="block truncate" title={w.name}>{w.name}</span>
                    <span className="flex min-w-0 flex-wrap items-center gap-x-2 gap-y-0.5 text-xs text-muted-foreground">
                      <span className="font-semibold text-foreground tabular-nums">{formatCurrency(w.bestPrice!)}</span>
                      {w.atTarget && (
                        <span className="inline-flex items-center gap-0.5 font-medium text-income-text" title="No alvo">
                          <TargetIcon className="size-3.5 shrink-0" aria-hidden /> <span className="max-xl:sr-only">No alvo</span>
                        </span>
                      )}
                      <ChangeBadge value={change(w)} period={w.change7 !== null ? 'em 7 dias' : 'em 30 dias'} className="whitespace-nowrap" />
                      {w.bestStore && <span className="hidden min-w-0 max-w-full truncate xl:inline">{w.bestStore}</span>}
                    </span>
                  </span>
                </Link>
              </li>
            ))}
            {priced.length > SHOWN && (
              <li className="pt-2 text-xs text-muted-foreground">
                e mais {priced.length - SHOWN}, <Link to="/precos" className="underline underline-offset-2">ver todos</Link>
              </li>
            )}
          </ul>
        )}
    </HomeCard>
  )
}
