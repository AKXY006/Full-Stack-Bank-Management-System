import { useState } from 'react'
import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { adminApi } from '../../api/banking'
import type { Customer, Role, UserStatus } from '../../types/api'
import { Banner } from '../../components/Banner'
import { ErrorPanel, LoadingPanel } from '../../components/LoadState'
import { PageHeader } from '../../components/PageHeader'
import { Pagination } from '../../components/Pagination'
import { StatusBadge } from '../../components/StatusBadge'
import { queryKeys } from '../../lib/queryKeys'
import { formatDate, formatDateTime, initialsOf } from '../../lib/format'

const userStatuses: UserStatus[] = ['ACTIVE', 'SUSPENDED', 'CLOSED']

export function AdminCustomersPage() {
  const queryClient = useQueryClient()
  const [search, setSearch] = useState('')
  const [appliedQuery, setAppliedQuery] = useState('')
  const [page, setPage] = useState(0)
  const [banner, setBanner] = useState('')
  const [notice, setNotice] = useState('')

  const customersQuery = useQuery({
    queryKey: queryKeys.adminCustomers({ query: appliedQuery, page, size: 20 }),
    queryFn: () => adminApi.customers({ query: appliedQuery || undefined, page, size: 20 }),
    placeholderData: keepPreviousData,
  })

  const invalidate = () => {
    void queryClient.invalidateQueries({ queryKey: ['admin', 'customers'] })
    void queryClient.invalidateQueries({ queryKey: queryKeys.adminDashboard })
  }

  const statusMutation = useMutation({
    mutationFn: ({ userId, status }: { userId: number; status: UserStatus }) =>
      adminApi.updateCustomerStatus(userId, status),
    onSuccess: (customer: Customer) => {
      setBanner('')
      setNotice(`${customer.fullName} is now ${customer.status.toLowerCase()}.`)
      invalidate()
    },
    onError: (error) => setBanner(error.message),
  })

  const roleMutation = useMutation({
    mutationFn: ({ userId, role }: { userId: number; role: Role }) => adminApi.updateCustomerRole(userId, role),
    onSuccess: (customer: Customer) => {
      setBanner('')
      setNotice(`${customer.fullName} is now ${customer.role === 'ADMIN' ? 'an administrator' : 'a customer'}.`)
      invalidate()
    },
    onError: (error) => setBanner(error.message),
  })

  const customers = customersQuery.data?.content ?? []
  const busy = statusMutation.isPending || roleMutation.isPending

  return (
    <>
      <PageHeader
        eyebrow="ADMINISTRATION"
        title="Customers"
        description="Search the customer base and control access, roles, and account status."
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
            <span className="eyebrow">CUSTOMER DIRECTORY</span>
            <h2>{customersQuery.data?.totalElements ?? 0} registered customers</h2>
          </div>
          <form
            className="search-form"
            onSubmit={(event) => {
              event.preventDefault()
              setPage(0)
              setAppliedQuery(search.trim())
            }}
          >
            <input
              type="search"
              placeholder="Search by name or email"
              value={search}
              onChange={(event) => setSearch(event.target.value)}
              aria-label="Search customers"
            />
            <button className="button button-outline button-small" type="submit">
              Search
            </button>
          </form>
        </div>

        {customersQuery.isPending ? (
          <LoadingPanel label="Loading customers…" />
        ) : customersQuery.isError ? (
          <ErrorPanel message={customersQuery.error.message} onRetry={() => void customersQuery.refetch()} />
        ) : customers.length === 0 ? (
          <p className="empty-copy">No customers match this search.</p>
        ) : (
          <div className="table-wrap">
            <table className="data-table">
              <thead>
                <tr>
                  <th scope="col">Customer</th>
                  <th scope="col">Role</th>
                  <th scope="col">Status</th>
                  <th scope="col" className="numeric">
                    Accounts
                  </th>
                  <th scope="col">Joined</th>
                  <th scope="col">Last sign-in</th>
                  <th scope="col">Actions</th>
                </tr>
              </thead>
              <tbody>
                {customers.map((customer) => (
                  <tr key={customer.id}>
                    <td>
                      <span className="customer-cell">
                        <span className="avatar">{initialsOf(customer.fullName)}</span>
                        <span>
                          <span className="cell-strong">{customer.fullName}</span>
                          <small className="cell-sub">{customer.email}</small>
                        </span>
                      </span>
                    </td>
                    <td>
                      <StatusBadge status={customer.role} />
                    </td>
                    <td>
                      <select
                        className="inline-select"
                        aria-label={`Status for ${customer.fullName}`}
                        value={customer.status}
                        disabled={busy}
                        onChange={(event) =>
                          statusMutation.mutate({ userId: customer.id, status: event.target.value as UserStatus })
                        }
                      >
                        {userStatuses.map((status) => (
                          <option key={status} value={status}>
                            {status}
                          </option>
                        ))}
                      </select>
                    </td>
                    <td className="numeric">{customer.accountCount}</td>
                    <td>{formatDate(customer.createdAt)}</td>
                    <td>{customer.lastLoginAt ? formatDateTime(customer.lastLoginAt) : 'Never'}</td>
                    <td>
                      <button
                        className="text-button"
                        type="button"
                        disabled={busy}
                        onClick={() =>
                          roleMutation.mutate({
                            userId: customer.id,
                            role: customer.role === 'ADMIN' ? 'CUSTOMER' : 'ADMIN',
                          })
                        }
                      >
                        {customer.role === 'ADMIN' ? 'Make customer' : 'Make admin'}
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        <Pagination
          page={customersQuery.data?.page ?? 0}
          totalPages={customersQuery.data?.totalPages ?? 0}
          totalElements={customersQuery.data?.totalElements ?? 0}
          onPageChange={setPage}
        />
      </section>
    </>
  )
}
