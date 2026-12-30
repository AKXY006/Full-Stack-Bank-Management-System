import { useState } from 'react'
import { zodResolver } from '@hookform/resolvers/zod'
import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useForm } from 'react-hook-form'
import { adminApi } from '../../api/banking'
import { newIdempotencyKey } from '../../api/client'
import { Banner } from '../../components/Banner'
import { ErrorPanel, LoadingPanel } from '../../components/LoadState'
import { PageHeader } from '../../components/PageHeader'
import { Pagination } from '../../components/Pagination'
import { queryKeys } from '../../lib/queryKeys'
import {
  formatCurrency,
  formatDateTime,
  maskAccountNumber,
  partyBank,
  partyName,
  titleCase,
} from '../../lib/format'
import type { TransactionParty } from '../../types/api'
import { moneySchema, transferSchema } from '../../lib/validation'
import type { MoneyValues, TransferValues } from '../../lib/validation'

function AuditParty({ party }: { party?: TransactionParty | null }) {
  if (!party) {
    return <span className="party-cell">—</span>
  }
  return (
    <span className="party-cell">
      <strong>{partyName(party, 'Bankly')}</strong>
      <small>{party.accountNumber ? maskAccountNumber(party.accountNumber) : 'Cash / bank counter'}</small>
      <small>{partyBank(party)}</small>
    </span>
  )
}

