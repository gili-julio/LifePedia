import { SlidersHorizontalIcon } from 'lucide-react'
import { Link } from 'react-router'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { useNotificationSettings } from './api'
import { weekdayName } from './digest'

/** Atalho do perfil para as preferências de notificação, com o resumo do que está ligado. */
export function NotificationSettingsCard() {
  const { data } = useNotificationSettings()
  const changed = data?.types.filter((t) => !t.lock && t.mode !== 'IMMEDIATE').length ?? 0
  const summary = data
    ? [
        data.quietEnabled ? `Silêncio das ${data.quietStart} às ${data.quietEnd}` : 'Sem horário de silêncio',
        `resumo às ${data.digestTime}${data.weeklyEnabled ? ` (e o da semana, ${weekdayName(data.weeklyDay)})` : ''}`,
        changed ? `${changed} ${changed === 1 ? 'aviso ajustado' : 'avisos ajustados'}` : 'todos os avisos na hora',
      ].join(' · ')
    : 'Escolha quais avisos chegam na hora, só no resumo do dia ou nunca.'

  return (
    <Card>
      <CardHeader>
        <CardTitle>Preferências de notificações</CardTitle>
        <CardDescription>{summary}</CardDescription>
      </CardHeader>
      <CardContent>
        <Button variant="outline" asChild>
          <Link to="/notificacoes/preferencias"><SlidersHorizontalIcon /> Ajustar avisos</Link>
        </Button>
      </CardContent>
    </Card>
  )
}
