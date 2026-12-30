import { useQuery } from '@tanstack/react-query'
import { Link } from 'react-router-dom'
import { adminApi } from '../../api/banking'
import { ErrorPanel, LoadingPanel } from '../../components/LoadState'
import { PageHeader } from '../../components/PageHeader'
import { queryKeys } from '../../lib/queryKeys'
import { formatCurrency, formatNumber } from '../../lib/format'

export function AdminOverviewPage() {
  const dashboardQuery = useQuery({ queryKey: queryKeys.adminDashboard, queryFn: adminApi.dashboard })

  return (
    <>
      <PageHeader
        eyebrow="ADMINISTRATION"
        title="Operations overview"
        description="A live snapshot of customers, deposits, and today's activity."
        actions={
          <span className="secure-label">
            <span className="status-dot" /> Admin access
          </span>
        }
      />

      {dashboardQuery.isPending ? (
        <LoadingPanel label="Loading institution metrics…" />
      ) : dashboardQuery.isError ? (
        <ErrorPanel message={dashboardQuery.error.message} onRetry={() => void dashboardQuery.refetch()} />
      ) : (
        <>
          <section className="metric-grid metric-grid-wide">
            <article className="metric-card">
              <span className="metric-label">Total customers</span>
              <strong className="metric-value">{formatNumber(dashboardQuery.data.totalCustomers)}</strong>
              <small>{formatNumber(dashboardQuery.data.activeCustomers)} active</small>
            </article>
            <article className="metric-card">
              <span className="metric-label">Total accounts</span>
              <strong className="metric-value">{formatNumber(dashboardQuery.data.totalAccounts)}</strong>
              <small>Across all branches</small>
            </article>
            <article className="metric-card">
              <span className="metric-label">Total deposits</span>
              <strong className="metric-value">{formatCurrency(dashboardQuery.data.totalDeposits)}</strong>
              <small>Customer balances under management</small>
            </article>
            <article className="metric-card">
              <span className="metric-label">Transactions today</span>
              <strong className="metric-value">{formatNumber(dashboardQuery.data.transactionsToday)}</strong>
              <small>{formatCurrency(dashboardQuery.data.transferVolumeToday)} transferred</small>
            </article>
          </section>

          <section className="content-grid">
            <article className="surface-card">
              <span className="eyebrow">CUSTOMERS</span>
              <h2>Manage customer access</h2>
              <p className="muted">Search customers, suspend accounts, or grant administrator access.</p>
              <Link className="button button-primary" to="/admin/customers">
                Open customer directory
              </Link>
            </article>
            <article className="surface-card">
              <span className="eyebrow">ACCOUNTS</span>
              <h2>Review all accounts</h2>
              <p className="muted">Filter by product or status and freeze accounts when needed.</p>
              <Link className="button button-outline" to="/admin/accounts">
                Open account register
              </Link>
            </article>
            <article className="surface-card">
              <span className="eyebrow">BRANCHES</span>
              <h2>Manage bank branches</h2>
              <p className="muted">Add new branches, update contact details, or deactivate a branch.</p>
              <Link className="button button-outline" to="/admin/branches">
                Open branch directory
              </Link>
            </article>
            <article className="surface-card">
              <span className="eyebrow">TELLER DESK</span>
              <h2>Post transactions</h2>
              <p className="muted">Deposit, withdraw, or transfer funds on behalf of a customer.</p>
              <Link className="button button-dark" to="/admin/operations">
                Open teller desk
              </Link>
            </article>
          </section>
        </>
      )}
    </>
  )
}
