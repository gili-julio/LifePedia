import { ArrowRightIcon, type LucideIcon } from 'lucide-react'
import type { ReactNode } from 'react'
import { Link } from 'react-router'
import { navStyle } from '@/components/layout/nav-items'
import { Button } from '@/components/ui/button'
import { Card, CardAction, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Skeleton } from '@/components/ui/skeleton'
import { TONE_CLASS } from '@/lib/tones'
import { cn } from '@/lib/utils'

/** Cartão do Início: ícone e cor do módulo pelo caminho (`navStyle`), descrição e *Abrir*. */
export function HomeCard({ title, description, to, children, className, icon }: {
  title: string
  description: ReactNode
  to: string
  children: ReactNode
  className?: string
  /** Ícone quando o caminho não está no menu */
  icon?: LucideIcon
}) {
  const style = navStyle(to)
  const Icon = style?.icon ?? icon
  return (
    <Card className={className}>
      <CardHeader>
        <CardTitle className="flex min-w-0 items-center gap-2">
          {Icon && <Icon className={cn('size-4 shrink-0', style?.tone ? TONE_CLASS[style.tone].icon : 'text-muted-foreground')} aria-hidden />}
          <span className="min-w-0 truncate" title={title}>{title}</span>
        </CardTitle>
        <CardDescription>{description}</CardDescription>
        <CardAction>
          <Button asChild variant="ghost" size="sm">
            <Link to={to} aria-label={`Abrir ${title.toLowerCase()}`}><span className="lg:max-xl:hidden">Abrir</span> <ArrowRightIcon /></Link>
          </Button>
        </CardAction>
      </CardHeader>
      <CardContent className="flex-1">{children}</CardContent>
    </Card>
  )
}

/** Enquanto o código de um cartão carregado sob demanda chega: mesmo tamanho do cartão com a lista carregando. */
export function HomeCardFallback({ title, to, description, icon, className, body = 'h-39' }: {
  title: string
  to: string
  description?: string
  icon?: LucideIcon
  className?: string
  /** Altura do miolo carregando (a mesma do cartão pronto) */
  body?: string
}) {
  return (
    <HomeCard title={title} to={to} icon={icon} className={className}
      description={description ?? <Skeleton className="h-5 w-32" />}>
      <Skeleton className={cn('w-full', body)} />
    </HomeCard>
  )
}
