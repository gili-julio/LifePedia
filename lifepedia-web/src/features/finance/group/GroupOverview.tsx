import { PackagePlusIcon, PiggyBankIcon, VaultIcon } from 'lucide-react'
import { StatCard } from '@/components/StatCard'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Skeleton } from '@/components/ui/skeleton'
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs'
import { UserAvatar } from '@/components/UserAvatar'
import { type YearMonth } from '@/lib/format'
import { useMoney } from '@/lib/hide-values'
import { CategoryBreakdownList, CategoryItemList } from '../components/CategoryBreakdownList'
import { BankList } from '../components/BankList'
import { BankHistoryChart, FixedVsOccasionalChart, HistoryChart, InvestedChart } from '../components/charts'
import { Money } from '../components/Money'
import { TotalCard } from '../components/TotalCard'
import { useGroupBankOverview, useGroupCategoryItems, useGroupHistory, useGroupSummary } from './api'
import type { MemberTotals } from './types'
import { GroupCards } from '../wallet/components/GroupCards'

type Props = {
  groupId: string
  month: YearMonth
  onBring: () => void
}

const percent = new Intl.NumberFormat('pt-BR', { style: 'percent', maximumFractionDigits: 0 })

function GroupCategoryItems({ groupId, month, category }: { groupId: string; month: YearMonth; category: string }) {
  const { data, isLoading } = useGroupCategoryItems(groupId, month, category)
  return <CategoryItemList items={data} loading={isLoading} />
}

/** Quanto cada membro trouxe de despesas e ganhos no mês. */
function MemberBreakdown({ members, totalExpense }: { members: MemberTotals[]; totalExpense: number }) {
  const { formatCurrency } = useMoney()
  const max = Math.max(1, ...members.map((m) => Math.max(m.expense, m.income)))
  return (
    <ul className="space-y-4">
      {members.map((m) => (
        <li key={m.member.id} className="space-y-1.5">
          <div className="flex items-center justify-between gap-2 text-sm">
            <span className="flex min-w-0 items-center gap-2">
              <UserAvatar user={m.member} size="sm" />
              <span className="min-w-0">
                <span className="block truncate font-medium">{m.member.name}</span>
                <span className="block truncate text-xs text-muted-foreground">@{m.member.username}</span>
              </span>
            </span>
            <span className="shrink-0 text-right">
              <span className="block font-medium tabular-nums">{formatCurrency(m.expense)}</span>
              <span className="block text-xs text-muted-foreground tabular-nums">
                {totalExpense > 0 ? `${percent.format(m.expense / totalExpense)} das despesas` : 'sem despesas'}
              </span>
            </span>
          </div>
          <div className="space-y-1" aria-hidden>
            <div className="h-2 rounded-full bg-expense/80" style={{ width: `${(m.expense / max) * 100}%` }} />
            {m.income > 0 && <div className="h-1.5 rounded-full bg-income/70" style={{ width: `${(m.income / max) * 100}%` }} />}
          </div>
          {m.income > 0 && <p className="text-xs text-muted-foreground">Ganhos: {formatCurrency(m.income)}</p>}
        </li>
      ))}
    </ul>
  )
}

