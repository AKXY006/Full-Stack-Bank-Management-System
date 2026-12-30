import type { AdminAccountFilters, PageParams } from '../api/banking'

export const queryKeys = {
  dashboard: ['dashboard'] as const,
  accounts: ['accounts'] as const,
  account: (accountId: number) => ['accounts', accountId] as const,
  recipientLookup: (accountNumber: number) => ['accounts', 'recipient-lookup', accountNumber] as const,
  accountTransactions: (accountId: number, page: number, size: number) =>
    ['accounts', accountId, 'transactions', { page, size }] as const,
  statement: (accountId: number, from: string, to: string, page: number, size: number) =>
    ['accounts', accountId, 'statement', { from, to, page, size }] as const,
  banks: ['banks'] as const,
  beneficiaries: ['beneficiaries'] as const,
  transactions: (params: PageParams) => ['transactions', params] as const,
  adminDashboard: ['admin', 'dashboard'] as const,
  adminCustomers: (params: PageParams & { query?: string }) => ['admin', 'customers', params] as const,
  adminCustomer: (userId: number) => ['admin', 'customers', userId] as const,
  adminAccounts: (params: AdminAccountFilters) => ['admin', 'accounts', params] as const,
  adminTransactions: (params: PageParams) => ['admin', 'transactions', params] as const,
}