export function AdminOperationsPage() {
  const queryClient = useQueryClient()
  const [tellerMode, setTellerMode] = useState<'deposit' | 'withdraw'>('deposit')
  const [page, setPage] = useState(0)
  const [banner, setBanner] = useState('')
  const [notice, setNotice] = useState('')

  const moneyForm = useForm<MoneyValues>({
    resolver: zodResolver(moneySchema),
    defaultValues: { accountNumber: 0, amount: 0, description: '' },
  })

  const transferForm = useForm<TransferValues>({
    resolver: zodResolver(transferSchema),
    defaultValues: { senderAccountNumber: 0, receiverAccountNumber: 0, amount: 0, description: '' },
  })

  const transactionsQuery = useQuery({
    queryKey: queryKeys.adminTransactions({ page, size: 15 }),
    queryFn: () => adminApi.transactions({ page, size: 15 }),
    placeholderData: keepPreviousData,
  })

  const refresh = () => {
    setBanner('')
    void queryClient.invalidateQueries({ queryKey: ['admin'] })
  }

  const moneyMutation = useMutation({
    mutationFn: (values: MoneyValues) => {
      const input = {
        accountNumber: values.accountNumber,
        amount: values.amount,
        description: values.description?.trim() || undefined,
        idempotencyKey: newIdempotencyKey(),
      }
      return tellerMode === 'deposit' ? adminApi.deposit(input) : adminApi.withdraw(input)
    },
    onSuccess: (entry) => {
      setNotice(`${tellerMode === 'deposit' ? 'Deposit' : 'Withdrawal'} posted · ${entry.reference}`)
      moneyForm.reset({ accountNumber: 0, amount: 0, description: '' })
      refresh()
    },
    onError: (error) => setBanner(error.message),
  })

  const transferMutation = useMutation({
    mutationFn: (values: TransferValues) =>
      adminApi.transfer({
        senderAccountNumber: values.senderAccountNumber,
        receiverAccountNumber: values.receiverAccountNumber,
        amount: values.amount,
        description: values.description?.trim() || undefined,
        idempotencyKey: newIdempotencyKey(),
      }),
    onSuccess: (entry) => {
      setNotice(`Transfer posted · ${entry.reference}`)
      transferForm.reset({ senderAccountNumber: 0, receiverAccountNumber: 0, amount: 0, description: '' })
      refresh()
    },
    onError: (error) => setBanner(error.message),
  })

  const transactions = transactionsQuery.data?.content ?? []

  return (
    <>
      <PageHeader
        eyebrow="ADMINISTRATION"
        title="Teller desk"
        description="Post deposits, withdrawals, and transfers on behalf of customers."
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
        <article className="surface-card">
          <span className="eyebrow">CASH DESK</span>
          <h2>{tellerMode === 'deposit' ? 'Deposit funds' : 'Withdraw funds'}</h2>
          <div className="segmented-control" role="tablist" aria-label="Teller operation">
            <button
              type="button"
              role="tab"
              aria-selected={tellerMode === 'deposit'}
              className={tellerMode === 'deposit' ? 'active' : ''}
              onClick={() => setTellerMode('deposit')}
            >
              Deposit
            </button>
            <button
              type="button"
              role="tab"
              aria-selected={tellerMode === 'withdraw'}
              className={tellerMode === 'withdraw' ? 'active' : ''}
              onClick={() => setTellerMode('withdraw')}
            >
              Withdraw
            </button>
          </div>
          <form
            className="form-stack compact-form"
            onSubmit={moneyForm.handleSubmit((values) => {
              setBanner('')
              setNotice('')
              moneyMutation.mutate(values)
            })}
            noValidate
          >
            <label>
              Account number
              <input
                inputMode="numeric"
                placeholder="Customer account number"
                {...moneyForm.register('accountNumber', { valueAsNumber: true })}
                aria-invalid={Boolean(moneyForm.formState.errors.accountNumber)}
              />
              {moneyForm.formState.errors.accountNumber && (
                <span className="field-error">{moneyForm.formState.errors.accountNumber.message}</span>
              )}
            </label>
            <label>
              Amount (₹)
              <input
                type="number"
                min="0.01"
                step="0.01"
                placeholder="0.00"
                {...moneyForm.register('amount', { valueAsNumber: true })}
                aria-invalid={Boolean(moneyForm.formState.errors.amount)}
              />
              {moneyForm.formState.errors.amount && (
                <span className="field-error">{moneyForm.formState.errors.amount.message}</span>
              )}
            </label>
            <label>
              Description <span className="label-optional">(optional)</span>
              <input placeholder="Cash deposit at branch" {...moneyForm.register('description')} />
              {moneyForm.formState.errors.description && (
                <span className="field-error">{moneyForm.formState.errors.description.message}</span>
              )}
            </label>
            <button className="button button-primary" type="submit" disabled={moneyMutation.isPending}>
              {moneyMutation.isPending ? 'Posting…' : `Post ${tellerMode}`}
            </button>
          </form>
        </article>

        <article className="surface-card">
          <span className="eyebrow">INTERNAL TRANSFER</span>
          <h2>Transfer funds</h2>
          <form
            className="form-stack compact-form"
            onSubmit={transferForm.handleSubmit((values) => {
              setBanner('')
              setNotice('')
              transferMutation.mutate(values)
            })}
            noValidate
          >
            <label>
              Sender account number
              <input
                inputMode="numeric"
                placeholder="Sender account"
                {...transferForm.register('senderAccountNumber', { valueAsNumber: true })}
                aria-invalid={Boolean(transferForm.formState.errors.senderAccountNumber)}
              />
              {transferForm.formState.errors.senderAccountNumber && (
                <span className="field-error">{transferForm.formState.errors.senderAccountNumber.message}</span>
              )}
            </label>
            <label>
              Receiver account number
              <input
                inputMode="numeric"
                placeholder="Receiver account"
                {...transferForm.register('receiverAccountNumber', { valueAsNumber: true })}
                aria-invalid={Boolean(transferForm.formState.errors.receiverAccountNumber)}
              />
              {transferForm.formState.errors.receiverAccountNumber && (
                <span className="field-error">{transferForm.formState.errors.receiverAccountNumber.message}</span>
              )}
            </label>
            <label>
              Amount (₹)
              <input
                type="number"
                min="0.01"
                step="0.01"
                placeholder="0.00"
                {...transferForm.register('amount', { valueAsNumber: true })}
                aria-invalid={Boolean(transferForm.formState.errors.amount)}
              />
              {transferForm.formState.errors.amount && (
                <span className="field-error">{transferForm.formState.errors.amount.message}</span>
              )}
            </label>
            <label>
              Description <span className="label-optional">(optional)</span>
              <input placeholder="Reason for transfer" {...transferForm.register('description')} />
              {transferForm.formState.errors.description && (
                <span className="field-error">{transferForm.formState.errors.description.message}</span>
              )}
            </label>
            <button className="button button-dark" type="submit" disabled={transferMutation.isPending}>
              {transferMutation.isPending ? 'Processing…' : 'Post transfer'}
            </button>
          </form>
        </article>
      </section>

      <section className="surface-card">
        <div className="section-heading">
          <div>
            <span className="eyebrow">AUDIT TRAIL</span>
            <h2>Recent transactions</h2>
          </div>
        </div>

        {transactionsQuery.isPending ? (
          <LoadingPanel label="Loading transactions…" />
        ) : transactionsQuery.isError ? (
          <ErrorPanel message={transactionsQuery.error.message} onRetry={() => void transactionsQuery.refetch()} />
        ) : transactions.length === 0 ? (
          <p className="empty-copy">No transactions have been posted yet.</p>
        ) : (
          <>
            <div className="table-wrap">
              <table className="data-table admin-audit-table">
                <thead>
                  <tr>
                    <th scope="col">Transaction</th>
                    <th scope="col">Sent by</th>
                    <th scope="col">Received by</th>
                    <th scope="col" className="numeric">
                      Amount
                    </th>
                    <th scope="col">Status</th>
                    <th scope="col">When</th>
                  </tr>
                </thead>
                <tbody>
                  {transactions.map((transaction) => (
                    <tr key={transaction.reference}>
                      <td>
                        <span className="cell-strong">{transaction.reference}</span>
                        <small className="cell-sub">
                          {titleCase(transaction.type)} · {transaction.description || '—'}
                        </small>
                      </td>
                      <td>
                        <AuditParty party={transaction.sender} />
                      </td>
                      <td>
                        <AuditParty party={transaction.receiver} />
                      </td>
                      <td className="numeric">{formatCurrency(transaction.amount)}</td>
                      <td>{titleCase(transaction.status)}</td>
                      <td>
                        <span className="cell-strong">{formatDateTime(transaction.createdAt)}</span>
                        <small className="cell-sub">{transaction.initiatedBy}</small>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <Pagination
              page={transactionsQuery.data?.page ?? 0}
              totalPages={transactionsQuery.data?.totalPages ?? 0}
              totalElements={transactionsQuery.data?.totalElements ?? 0}
              onPageChange={setPage}
            />
          </>
        )}
      </section>
    </>
  )
}
