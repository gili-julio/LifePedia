import { MutationCache, QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { ThemeProvider } from 'next-themes'
import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { RouterProvider } from 'react-router'
import { router } from '@/app/router'
import { ThemeColor } from '@/components/ThemeColor'
import { Toaster } from '@/components/ui/sonner'
import { TooltipProvider } from '@/components/ui/tooltip'
import { AuthProvider } from '@/features/auth/AuthProvider'
import { ApiError } from '@/lib/api'
import { setupPwa } from '@/lib/pwa'
import './index.css'

// Remove token legado (a sessão agora é cookie).
try {
  localStorage.removeItem('lifepedia.token')
} catch {
  // storage indisponível
}

const queryClient: QueryClient = new QueryClient({
  // Escrita em qualquer módulo pode ser atividade de grupo (ordem dos atalhos da sidebar).
  mutationCache: new MutationCache({
    onSuccess: (_data, _variables, _context, mutation) => {
      if (!mutation.meta?.skipShortcuts) void queryClient.invalidateQueries({ queryKey: ['groups', 'shortcuts'] })
    },
  }),
  defaultOptions: {
    queries: {
      staleTime: 30_000,
      retry: (count, error) => !(error instanceof ApiError && error.status >= 400 && error.status < 500) && count < 2,
    },
  },
})

setupPwa({
  navigate: (path) => void router.navigate(path),
  push: () => {
    void queryClient.invalidateQueries({ queryKey: ['notifications'] })
    void queryClient.invalidateQueries({ queryKey: ['chat', 'unread'] })
  },
})

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <ThemeProvider attribute="class" defaultTheme="system" enableSystem disableTransitionOnChange>
      <ThemeColor />
      <QueryClientProvider client={queryClient}>
        <AuthProvider>
          <TooltipProvider>
            <RouterProvider router={router} />
            <Toaster richColors position="top-right" offset={{ top: 64, right: 16 }} mobileOffset={{ top: 56 }} />
          </TooltipProvider>
        </AuthProvider>
      </QueryClientProvider>
    </ThemeProvider>
  </StrictMode>,
)
