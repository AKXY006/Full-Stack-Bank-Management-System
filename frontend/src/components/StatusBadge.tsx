import { titleCase } from '../lib/format'

const toneByStatus: Record<string, string> = {
  ACTIVE: 'positive',
  SUCCESS: 'positive',
  CREDIT: 'positive',
  ADMIN: 'brand',
  FROZEN: 'warning',
  PENDING: 'warning',
  SUSPENDED: 'warning',
  FAILED: 'negative',
  DEBIT: 'neutral',
  CLOSED: 'neutral',
  REVERSED: 'neutral',
  CUSTOMER: 'neutral',
}

interface StatusBadgeProps {
  status: string
  label?: string
}

export function StatusBadge({ status, label }: StatusBadgeProps) {
  const tone = toneByStatus[status] ?? 'neutral'
  return <span className={`status-badge status-${tone}`}>{label ?? titleCase(status)}</span>
}
