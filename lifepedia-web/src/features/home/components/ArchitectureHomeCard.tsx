import { Building2Icon, UsersIcon } from 'lucide-react'
import { Link } from 'react-router'
import { Skeleton } from '@/components/ui/skeleton'
import { useProjects } from '@/features/architecture/api'
import { formatRelative } from '@/lib/format'
import { HomeCard } from './HomeCard'

const SHOWN = 3

/** Arquitetura no Início (carregado sob demanda; só com algum projeto): seus e compartilhados, os mexidos por último primeiro. */
export default function ArchitectureHomeCard({ className }: { className?: string }) {
  const { data, isLoading, isError } = useProjects()
  const projects = data ? [...data.owned, ...data.shared].sort((a, b) => Date.parse(b.updatedAt) - Date.parse(a.updatedAt)) : []
  if (data && projects.length === 0) return null

  const items = projects.slice(0, SHOWN)
  const description = !data ? 'Projetos e maquetes'
    : `${projects.length} ${projects.length === 1 ? 'projeto' : 'projetos'}${data.shared.length ? ` · ${data.shared.length} com você` : ''}`

  return (
    <HomeCard title="Arquitetura" to="/arquitetura" description={description} className={className}>
      {isError ? <p className="text-sm text-destructive">Não foi possível carregar os projetos.</p>
        : isLoading || !data ? <Skeleton className="h-14 w-full" />
        : (
          <ul className="divide-y">
            {items.map((p) => {
              const detail = [
                p.currentVersion ? `Versão ${p.currentVersion.number}` : 'Sem maquete ainda',
                p.role !== 'OWNER' ? `de ${p.owner.name}` : null,
                formatRelative(p.updatedAt),
              ].filter(Boolean).join(' · ')
              return (
                <li key={p.id}>
                  <Link to={`/arquitetura/${p.id}`}
                    className="flex min-h-11 items-center gap-3 rounded-md py-2 text-sm outline-none hover:bg-muted/50 focus-visible:ring-[3px] focus-visible:ring-ring/50">
                    <span className="flex size-9 shrink-0 items-center justify-center overflow-hidden rounded-lg bg-muted">
                      {p.coverUrl ? <img src={p.coverUrl} alt="" loading="lazy" className="size-full object-cover" />
                        : <Building2Icon className="size-4 text-muted-foreground" aria-hidden />}
                    </span>
                    <span className="min-w-0 flex-1 space-y-0.5">
                      <span className="block truncate" title={p.name}>{p.name}</span>
                      <span className="flex min-w-0 items-start gap-1 text-xs text-muted-foreground">
                        {p.role !== 'OWNER' && <UsersIcon className="mt-px size-3.5 shrink-0" aria-label="Compartilhado com você" />}
                        <span className="line-clamp-2 break-words" title={detail}>{detail}</span>
                      </span>
                    </span>
                  </Link>
                </li>
              )
            })}
            {projects.length > SHOWN && (
              <li className="pt-2 text-xs text-muted-foreground">
                e mais {projects.length - SHOWN}, <Link to="/arquitetura" className="underline underline-offset-2">ver todos</Link>
              </li>
            )}
          </ul>
        )}
    </HomeCard>
  )
}
