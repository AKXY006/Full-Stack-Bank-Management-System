import { useState } from 'react'
import { zodResolver } from '@hookform/resolvers/zod'
import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useForm } from 'react-hook-form'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { accountsApi, transactionsApi } from '../api/banking'
import { newIdempotencyKey } from '../api/client'
import type { Account } from '../types/api'
import { Banner } from '../components/Banner'
import { ConfirmDialog } from '../components/ConfirmDialog'
import { ErrorPanel, LoadingPanel } from '../components/LoadState'
import { PageHeader } from '../components/PageHeader'
import { Pagination } from '../components/Pagination'
import { StatusBadge } from '../components/StatusBadge'
import { TransactionTable } from '../components/TransactionTable'
import { queryKeys } from '../lib/queryKeys'
import { accountTypeLabel, formatCurrency, formatDate, maskAccountNumber } from '../lib/format'
import { amountSchema } from '../lib/validation'
import type { AmountValues } from '../lib/validation'

export function AccountDetailPage() {
  const params = useParams<{ accountId: string }>()
  const accountId = Number(params.accountId)
  const validAccountId = Number.isInteger(accountId) && accountId > 0
  const navigate = useNavigate()
  const queryClient = useQueryClient()

  const [page, setPage] = useState(0)
  const [fromDate, setFromDate] = useState('')
  const [toDate, setToDate] = useState('')
  const [appliedRange, setAppliedRange] = useState({ from: '', to: '' })
  const [banner, setBanner] = useState('')
  const [notice, setNotice] = useState('')
  const [mode, setMode] = useState<'deposit' | 'withdraw'>('deposit')
  const [closing, setClosing] = useState<Account | null>(null)

  const accountQuery = useQuery({
    queryKey: queryKeys.account(accountId),
    queryFn: () => accountsApi.get(accountId),
    enabled: validAccountId,
  })

  const statementQuery = useQuery({
    queryKey: queryKeys.statement(accountId, appliedRange.from, appliedRange.to, page, 10),
    queryFn: () =>
      accountsApi.statement(accountId, {
        from: appliedRange.from || undefined,
        to: appliedRange.to || undefined,
        page,
        size: 10,
      }),
    enabled: validAccountId && accountQuery.isSuccess,
    placeholderData: keepPreviousData,
  })

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm<AmountValues>({
    resolver: zodResolver(amountSchema),
    defaultValues: { amount: 0, description: '' },
  })

  const moneyMutation = useMutation({
    mutationFn: (values: AmountValues) => {
      const input = {
        accountNumber: accountQuery.data?.accountNumber ?? 0,
        amount: values.amount,
        description: values.description?.trim() || undefined,
        idempotencyKey: newIdempotencyKey(),
      }
      return mode === 'deposit' ? transactionsApi.deposit(input) : transactionsApi.withdraw(input)
    },
    onSuccess: (entry) => {
      setBanner('')
      setNotice(`${mode === 'deposit' ? 'Deposit' : 'Withdrawal'} posted · ${entry.reference}`)
      reset({ amount: 0, description: '' })
      void queryClient.invalidateQueries({ queryKey: queryKeys.accounts })
      void queryClient.invalidateQueries({ queryKey: queryKeys.dashboard })
      void queryClient.invalidateQueries({ queryKey: queryKeys.account(accountId) })
      void queryClient.invalidateQueries({
        queryKey: ['accounts', accountId, 'statement'],
      })
    },
    onError: (error) => setBanner(error.message),
  })

  const closeMutation = useMutation({
    mutationFn: () => accountsApi.close(accountId),
    onSuccess: () => {
      setClosing(null)
      void queryClient.invalidateQueries({ queryKey: queryKeys.accounts })
      void queryClient.invalidateQueries({ queryKey: queryKeys.dashboard })
      navigate('/accounts', { replace: true })
    },
    onError: (error) => {
      setClosing(null)
      setBanner(error.message)
    },
  })

  if (!validAccountId) {
    return <ErrorPanel message="That account reference is not valid." />
  }

  if (accountQuery.isPending) {
    return <LoadingPanel label="Loading account details…" />
  }

  if (accountQuery.isError) {
    return <ErrorPanel message={accountQuery.error.message} onRetry={() => void accountQuery.refetch()} />
  }

  const account = accountQuery.data
  const transactions = statementQuery.data?.content ?? []
  const isActive = account.status === 'ACTIVE'

  return (
    <>
      <PageHeader
        eyebrow="ACCOUNT DETAILS"
        title={`${accountTypeLabel(account.accountType)} · ${maskAccountNumber(account.accountNumber)}`}
        description={`${account.bankName} · ${account.branchName}`}
        actions={
          <Link className="button button-outline" to="/accounts">
            ← All accounts
          </Link>
        }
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

      <section className="detail-grid">
        <article className="surface-card account-hero">
          <div className="account-hero-top">
            <span className="eyebrow">AVAILABLE BALANCE</span>
            <StatusBadge status={account.status} />
          </div>
          <strong className="account-hero-balance">{formatCurrency(account.balance)}</strong>
          <span className="muted">
            {account.accountHolderName} · {account.currency}
          </span>
          <dl className="detail-list">
            <div>
              <dt>Account number</dt>
              <dd>{maskAccountNumber(account.accountNumber)}</dd>
            </div>
            <div>
              <dt>Bank / branch</dt>
              <dd>
                {account.bankName} · {account.branchName}
              </dd>
            </div>
            <div>
              <dt>IFSC</dt>
              <dd>{account.ifscCode}</dd>
            </div>
            <div>
              <dt>Interest rate</dt>
              <dd>{Number(account.interestRate).toFixed(2)}% p.a.</dd>
            </div>
            <div>
              <dt>Opened</dt>
              <dd>{formatDate(account.openedAt)}</dd>
            </div>
            {account.closedAt && (
              <div>
                <dt>Closed</dt>
                <dd>{formatDate(account.closedAt)}</dd>
              </div>
            )}
          </dl>
          <button
            className="button button-danger-ghost button-wide"
            type="button"
            onClick={() => setClosing(account)}
            disabled={!isActive}
          >
            {isActive ? 'Close this account' : 'Account is closed'}
          </button>
        </article>

        <article className="surface-card">
          <span className="eyebrow">MOVE MONEY</span>
          <h2>{mode === 'deposit' ? 'Add money' : 'Withdraw money'}</h2>
          <div className="segmented-control" role="tablist" aria-label="Transaction type">
            <button
              type="button"
              role="tab"
              aria-selected={mode === 'deposit'}
              className={mode === 'deposit' ? 'active' : ''}
              onClick={() => setMode('deposit')}
            >
              Deposit
            </button>
            <button
              type="button"
              role="tab"
              aria-selected={mode === 'withdraw'}
              className={mode === 'withdraw' ? 'active' : ''}
              onClick={() => setMode('withdraw')}
            >
              Withdraw
            </button>
          </div>
          <form
            className="form-stack compact-form"
            onSubmit={handleSubmit((values) => {
              setBanner('')
              setNotice('')
              moneyMutation.mutate(values)
            })}
            noValidate
          >
            <label>
              Amount (₹)
              <input
                type="number"
                min="0.01"
                step="0.01"
                placeholder="0.00"
                aria-invalid={Boolean(errors.amount)}
                {...register('amount', { valueAsNumber: true })}
              />
              {errors.amount && <span className="field-error">{errors.amount.message}</span>}
            </label>
            <label>
              Description <span className="label-optional">(optional)</span>
              <input placeholder={mode === 'deposit' ? 'Salary, cash deposit…' : 'Rent, bills…'} {...register('description')} />
              {errors.description && <span className="field-error">{errors.description.message}</span>}
            </label>
            <button
              className="button button-primary button-wide"
              type="submit"
              disabled={!isActive || moneyMutation.isPending}
            >
              {moneyMutation.isPending ? 'Posting…' : mode === 'deposit' ? 'Deposit funds' : 'Withdraw funds'}
            </button>
          </form>
          <p className="security-note">
            <span>✦</span> Minimum balance and daily debit limits are enforced by the bank core.
          </p>
        </article>
      </section>

      <section className="surface-card">
        <div className="section-heading">
          <div>
            <span className="eyebrow">STATEMENT</span>
            <h2>Transaction history</h2>
          </div>
          <form
            className="statement-filter"
            onSubmit={(event) => {
              event.preventDefault()
              if (fromDate && toDate && fromDate > toDate) {
                setBanner('The start date must be before the end date.')
                return
              }
              setBanner('')
              setPage(0)
              setAppliedRange({ from: fromDate, to: toDate })
            }}
          >
            <label>
              From
              <input type="date" value={fromDate} onChange={(event) => setFromDate(event.target.value)} />
            </label>
            <label>
              To
              <input type="date" value={toDate} onChange={(event) => setToDate(event.target.value)} />
            </label>
            <button className="button button-outline button-small" type="submit">
              Apply
            </button>
          </form>
        </div>

        {statementQuery.isPending ? (
          <LoadingPanel label="Loading statement…" />
        ) : statementQuery.isError ? (
          <ErrorPanel message={statementQuery.error.message} onRetry={() => void statementQuery.refetch()} />
        ) : (
          <>
            <TransactionTable entries={transactions} emptyLabel="No transactions in this period." />
            <Pagination
              page={statementQuery.data?.page ?? 0}
              totalPages={statementQuery.data?.totalPages ?? 0}
              totalElements={statementQuery.data?.totalElements ?? 0}
              onPageChange={setPage}
            />
          </>
        )}
      </section>

      <ConfirmDialog
        open={closing !== null}
        title="Close this account?"
        description={
          closing
            ? `Account ${maskAccountNumber(closing.accountNumber)} will be closed and cannot be reopened. Any remaining balance is paid out as a ledger entry.`
            : undefined
        }
        confirmLabel="Close account"
        tone="danger"
        busy={closeMutation.isPending}
        onConfirm={() => closeMutation.mutate()}
        onCancel={() => setClosing(null)}
      />
    </>
  )
}