/** Métricas do grupo no mês: totais, por membro, fixos x ocasionais, histórico e categorias. */
export function GroupOverview({ groupId, month, onBring }: Props) {
  const { formatCurrency } = useMoney()
  const summary = useGroupSummary(groupId, month)
  const history = useGroupHistory(groupId, month, 6)
  const invested = useGroupHistory(groupId, month, 12)
  const banks = useGroupBankOverview(groupId, month).data
  const data = summary.data

  if (!data) {
    return (
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
        {Array.from({ length: 6 }, (_, i) => <Skeleton key={i} className="h-24 rounded-xl" />)}
      </div>
    )
  }

  const empty = data.total.income === 0 && data.total.expense === 0 && data.total.invested === 0

  return (
    <div className="space-y-4">
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
        <TotalCard label="Ganhos do grupo" value={data.total.income} kind="INCOME" />
        <TotalCard label="Despesas do grupo" value={data.total.expense} kind="EXPENSE" />
        <StatCard label="Investido no mês" tone="data" accent="teal" icon={PiggyBankIcon}
          hint={data.investedPercent === null ? 'Fora das despesas; desconta do saldo.'
            : `${data.investedPercent.toLocaleString('pt-BR')}% dos ganhos do mês.`}>
          <Money value={data.total.invested} />
        </StatCard>
        <TotalCard label="Saldo do mês" value={data.total.balance} kind="BALANCE" />
        <Card size="sm">
          <CardContent className="space-y-1">
            <p className="text-sm text-muted-foreground">Renda fixa comprometida</p>
            <p className="text-xl font-semibold tabular-nums">
              {data.fixedCommitmentPercent === null ? '—' : `${data.fixedCommitmentPercent.toLocaleString('pt-BR')}%`}
            </p>
          </CardContent>
        </Card>
        <StatCard label="Reserva total" tone="data" accent="teal" icon={VaultIcon}
          hint={`${formatCurrency(data.reserve.manual)} informados no planejamento + ${formatCurrency(data.reserve.invested)} investidos até este mês.`}>
          <Money value={data.reserve.total} />
        </StatCard>
      </div>

      {empty && (
        <Card className="border-dashed">
          <CardHeader>
            <CardTitle>Nada no grupo neste mês</CardTitle>
            <CardDescription>
              Cada membro leva os fixos e ocasionais que quer dividir. Sincronizados acompanham o item pessoal; cópias
              ficam independentes.
            </CardDescription>
          </CardHeader>
          <CardContent>
            <Button onClick={onBring}><PackagePlusIcon /> Levar meus itens</Button>
          </CardContent>
        </Card>
      )}

      {invested.data?.some((p) => p.invested > 0) && (
        <Card>
          <CardHeader>
            <CardTitle>Investido nos últimos 12 meses</CardTitle>
            <CardDescription>Despesas do grupo nas categorias "Investir" ou "Investimento": somam na reserva.</CardDescription>
          </CardHeader>
          <CardContent>
            <InvestedChart points={invested.data} />
          </CardContent>
        </Card>
      )}

      <div className="grid gap-4 lg:grid-cols-2">
        <Card>
          <CardHeader>
            <CardTitle>Por membro</CardTitle>
            <CardDescription>Despesas e ganhos que cada um trouxe para o grupo.</CardDescription>
          </CardHeader>
          <CardContent>
            <MemberBreakdown members={data.members} totalExpense={data.total.expense} />
          </CardContent>
        </Card>
        <Card>
          <CardHeader>
            <CardTitle>Fixos x ocasionais</CardTitle>
            <CardDescription>
              Fixas {formatCurrency(data.fixed.expense)} · Ocasionais {formatCurrency(data.occasional.expense)}
            </CardDescription>
          </CardHeader>
          <CardContent>
            <FixedVsOccasionalChart summary={data} />
          </CardContent>
        </Card>
      </div>

      <div className="grid gap-4 lg:grid-cols-2">
        <Card>
          <CardHeader>
            <CardTitle>Últimos 6 meses</CardTitle>
            <CardDescription>Ganhos e despesas do grupo por mês.</CardDescription>
          </CardHeader>
          <CardContent>
            {history.data ? <HistoryChart points={history.data} /> : <Skeleton className="h-64" />}
          </CardContent>
        </Card>
        <Card>
          <CardHeader>
            <CardTitle>Por categoria</CardTitle>
            <CardDescription>Somadas pelo nome entre os membros. Toque para ver os itens.</CardDescription>
          </CardHeader>
          <CardContent>
            <Tabs defaultValue="EXPENSE">
              <TabsList>
                <TabsTrigger value="EXPENSE">Despesas</TabsTrigger>
                <TabsTrigger value="INCOME">Ganhos</TabsTrigger>
              </TabsList>
              {(['EXPENSE', 'INCOME'] as const).map((type) => (
                <TabsContent key={type} value={type} className="pt-4">
                  <CategoryBreakdownList
                    items={type === 'EXPENSE' ? data.expensesByCategory : data.incomesByCategory}
                    month={month}
                    total={type === 'EXPENSE' ? data.total.expense : data.total.income}
                    renderItems={(category) => <GroupCategoryItems groupId={groupId} month={month} category={category} />}
                  />
                </TabsContent>
              ))}
            </Tabs>
          </CardContent>
        </Card>
      </div>

      <GroupCards groupId={groupId} />

      {banks && banks.banks.some((b) => b.history.some((v) => v > 0)) && (
        <div className="grid gap-4 lg:grid-cols-2">
          <Card>
            <CardHeader>
              <CardTitle>Por banco</CardTitle>
              <CardDescription>De onde saíram as despesas do grupo no mês.</CardDescription>
            </CardHeader>
            <CardContent><BankList banks={banks.banks} total={banks.expense} /></CardContent>
          </Card>
          <Card>
            <CardHeader>
              <CardTitle>Bancos mês a mês</CardTitle>
              <CardDescription>Gastos dos últimos 6 meses nos bancos que mais aparecem.</CardDescription>
            </CardHeader>
            <CardContent><BankHistoryChart overview={banks} /></CardContent>
          </Card>
        </div>
      )}
    </div>
  )
}
