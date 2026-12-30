const currencyFormatter = new Intl.NumberFormat('en-IN', {
  style: 'currency',
  currency: 'INR',
  maximumFractionDigits: 2,
})

const compactFormatter = new Intl.NumberFormat('en-IN', {
  notation: 'compact',
  maximumFractionDigits: 2,
})

export function formatCurrency(amount: number | null | undefined): string {
  return currencyFormatter.format(Number(amount ?? 0))
}

export function formatCompactCurrency(amount: number | null | undefined): string {
  return `₹${compactFormatter.format(Number(amount ?? 0))}`
}

export function formatNumber(value: number | null | undefined): string {
  return new Intl.NumberFormat('en-IN').format(Number(value ?? 0))
}

export function maskAccountNumber(accountNumber: number | string | null | undefined): string {
  const value = String(accountNumber ?? '')
  return value.length <= 4 ? `•••• ${value}` : `•••• ${value.slice(-4)}`
}

export function formatDateTime(value: string | null | undefined): string {
  if (!value) {
    return '—'
  }
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) {
    return '—'
  }
  return date.toLocaleString('en-IN', {
    day: '2-digit',
    month: 'short',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  })
}

export function formatDate(value: string | null | undefined): string {
  if (!value) {
    return '—'
  }
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) {
    return '—'
  }
  return date.toLocaleDateString('en-IN', { day: '2-digit', month: 'short', year: 'numeric' })
}

export function initialsOf(name: string | null | undefined): string {
  if (!name) {
    return 'BK'
  }
  return name
    .trim()
    .split(/\s+/)
    .slice(0, 2)
    .map((part) => part[0]?.toUpperCase() ?? '')
    .join('')
}

export function accountTypeLabel(type: string): string {
  const labels: Record<string, string> = {
    SAVING: 'Savings',
    CURRENT: 'Current',
    FIXED_DEPOSIT: 'Fixed deposit',
  }
  return labels[type] ?? type
}

export function titleCase(value: string): string {
  return value
    .toLowerCase()
    .split('_')
    .map((part) => part.charAt(0).toUpperCase() + part.slice(1))
    .join(' ')
}

export function greeting(date = new Date()): string {
  const hour = date.getHours()
  if (hour < 12) return 'Good morning'
  if (hour < 18) return 'Good afternoon'
  return 'Good evening'
}

export interface PartyLike {
  accountNumber?: number | null
  name?: string | null
  bankName?: string | null
  branchName?: string | null
  ifscCode?: string | null
}

export function partyName(party: PartyLike | null | undefined, fallback = 'Bankly'): string {
  return party?.name?.trim() || fallback
}

export function partyBank(party: PartyLike | null | undefined): string {
  const bankName = party?.bankName?.trim()
  const branchName = party?.branchName?.trim()
  if (bankName && branchName) {
    return `${bankName} · ${branchName}`
  }
  return bankName || branchName || '—'
}

export function transactionHeadline(entry: {
  type: string
  direction: string
  sender?: PartyLike | null
  receiver?: PartyLike | null
}): string {
  if (entry.type === 'TRANSFER') {
    return entry.direction === 'DEBIT'
      ? `Sent to ${partyName(entry.receiver)}`
      : `Received from ${partyName(entry.sender)}`
  }
  if (entry.type === 'DEPOSIT') {
    return `Deposited by ${partyName(entry.sender, 'cash')}`
  }
  if (entry.type === 'WITHDRAWAL') {
    return `Withdrawn by ${partyName(entry.sender)}`
  }
  if (entry.type === 'ACCOUNT_OPENING') {
    return 'Account opened'
  }
  if (entry.type === 'FEE') {
    return 'Bank charges'
  }
  if (entry.type === 'REVERSAL') {
    return 'Bank reversal'
  }
  return titleCase(entry.type)
}
