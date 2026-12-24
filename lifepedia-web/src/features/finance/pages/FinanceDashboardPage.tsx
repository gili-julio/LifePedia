import { ArrowDownRightIcon, ArrowUpRightIcon, PercentIcon, PiggyBankIcon, PlusIcon, RepeatIcon, ScaleIcon, SparklesIcon } from 'lucide-react'
import { useState } from 'react'
import { Link, useSearchParams } from 'react-router'
import { PageHeader } from '@/components/PageHeader'
import { StatCard } from '@/components/StatCard'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Skeleton } from '@/components/ui/skeleton'
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs'
import { currentYearMonth, defaultDateInMonth, formatMonth } from '@/lib/format'
import { useMoney } from '@/lib/hide-values'
import { cn } from '@/lib/utils'
import { useBankOverview, useHistory, useSummary } from '../api'
import { BankList } from '../components/BankList'
import { CategoryBreakdownList } from '../components/CategoryBreakdownList'
import { FixedVsOccasionalChart, HistoryChart, InvestedChart } from '../components/charts'
import { Money } from '../components/Money'
import { MonthPicker } from '../components/MonthPicker'
import { RecurringEntryDialog } from '../components/RecurringEntryDialog'
import { TransactionDialog } from '../components/TransactionDialog'
import type { EntryType, MonthlySummary } from '../types'
import { useMonthParam } from '../use-month-param'
import { WalletStrip } from '../wallet/components/WalletStrip'

function commitmentHint(percent: number | null) {
  if (percent === null) return 'Cadastre seus ganhos fixos para calcular.'
  if (percent > 100) return 'Despesas fixas maiores que a renda fixa.'
  if (percent > 70) return 'Atenção: pouca folga para imprevistos.'
  return 'Da renda fixa já está comprometida com despesas fixas.'
}

function isEmpty(summary: MonthlySummary) {
  return summary.total.income === 0 && summary.total.expense === 0 && summary.total.invested === 0
}

