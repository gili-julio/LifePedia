import { ZapIcon } from 'lucide-react'
import { cn } from '@/lib/utils'

/** Marca: raio no quadrado roxo + nome. */
export function Logo({ className }: { className?: string }) {
  return (
    <span className={cn('inline-flex items-center gap-2 font-semibold tracking-tight', className)}>
      <span className="flex size-7 shrink-0 items-center justify-center rounded-lg bg-primary text-primary-foreground shadow-[0_0_0_1px_color-mix(in_srgb,var(--brand)_33%,transparent),0_4px_14px_color-mix(in_srgb,var(--primary)_25%,transparent)]">
        <ZapIcon className="size-4 fill-current" aria-hidden />
      </span>
      <span>LifePedia</span>
    </span>
  )
}
