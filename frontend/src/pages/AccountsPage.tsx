import { useState } from 'react'
import { zodResolver } from '@hookform/resolvers/zod'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useForm, useWatch } from 'react-hook-form'
import { Link } from 'react-router-dom'
import { accountsApi, banksApi } from '../api/banking'
import type { Account } from '../types/api'
import { useAuth } from '../auth/context'
import { PageHeader } from '../components/PageHeader'
import { Banner } from '../components/Banner'
import { EmptyState } from '../components/EmptyState'
import { ErrorPanel, LoadingPanel } from '../components/LoadState'
import { ConfirmDialog } from '../components/ConfirmDialog'
import { StatusBadge } from '../components/StatusBadge'
import { queryKeys } from '../lib/queryKeys'
import { accountTypeLabel, formatCurrency, formatDate, maskAccountNumber } from '../lib/format'
import { applyServerErrors, minimumOpeningDeposit, openAccountSchema } from '../lib/validation'
import type { OpenAccountValues } from '../lib/validation'

export function AccountsPage() {
  const { user } = useAuth()
  const queryClient = useQueryClient()
  const [notice, setNotice] = useState('')
  const [banner, setBanner] = useState('')
  const [closing, setClosing] = useState<Account | null>(null)

  const accountsQuery = useQuery({ queryKey: queryKeys.accounts, queryFn: accountsApi.list })
  const banksQuery = useQuery({ queryKey: queryKeys.banks, queryFn: banksApi.list })

  const {
    register,
    handleSubmit,
    control,
    reset,
    setError,
    formState: { errors },
  } = useForm<OpenAccountValues>({
    resolver: zodResolver(openAccountSchema),
    defaultValues: { bankId: 0, accountType: 'SAVING', initialDeposit: 1000 },
  })

  const accountType = useWatch({ control, name: 'accountType' })
  const minimumDeposit = minimumOpeningDeposit[accountType] ?? 1000

  const openMutation = useMutation({
    mutationFn: (values: OpenAccountValues) =>
      accountsApi.open(values.bankId, {
        accountType: values.accountType,
        initialDeposit: values.initialDeposit,
      }),
    onSuccess: (account) => {
      setBanner('')
      setNotice(`Account ${maskAccountNumber(account.accountNumber)} is ready.`)
      reset({ bankId: 0, accountType: 'SAVING', initialDeposit: 1000 })
      void queryClient.invalidateQueries({ queryKey: queryKeys.accounts })
      void queryClient.invalidateQueries({ queryKey: queryKeys.dashboard })
    },
    onError: (error) => setBanner(applyServerErrors(error, setError)),
  })

  const closeMutation = useMutation({
    mutationFn: (accountId: number) => accountsApi.close(accountId),
    onSuccess: () => {
      setClosing(null)
      setBanner('')
      setNotice('Account closed. Any remaining balance was returned to you.')
      void queryClient.invalidateQueries({ queryKey: queryKeys.accounts })
      void queryClient.invalidateQueries({ queryKey: queryKeys.dashboard })
    },
    onError: (error) => {
      setClosing(null)
      setBanner(error.message)
    },
  })

  const onSubmit = handleSubmit((values) => {
    setBanner('')
    setNotice('')
    openMutation.mutate(values)
  })

  const accounts = accountsQuery.data ?? []
  const activeAccounts = accounts.filter((account) => account.status === 'ACTIVE')

  return (
    <>
      <PageHeader
        eyebrow="YOUR MONEY"
        title="Accounts"
        description={`${accounts.length} account${accounts.length === 1 ? '' : 's'} linked to ${user?.email ?? 'your profile'}`}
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

      {accountsQuery.isPending ? (
        <LoadingPanel label="Loading your accounts…" />
      ) : accountsQuery.isError ? (
        <ErrorPanel message={accountsQuery.error.message} onRetry={() => void accountsQuery.refetch()} />
      ) : accounts.length === 0 ? (
        <div className="surface-card">
          <EmptyState
            title="No accounts yet"
            description="Open your first account using the form below. You choose the branch, product, and opening deposit."
          />
        </div>
      ) : (
        <section className="account-grid">
          {accounts.map((account) => (
            <article className="surface-card account-card" key={account.accountId}>
              <div className="account-card-head">
                <span className="account-symbol">B</span>
                <StatusBadge status={account.status} />
              </div>
              <span className="account-type">{accountTypeLabel(account.accountType)} account</span>
              <strong className="account-balance">{formatCurrency(account.balance)}</strong>
              <span className="account-number">{maskAccountNumber(account.accountNumber)}</span>
              <dl className="account-meta">
                <div>
                  <dt>Branch</dt>
                  <dd>{account.branchName}</dd>
                </div>
                <div>
                  <dt>IFSC</dt>
                  <dd>{account.ifscCode}</dd>
                </div>
                <div>
                  <dt>Opened</dt>
                  <dd>{formatDate(account.openedAt)}</dd>
                </div>
                <div>
                  <dt>Interest</dt>
                  <dd>{Number(account.interestRate).toFixed(2)}% p.a.</dd>
                </div>
              </dl>
              <div className="card-actions">
                <Link className="button button-outline button-small" to={`/accounts/${account.accountId}`}>
                  View &amp; manage
                </Link>
                <button
                  className="button button-danger-ghost button-small"
                  type="button"
                  onClick={() => setClosing(account)}
                  disabled={account.status === 'CLOSED'}
                >
                  Close
                </button>
              </div>
            </article>
          ))}
        </section>
      )}

      <section className="content-grid">
        <article className="surface-card open-account-card">
          <span className="eyebrow">GET STARTED</span>
          <h2>Open an account</h2>
          <p className="muted">Pick a branch and product. The opening deposit must meet the product minimum.</p>

          {banksQuery.isPending ? (
            <LoadingPanel label="Loading branches…" />
          ) : banksQuery.isError ? (
            <ErrorPanel message={banksQuery.error.message} onRetry={() => void banksQuery.refetch()} />
          ) : (banksQuery.data?.length ?? 0) === 0 ? (
            <p className="empty-copy">No bank branches are available yet. Ask an administrator to add a branch first.</p>
          ) : (
            <form className="form-stack compact-form" onSubmit={onSubmit} noValidate>
              <label>
                Bank branch
                <select aria-invalid={Boolean(errors.bankId)} {...register('bankId', { valueAsNumber: true })}>
                  <option value={0}>Select a branch</option>
                  {banksQuery.data?.map((bank) => (
                    <option key={bank.bankId} value={bank.bankId}>
                      {bank.bankName} · {bank.branchName}
                    </option>
                  ))}
                </select>
                {errors.bankId && <span className="field-error">{errors.bankId.message}</span>}
              </label>

              <label>
                Account type
                <select {...register('accountType')}>
                  <option value="SAVING">Savings</option>
                  <option value="CURRENT">Current</option>
                  <option value="FIXED_DEPOSIT">Fixed deposit</option>
                </select>
              </label>

              <label>
                Opening deposit (₹)
                <input
                  type="number"
                  min={minimumDeposit}
                  step="0.01"
                  placeholder={String(minimumDeposit)}
                  aria-invalid={Boolean(errors.initialDeposit)}
                  {...register('initialDeposit', { valueAsNumber: true })}
                />
                <span className="field-help">Minimum {formatCurrency(minimumDeposit)} for this product.</span>
                {errors.initialDeposit && <span className="field-error">{errors.initialDeposit.message}</span>}
              </label>

              <button className="button button-primary button-wide" disabled={openMutation.isPending} type="submit">
                {openMutation.isPending ? 'Opening account…' : 'Open account'} <span aria-hidden="true">→</span>
              </button>
            </form>
          )}
        </article>

        <article className="surface-card">
          <span className="eyebrow">AT A GLANCE</span>
          <h2>Account summary</h2>
          <ul className="summary-list">
            <li>
              <span>Total balance</span>
              <strong>{formatCurrency(activeAccounts.reduce((sum, account) => sum + account.balance, 0))}</strong>
            </li>
            <li>
              <span>Active accounts</span>
              <strong>{activeAccounts.length}</strong>
            </li>
            <li>
              <span>Closed accounts</span>
              <strong>{accounts.filter((account) => account.status === 'CLOSED').length}</strong>
            </li>
          </ul>
          <Link className="button button-outline button-wide" to="/transfer">
            Move money
          </Link>
        </article>
      </section>

      <ConfirmDialog
        open={closing !== null}
        title="Close this account?"
        description={
          closing
            ? `Account ${maskAccountNumber(closing.accountNumber)} will be closed. Any remaining balance is paid out as a ledger entry, and the action cannot be undone.`
            : undefined
        }
        confirmLabel="Close account"
        tone="danger"
        busy={closeMutation.isPending}
        onConfirm={() => closing && closeMutation.mutate(closing.accountId)}
        onCancel={() => setClosing(null)}
      />
    </>
  )
}
