import { useState } from 'react'
import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { adminApi } from '../../api/banking'
import type { AccountStatus, AccountType } from '../../types/api'
import { Banner } from '../../components/Banner'
import { ErrorPanel, LoadingPanel } from '../../components/LoadState'
import { PageHeader } from '../../components/PageHeader'
import { Pagination } from '../../components/Pagination'
import { StatusBadge } from '../../components/StatusBadge'
import { queryKeys } from '../../lib/queryKeys'
import { accountTypeLabel, formatCurrency, formatDate, maskAccountNumber } from '../../lib/format'

const accountStatuses: AccountStatus[] = ['ACTIVE', 'FROZEN', 'CLOSED']
const accountTypes: AccountType[] = ['SAVING', 'CURRENT', 'FIXED_DEPOSIT']

export function AdminAccountsPage() {
  const queryClient = useQueryClient()
  const [status, setStatus] = useState<AccountStatus | ''>('')
  const [accountType, setAccountType] = useState<AccountType | ''>('')
  const [page, setPage] = useState(0)
  const [banner, setBanner] = useState('')
  const [notice, setNotice] = useState('')

  const accountsQuery = useQuery({
    queryKey: queryKeys.adminAccounts({ status: status || undefined, accountType: accountType || undefined, page, size: 20 }),
    queryFn: () =>
      adminApi.accounts({
        status: status || undefined,
        accountType: accountType || undefined,
        page,
        size: 20,
      }),
    placeholderData: keepPreviousData,
  })

  const updateStatus = useMutation({
    mutationFn: ({ accountId, nextStatus }: { accountId: number; nextStatus: AccountStatus }) =>
      adminApi.updateAccountStatus(accountId, nextStatus),
    onSuccess: (account) => {
      setBanner('')
      setNotice(`Account ${maskAccountNumber(account.accountNumber)} is now ${account.status.toLowerCase()}.`)
      void queryClient.invalidateQueries({ queryKey: ['admin', 'accounts'] })
      void queryClient.invalidateQueries({ queryKey: queryKeys.accounts })
      void queryClient.invalidateQueries({ queryKey: queryKeys.adminDashboard })
    },
    onError: (error) => setBanner(error.message),
  })

  const accounts = accountsQuery.data?.content ?? []

  return (
    <>
      <PageHeader
        eyebrow="ADMINISTRATION"
        title="Account register"
        description="Review every account and freeze or close accounts that need attention."
      />

      {banner && (
        <Banner tone="error" onDismiss={() => setBanner('')}>
          {banner}
        </Banner>
      )}
      {notice && (
        <Banner tone="success" onDismiss={() => setNotice('')}>
          {notice}
        </Banner>
      )}

      <section className="surface-card">
        <div className="section-heading">
          <div>
            <span className="eyebrow">ALL ACCOUNTS</span>
            <h2>{accountsQuery.data?.totalElements ?? 0} accounts</h2>
          </div>
          <div className="filter-row">
            <label>
              Status
              <select
                value={status}
                onChange={(event) => {
                  setStatus(event.target.value as AccountStatus | '')
                  setPage(0)
                }}
              >
                <option value="">All</option>
                {accountStatuses.map((value) => (
                  <option key={value} value={value}>
                    {value}
                  </option>
                ))}
              </select>
            </label>
            <label>
              Product
              <select
                value={accountType}
                onChange={(event) => {
                  setAccountType(event.target.value as AccountType | '')
                  setPage(0)
                }}
              >
                <option value="">All</option>
                {accountTypes.map((value) => (
                  <option key={value} value={value}>
                    {accountTypeLabel(value)}
                  </option>
                ))}
              </select>
            </label>
          </div>
        </div>

        {accountsQuery.isPending ? (
          <LoadingPanel label="Loading accounts…" />
        ) : accountsQuery.isError ? (
          <ErrorPanel message={accountsQuery.error.message} onRetry={() => void accountsQuery.refetch()} />
        ) : accounts.length === 0 ? (
          <p className="empty-copy">No accounts match these filters.</p>
        ) : (
          <div className="table-wrap">
            <table className="data-table">
              <thead>
                <tr>
                  <th scope="col">Account</th>
                  <th scope="col">Holder</th>
                  <th scope="col">Branch</th>
                  <th scope="col">Product</th>
                  <th scope="col" className="numeric">
                    Balance
                  </th>
                  <th scope="col">Status</th>
                  <th scope="col">Opened</th>
                  <th scope="col">Set status</th>
                </tr>
              </thead>
              <tbody>
                {accounts.map((account) => (
                  <tr key={account.accountId}>
                    <td>
                      <span className="cell-strong">{maskAccountNumber(account.accountNumber)}</span>
                      <small className="cell-sub">{account.ifscCode}</small>
                    </td>
                    <td>{account.accountHolderName}</td>
                    <td>
                      {account.bankName}
                      <small className="cell-sub">{account.branchName}</small>
                    </td>
                    <td>{accountTypeLabel(account.accountType)}</td>
                    <td className="numeric">{formatCurrency(account.balance)}</td>
                    <td>
                      <StatusBadge status={account.status} />
                    </td>
                    <td>{formatDate(account.openedAt)}</td>
                    <td>
                      <select
                        className="inline-select"
                        aria-label={`Status for account ${account.accountNumber}`}
                        value={account.status}
                        disabled={updateStatus.isPending}
                        onChange={(event) =>
                          updateStatus.mutate({
                            accountId: account.accountId,
                            nextStatus: event.target.value as AccountStatus,
                          })
                        }
                      >
                        {accountStatuses.map((value) => (
                          <option key={value} value={value}>
                            {value}
                          </option>
                        ))}
                      </select>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        <Pagination
          page={accountsQuery.data?.page ?? 0}
          totalPages={accountsQuery.data?.totalPages ?? 0}
          totalElements={accountsQuery.data?.totalElements ?? 0}
          onPageChange={setPage}
        />
      </section>
    </>
  )
}