export function FinanceDashboardPage() {
  const { formatCurrency } = useMoney()
  const [month, setMonth] = useMonthParam()
  const summary = useSummary(month)
  const history = useHistory(month, 6)
  const invested = useHistory(month, 12)
  const banks = useBankOverview(month).data
  const [transactionOpen, setTransactionOpen] = useState(false)
  const [params, setParams] = useSearchParams()
  const [recurring, setRecurring] = useState<{ open: boolean; type: EntryType }>({ open: false, type: 'EXPENSE' })

  const data = summary.data

  return (
    <div className="space-y-6">
      <PageHeader
        hideValues
        title="Financeiro"
        description={`Visão geral de ${formatMonth(month).toLowerCase()}`}
        toolbar={<MonthPicker value={month} onChange={setMonth} />}
        actions={[
          { label: 'Importar com IA', icon: SparklesIcon, to: '/financeiro/importar' },
          { label: 'Novo lançamento', icon: PlusIcon, primary: true, onSelect: () => setTransactionOpen(true) },
        ]}
      />

      {!data ? (
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-5">
          {Array.from({ length: 5 }, (_, i) => <Skeleton key={i} className="h-28 rounded-2xl" />)}
        </div>
      ) : (
        <>
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-5">
            <StatCard label="Ganhos" tone="income" icon={ArrowUpRightIcon}
              hint={`Fixos ${formatCurrency(data.fixed.income)} · Ocasionais ${formatCurrency(data.occasional.income)}`}>
              <Money value={data.total.income} type="INCOME" />
            </StatCard>
            <StatCard label="Despesas" tone="expense" icon={ArrowDownRightIcon}
              hint={`Fixas ${formatCurrency(data.fixed.expense)} · Ocasionais ${formatCurrency(data.occasional.expense)}`}>
              <Money value={data.total.expense} type="EXPENSE" />
            </StatCard>
            <StatCard label="Investido" tone="data" accent="teal" icon={PiggyBankIcon}
              hint={data.investedPercent === null ? 'Fora das despesas; desconta do saldo.'
                : `${data.investedPercent.toLocaleString('pt-BR')}% dos ganhos do mês.`}>
              <Money value={data.total.invested} />
            </StatCard>
            <StatCard label="Saldo do mês" tone="data" accent="teal" icon={ScaleIcon}
              hint={`Só com os fixos: ${formatCurrency(data.fixed.balance)}`}>
              <Money value={data.total.balance} signed />
            </StatCard>
            <StatCard label="Renda fixa comprometida" tone="data" accent="teal" icon={PercentIcon} hint={commitmentHint(data.fixedCommitmentPercent)}>
              <span className={cn('tabular-nums', (data.fixedCommitmentPercent ?? 0) > 100 && 'text-destructive')}>
                {data.fixedCommitmentPercent === null ? '—' : `${data.fixedCommitmentPercent.toLocaleString('pt-BR')}%`}
              </span>
            </StatCard>
          </div>

          <WalletStrip />

          {isEmpty(data) && (
            <Card className="border-dashed">
              <CardHeader>
                <CardTitle>Comece pelo que se repete todo mês</CardTitle>
                <CardDescription>
                  Cadastre seus ganhos fixos (salário, benefícios) e despesas fixas (aluguel, contas, assinaturas).
                  Depois, registre os gastos e ganhos ocasionais para ver o comparativo completo.
                </CardDescription>
              </CardHeader>
              <CardContent className="flex flex-wrap gap-2">
                <Button onClick={() => setRecurring({ open: true, type: 'INCOME' })}>
                  <PlusIcon /> Ganho fixo
                </Button>
                <Button variant="outline" onClick={() => setRecurring({ open: true, type: 'EXPENSE' })}>
                  <PlusIcon /> Despesa fixa
                </Button>
              </CardContent>
            </Card>
          )}

          <div className="grid gap-4 lg:grid-cols-2">
            <Card>
              <CardHeader>
                <CardTitle>Fixos x ocasionais</CardTitle>
                <CardDescription>Ganhos e despesas do mês por origem.</CardDescription>
              </CardHeader>
              <CardContent>
                <FixedVsOccasionalChart summary={data} />
              </CardContent>
            </Card>
            <Card>
              <CardHeader>
                <CardTitle>Últimos 6 meses</CardTitle>
                <CardDescription>Total de ganhos e despesas por mês.</CardDescription>
              </CardHeader>
              <CardContent>
                {history.data ? <HistoryChart points={history.data} /> : <Skeleton className="h-64" />}
              </CardContent>
            </Card>
          </div>

          {invested.data?.some((p) => p.invested > 0) && (
            <Card>
              <CardHeader>
                <CardTitle>Investido nos últimos 12 meses</CardTitle>
                <CardDescription>Despesas nas categorias "Investir" ou "Investimento": ficam fora das despesas.</CardDescription>
              </CardHeader>
              <CardContent>
                <InvestedChart points={invested.data} />
              </CardContent>
            </Card>
          )}

          <Card>
            <CardHeader>
              <CardTitle>Por categoria</CardTitle>
              <CardDescription>Para onde o dinheiro vai e de onde ele vem. Toque numa categoria para ver os itens.</CardDescription>
            </CardHeader>
            <CardContent>
              <Tabs defaultValue="EXPENSE">
                <TabsList>
                  <TabsTrigger value="EXPENSE">Despesas</TabsTrigger>
                  <TabsTrigger value="INCOME">Ganhos</TabsTrigger>
                </TabsList>
                <TabsContent value="EXPENSE" className="pt-4">
                  <CategoryBreakdownList items={data.expensesByCategory} month={month} total={data.total.expense} />
                </TabsContent>
                <TabsContent value="INCOME" className="pt-4">
                  <CategoryBreakdownList items={data.incomesByCategory} month={month} total={data.total.income} />
                </TabsContent>
              </Tabs>
            </CardContent>
          </Card>

          {banks && banks.expense > 0 && (
            <Card>
              <CardHeader>
                <CardTitle>Por banco</CardTitle>
                <CardDescription>De onde saíram as despesas do mês.</CardDescription>
              </CardHeader>
              <CardContent className="space-y-4">
                <BankList banks={banks.banks} total={banks.expense} limit={5} />
                <Button variant="outline" size="sm" asChild>
                  <Link to={month === currentYearMonth() ? '/financeiro/bancos' : `/financeiro/bancos?mes=${month}`}>Ver todos os bancos</Link>
                </Button>
              </CardContent>
            </Card>
          )}

          <div className="flex flex-wrap gap-2">
            <Button variant="outline" asChild>
              <Link to="/financeiro/fixos"><RepeatIcon /> Gerenciar fixos</Link>
            </Button>
            <Button variant="outline" asChild>
              <Link to={month === currentYearMonth() ? '/financeiro/lancamentos' : `/financeiro/lancamentos?mes=${month}`}>Ver lançamentos do mês</Link>
            </Button>
          </div>
        </>
      )}

      <TransactionDialog
        open={transactionOpen || params.has('novo')}
        onOpenChange={(open) => {
          setTransactionOpen(open)
          if (!open && params.has('novo')) setParams((prev) => {
            const next = new URLSearchParams(prev)
            next.delete('novo')
            return next
          }, { replace: true })
        }}
        defaultDate={defaultDateInMonth(month)}
      />
      <RecurringEntryDialog
        open={recurring.open}
        onOpenChange={(open) => setRecurring((r) => ({ ...r, open }))}
        defaultType={recurring.type}
      />
    </div>
  )
}

