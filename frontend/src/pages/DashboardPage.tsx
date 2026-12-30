import { useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { Link } from 'react-router-dom'
import { useAuth } from '../auth/context'
import { accountsApi, dashboardApi } from '../api/banking'
import { PageHeader } from '../components/PageHeader'
import { LoadingPanel, ErrorPanel } from '../components/LoadState'
import { EmptyState } from '../components/EmptyState'
import { queryKeys } from '../lib/queryKeys'
import {
  accountTypeLabel,
  formatCurrency,
  formatDateTime,
  greeting,
  maskAccountNumber,
  partyBank,
  partyName,
  titleCase,
  transactionHeadline,
} from '../lib/format'

export function DashboardPage() {
  const { user } = useAuth()
  const [balanceVisible, setBalanceVisible] = useState(true)
  const [today] = useState(() => new Date())

  const dashboardQuery = useQuery({ queryKey: queryKeys.dashboard, queryFn: dashboardApi.summary })
  const accountsQuery = useQuery({ queryKey: queryKeys.accounts, queryFn: accountsApi.list })

  const firstName = user?.fullName?.split(' ')[0] || 'there'
  const accounts = accountsQuery.data ?? []
  const dashboard = dashboardQuery.data

  return (
    <>
      <PageHeader
        eyebrow="PERSONAL BANKING"
        title={`${greeting(today)}, ${firstName}`}
        actions={
          <span className="secure-label">
            <span className="status-dot" /> Secure session
          </span>
        }
      />

      <section className="welcome-strip">
        <div>
          <span className="welcome-spark">✦</span>
          <strong>Your finances at a glance</strong>
          <span>Balances update from your linked accounts.</span>
        </div>
        <span className="today-label">
          {today.toLocaleDateString('en-IN', { weekday: 'long', day: 'numeric', month: 'long' })}
        </span>
      </section>

      {dashboardQuery.isPending ? (
        <LoadingPanel label="Loading your secure dashboard…" />
      ) : dashboardQuery.isError ? (
        <ErrorPanel message={dashboardQuery.error.message} onRetry={() => void dashboardQuery.refetch()} />
      ) : !dashboard ? (
        <LoadingPanel label="Preparing your dashboard…" />
      ) : (
        <>
          <section className="overview-grid">
            <article className="balance-card">
              <div className="balance-card-top">
                <span className="balance-label">TOTAL ACCOUNT BALANCE</span>
                <button
                  className="visibility-button"
                  type="button"
                  onClick={() => setBalanceVisible((visible) => !visible)}
                  aria-label={balanceVisible ? 'Hide balance' : 'Show balance'}
                >
                  {balanceVisible ? '◉' : '◎'}
                </button>
              </div>
              <strong className="balance-amount">
                {balanceVisible ? formatCurrency(dashboard.totalBalance) : '₹ ••••••'}
              </strong>
              <span className="balance-caption">
                {dashboard.accountCount} linked account{dashboard.accountCount === 1 ? '' : 's'} ·{' '}
                {dashboard.activeAccountCount} active
              </span>
              <span className="balance-orbit orbit-one" />
              <span className="balance-orbit orbit-two" />
            </article>

            <article className="quick-card">
              <div className="section-heading">
                <div>
                  <span className="eyebrow">GET STARTED</span>
                  <h2>Your accounts</h2>
                </div>
                <Link className="text-button" to="/accounts">
                  View all →
                </Link>
              </div>
              {accountsQuery.isPending ? (
                <p className="empty-copy">Loading your accounts…</p>
              ) : accountsQuery.isError ? (
                <ErrorPanel message={accountsQuery.error.message} onRetry={() => void accountsQuery.refetch()} />
              ) : accounts.length === 0 ? (
                <EmptyState
                  title="Start with your first account"
                  description="Choose a branch and open an account in a few steps."
                  action={
                    <Link className="button button-dark" to="/accounts">
                      Open account
                    </Link>
                  }
                />
              ) : (
                <div className="mini-account-list">
                  {accounts.slice(0, 3).map((account) => (
                    <Link className="mini-account" key={account.accountId} to={`/accounts/${account.accountId}`}>
                      <span className="account-symbol">B</span>
                      <span className="mini-account-info">
                        <strong>{accountTypeLabel(account.accountType)} account</strong>
                        <small>{maskAccountNumber(account.accountNumber)}</small>
                      </span>
                      <strong>{formatCurrency(account.balance)}</strong>
                    </Link>
                  ))}
                </div>
              )}
            </article>

            <article className="transfer-card">
              <span className="eyebrow">MOVE MONEY</span>
              <h2>Make a transfer</h2>
              <p>Send money from one of your accounts to another account instantly.</p>
              <Link className="button button-dark" to="/transfer">
                Transfer money <span>→</span>
              </Link>
              <span className="transfer-art" aria-hidden="true">
                ⇄
              </span>
            </article>
          </section>

          <section className="metric-grid">
            <article className="metric-card">
              <span className="metric-label">Credits this month</span>
              <strong className="metric-value metric-positive">{formatCurrency(dashboard.creditsThisMonth)}</strong>
            </article>
            <article className="metric-card">
              <span className="metric-label">Debits this month</span>
              <strong className="metric-value">{formatCurrency(dashboard.debitsThisMonth)}</strong>
            </article>
            <article className="metric-card">
              <span className="metric-label">Active accounts</span>
              <strong className="metric-value">{dashboard.activeAccountCount}</strong>
            </article>
          </section>

          <section className="surface-card recent-card">
            <div className="section-heading">
              <div>
                <span className="eyebrow">ACTIVITY</span>
                <h2>Recent transactions</h2>
              </div>
              <Link className="text-button" to="/accounts">
                Statements →
              </Link>
            </div>
            {dashboard.recentTransactions.length === 0 ? (
              <p className="empty-copy">No transactions yet. Open an account and make your first deposit.</p>
            ) : (
              <div className="txn-list">
                {dashboard.recentTransactions.map((entry) => (
                  <div className="txn-row" key={entry.entryId}>
                    <span className={`txn-direction ${entry.direction === 'CREDIT' ? 'credit' : 'debit'}`}>
                      {entry.direction === 'CREDIT' ? '↓' : '↑'}
                    </span>
                    <div className="txn-copy">
                      <strong>{transactionHeadline(entry)}</strong>
                      <small>
                        From {partyName(entry.sender)} · {partyBank(entry.sender)}
                      </small>
                      <small>
                        To {partyName(entry.receiver)} · {partyBank(entry.receiver)}
                      </small>
                      <small>
                        {titleCase(entry.type)} · {entry.description || entry.reference} ·{' '}
                        {formatDateTime(entry.occurredAt)}
                      </small>
                    </div>
                    <span className={`txn-amount ${entry.direction === 'CREDIT' ? 'credit' : 'debit'}`}>
                      {entry.direction === 'CREDIT' ? '+' : '−'}
                      {formatCurrency(entry.amount)}
                    </span>
                  </div>
                ))}
              </div>
            )}
          </section>
        </>
      )}
    </>
  )
}
