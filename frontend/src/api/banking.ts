import { api, toQuery } from './client'
import type {
  Account,
  AccountStatus,
  AccountSummary,
  AccountType,
  AdminDashboardSummary,
  Bank,
  Beneficiary,
  Customer,
  DashboardSummary,
  MessageResponse,
  PageResponse,
  RecipientLookup,
  Role,
  TransactionDetail,
  TransactionEntry,
  UserStatus,
} from '../types/api'

export interface PageParams {
  page?: number
  size?: number
  sort?: string
}

export interface OpenAccountInput {
  accountType: AccountType
  initialDeposit: number
}

export interface MoneyInput {
  accountNumber: number
  amount: number
  description?: string
  idempotencyKey?: string
}

export interface TransferInput {
  senderAccountNumber: number
  receiverAccountNumber: number
  amount: number
  description?: string
  idempotencyKey?: string
}

export interface BeneficiaryInput {
  name: string
  accountNumber: number
  bankName?: string
  nickname?: string
}

export const accountsApi = {
  list: () => api<Account[]>('/account'),

  page: (params: PageParams = {}) =>
    api<PageResponse<Account>>(`/account/pagination${toQuery({ ...params })}`),

  summary: () => api<AccountSummary>('/account/summary'),

  get: (accountId: number) => api<Account>(`/account/${accountId}`),

  lookupRecipient: (accountNumber: number) =>
    api<RecipientLookup>(`/account/lookup${toQuery({ accountNumber })}`),

  open: (bankId: number, input: OpenAccountInput) =>
    api<Account>(`/account/${bankId}`, { method: 'POST', body: input }),

  close: (accountId: number) => api<Account>(`/account/${accountId}`, { method: 'DELETE' }),

  transactions: (accountId: number, params: PageParams = {}) =>
    api<PageResponse<TransactionEntry>>(`/account/${accountId}/transactions${toQuery({ ...params })}`),

  statement: (accountId: number, params: PageParams & { from?: string; to?: string } = {}) =>
    api<PageResponse<TransactionEntry>>(`/account/${accountId}/statement${toQuery({ ...params })}`),
}

export interface BankAddressInput {
  street: string
  city: string
  state: string
  pincode: string
}

export interface BankInput {
  bankName: string
  ifscCode: string
  branchName: string
  contactNumber: string
  email?: string
  address: BankAddressInput
}

export type UpdateBankInput = Partial<Omit<BankInput, 'ifscCode'>> & {
  active?: boolean
}

export const banksApi = {
  list: () => api<Bank[]>('/bank'),
  get: (bankId: number) => api<Bank>(`/bank/${bankId}`),

  create: (input: BankInput) => api<Bank>('/bank', { method: 'POST', body: input }),

  update: (bankId: number, input: UpdateBankInput) =>
    api<Bank>(`/bank/${bankId}`, { method: 'PUT', body: input }),

  remove: (bankId: number) => api<MessageResponse>(`/bank/${bankId}`, { method: 'DELETE' }),
}

export const transactionsApi = {
  deposit: (input: MoneyInput) =>
    api<TransactionEntry>('/transactions/deposit', { method: 'POST', body: input }),

  withdraw: (input: MoneyInput) =>
    api<TransactionEntry>('/transactions/withdraw', { method: 'POST', body: input }),

  transfer: (input: TransferInput) =>
    api<TransactionEntry>('/transactions/transfer', { method: 'POST', body: input }),

  page: (params: PageParams = {}) =>
    api<PageResponse<TransactionEntry>>(`/transactions${toQuery({ ...params })}`),

  get: (reference: string) => api<TransactionDetail>(`/transactions/${encodeURIComponent(reference)}`),
}

export const beneficiariesApi = {
  list: () => api<Beneficiary[]>('/beneficiaries'),

  create: (input: BeneficiaryInput) =>
    api<Beneficiary>('/beneficiaries', { method: 'POST', body: input }),

  update: (beneficiaryId: number, input: Omit<BeneficiaryInput, 'accountNumber'>) =>
    api<Beneficiary>(`/beneficiaries/${beneficiaryId}`, { method: 'PUT', body: input }),

  remove: (beneficiaryId: number) =>
    api<{ message: string }>(`/beneficiaries/${beneficiaryId}`, { method: 'DELETE' }),
}

export const dashboardApi = {
  summary: () => api<DashboardSummary>('/dashboard'),
}

export interface AdminAccountFilters {
  status?: AccountStatus
  accountType?: AccountType
  page?: number
  size?: number
}

export const adminApi = {
  dashboard: () => api<AdminDashboardSummary>('/admin/dashboard'),

  customers: (params: PageParams & { query?: string } = {}) =>
    api<PageResponse<Customer>>(`/admin/customers${toQuery({ ...params })}`),

  customer: (userId: number) => api<Customer>(`/admin/customers/${userId}`),

  updateCustomerStatus: (userId: number, status: UserStatus) =>
    api<Customer>(`/admin/customers/${userId}/status`, { method: 'PATCH', body: { status } }),

  updateCustomerRole: (userId: number, role: Role) =>
    api<Customer>(`/admin/customers/${userId}/role`, { method: 'PATCH', body: { role } }),

  accounts: (params: AdminAccountFilters = {}) =>
    api<PageResponse<Account>>(`/admin/accounts${toQuery({ ...params })}`),

  updateAccountStatus: (accountId: number, status: AccountStatus) =>
    api<Account>(`/admin/accounts/${accountId}/status`, { method: 'PATCH', body: { status } }),

  deposit: (input: MoneyInput) =>
    api<TransactionEntry>('/admin/accounts/deposit', { method: 'POST', body: input }),

  withdraw: (input: MoneyInput) =>
    api<TransactionEntry>('/admin/accounts/withdraw', { method: 'POST', body: input }),

  transfer: (input: TransferInput) =>
    api<TransactionEntry>('/admin/transfers', { method: 'POST', body: input }),

  transactions: (params: PageParams = {}) =>
    api<PageResponse<TransactionDetail>>(`/admin/transactions${toQuery({ ...params })}`),
}
