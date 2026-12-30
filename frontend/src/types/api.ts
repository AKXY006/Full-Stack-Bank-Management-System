export type Role = 'CUSTOMER' | 'ADMIN'

export type UserStatus = 'ACTIVE' | 'SUSPENDED' | 'CLOSED'

export type AccountType = 'SAVING' | 'CURRENT' | 'FIXED_DEPOSIT'

export type AccountStatus = 'ACTIVE' | 'FROZEN' | 'CLOSED'

export type TransactionType =
  | 'ACCOUNT_OPENING'
  | 'DEPOSIT'
  | 'WITHDRAWAL'
  | 'TRANSFER'
  | 'REVERSAL'
  | 'FEE'

export type TransactionStatus = 'SUCCESS' | 'FAILED' | 'PENDING' | 'REVERSED'

export type EntryDirection = 'DEBIT' | 'CREDIT'

/** Envelope returned by every controller except the auth token endpoints. */
export interface ApiEnvelope<T> {
  statusCode: number
  success: boolean
  message: string
  data: T
  timestamp: string
}

/** Shape of GlobalExceptionHandler.ErrorResponse. */
export interface ApiErrorBody {
  timestamp?: string
  status?: number
  code?: string
  message?: string
  path?: string
  fieldErrors?: Record<string, string> | null
}

export interface PageResponse<T> {
  content: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
  first: boolean
  last: boolean
}

export interface User {
  id: number
  fullName: string
  email: string
  phone: string | null
  role: Role
  status: UserStatus
  createdAt: string
}

export interface AuthResponse {
  token: string
  refreshToken: string
  tokenType: string
  expiresIn: number
  user: User
}

export interface Address {
  addressId: number
  street: string
  city: string
  state: string
  pincode: string
}

export interface Bank {
  bankId: number
  bankName: string
  ifscCode: string
  branchName: string
  contactNumber: string
  email: string | null
  active: boolean
  address: Address
  createdAt: string
}

export interface Account {
  accountId: number
  accountNumber: number
  accountHolderName: string
  accountType: AccountType
  status: AccountStatus
  balance: number
  currency: string
  interestRate: number
  bankId: number
  bankName: string
  branchName: string
  ifscCode: string
  openedAt: string
  closedAt: string | null
}

export interface AccountSummary {
  totalBalance: number
  accountCount: number
  activeAccountCount: number
  accountsByType: Partial<Record<AccountType, number>>
}

export interface TransactionParty {
  accountNumber: number | null
  name: string | null
  bankName: string | null
  branchName: string | null
  ifscCode: string | null
}

export interface TransactionEntry {
  entryId: number
  reference: string
  type: TransactionType
  status: TransactionStatus
  direction: EntryDirection
  amount: number
  balanceAfter: number
  currency: string
  description: string | null
  counterpartyAccountNumber: number | null
  accountNumber?: number | null
  accountHolderName?: string | null
  bankName?: string | null
  branchName?: string | null
  counterpartyName?: string | null
  counterpartyBankName?: string | null
  counterpartyBranchName?: string | null
  sender?: TransactionParty | null
  receiver?: TransactionParty | null
  occurredAt: string
}

export interface TransactionDetail {
  reference: string
  type: TransactionType
  status: TransactionStatus
  amount: number
  currency: string
  description: string | null
  initiatedBy: string
  createdAt: string
  sender?: TransactionParty | null
  receiver?: TransactionParty | null
  entries: TransactionEntry[]
}

export interface RecipientLookup {
  accountNumber: number
  accountHolderName: string
  accountType: AccountType
  status: AccountStatus
  bankName: string | null
  branchName: string | null
  ifscCode: string | null
}

export interface DashboardSummary {
  totalBalance: number
  accountCount: number
  activeAccountCount: number
  creditsThisMonth: number
  debitsThisMonth: number
  recentTransactions: TransactionEntry[]
}

export interface AdminDashboardSummary {
  totalCustomers: number
  activeCustomers: number
  totalAccounts: number
  totalDeposits: number
  transactionsToday: number
  transferVolumeToday: number
}

export interface Customer {
  id: number
  fullName: string
  email: string
  phone: string | null
  role: Role
  status: UserStatus
  createdAt: string
  lastLoginAt: string | null
  accountCount: number
}

export interface Beneficiary {
  id: number
  name: string
  accountNumber: number
  bankName: string | null
  nickname: string | null
  createdAt: string
}

export interface MessageResponse {
  message: string
}
