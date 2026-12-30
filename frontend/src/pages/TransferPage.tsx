import { useState } from 'react'
import { zodResolver } from '@hookform/resolvers/zod'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useForm, useWatch } from 'react-hook-form'
import { Link } from 'react-router-dom'
import { accountsApi, beneficiariesApi, transactionsApi } from '../api/banking'
import { newIdempotencyKey } from '../api/client'
import { Banner } from '../components/Banner'
import { EmptyState } from '../components/EmptyState'
import { ErrorPanel, LoadingPanel } from '../components/LoadState'
import { PageHeader } from '../components/PageHeader'
import { StatusBadge } from '../components/StatusBadge'
import { queryKeys } from '../lib/queryKeys'
import {
  accountTypeLabel,
  formatCurrency,
  initialsOf,
  maskAccountNumber,
  partyName,
} from '../lib/format'
import { transferSchema } from '../lib/validation'
import type { TransferValues } from '../lib/validation'
import { applyServerErrors } from '../lib/validation'

export function TransferPage() {
  const queryClient = useQueryClient()
  const [banner, setBanner] = useState('')
  const [notice, setNotice] = useState('')

  const accountsQuery = useQuery({ queryKey: queryKeys.accounts, queryFn: accountsApi.list })
  const beneficiariesQuery = useQuery({ queryKey: queryKeys.beneficiaries, queryFn: beneficiariesApi.list })

  const {
    register,
    handleSubmit,
    setValue,
    setError,
    reset,
    control,
    formState: { errors },
  } = useForm<TransferValues>({
    resolver: zodResolver(transferSchema),
    defaultValues: { senderAccountNumber: 0, receiverAccountNumber: 0, amount: 0, description: '' },
  })

  const senderNumber = useWatch({ control, name: 'senderAccountNumber' })
  const receiverNumber = useWatch({ control, name: 'receiverAccountNumber' })
  const receiverReady = Number.isInteger(receiverNumber) && /^\d{12}$/.test(String(receiverNumber))
  const sameAccount = Number(senderNumber) > 0 && Number(senderNumber) === Number(receiverNumber)

  const recipientQuery = useQuery({
    queryKey: queryKeys.recipientLookup(Number(receiverNumber)),
    queryFn: () => accountsApi.lookupRecipient(Number(receiverNumber)),
    enabled: receiverReady && !sameAccount,
    retry: false,
  })
  const recipient = recipientQuery.data

  const transferMutation = useMutation({
    mutationFn: (values: TransferValues) =>
      transactionsApi.transfer({
        senderAccountNumber: values.senderAccountNumber,
        receiverAccountNumber: values.receiverAccountNumber,
        amount: values.amount,
        description: values.description?.trim() || undefined,
        idempotencyKey: newIdempotencyKey(),
      }),
    onSuccess: (entry) => {
      setBanner('')
      const recipientName = partyName(entry.receiver, 'recipient')
      setNotice(
        `Transfer completed · ${formatCurrency(entry.amount)} sent to ${recipientName} · reference ${entry.reference}`,
      )
      reset({ senderAccountNumber: 0, receiverAccountNumber: 0, amount: 0, description: '' })
      void queryClient.invalidateQueries({ queryKey: queryKeys.accounts })
      void queryClient.invalidateQueries({ queryKey: queryKeys.dashboard })
      void queryClient.invalidateQueries({ queryKey: ['accounts'], exact: false })
    },
    onError: (error) => setBanner(applyServerErrors(error, setError)),
  })

  const accounts = accountsQuery.data ?? []
  const activeAccounts = accounts.filter((account) => account.status === 'ACTIVE')
  const beneficiaries = beneficiariesQuery.data ?? []
  const senderAccount = activeAccounts.find((account) => account.accountNumber === Number(senderNumber))
  const recipientBlocked =
    receiverReady &&
    (sameAccount ||
      recipientQuery.isError ||
      (recipient !== undefined && recipient.status !== 'ACTIVE'))
  const canSubmit =
    Boolean(senderAccount) &&
    Boolean(recipient) &&
    recipient?.status === 'ACTIVE' &&
    !recipientQuery.isFetching &&
    !recipientBlocked

  return (
    <>
      <PageHeader
        eyebrow="PAYMENTS"
        title="Transfer money"
        description="Move funds between Bankly accounts in real time. Recipient name, bank and branch are verified before sending."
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
      ) : activeAccounts.length === 0 ? (
        <div className="surface-card">
          <EmptyState
            title="Open an active account first"
            description="You need an active Bankly account to send money."
            action={
              <Link className="button button-dark" to="/accounts">
                Open account
              </Link>
            }
          />
        </div>
      ) : (
        <section className="transfer-layout">
          <article className="surface-card transfer-form-card">
            <span className="eyebrow">NEW TRANSFER</span>
            <h2>Send money</h2>
            <p className="muted">
              Choose one of your accounts and enter the recipient&apos;s 12-digit Bankly account number.
            </p>

            <form
              className="form-stack transfer-form"
              onSubmit={handleSubmit((values) => {
                setBanner('')
                setNotice('')
                if (!recipient || recipient.status !== 'ACTIVE') {
                  setBanner('Enter and verify a valid active recipient account before sending money.')
                  return
                }
                transferMutation.mutate(values)
              })}
              noValidate
            >
              <label>
                From account
                <select
                  aria-invalid={Boolean(errors.senderAccountNumber)}
                  {...register('senderAccountNumber', { valueAsNumber: true })}
                >
                  <option value={0}>Select your account</option>
                  {activeAccounts.map((account) => (
                    <option key={account.accountId} value={account.accountNumber}>
                      {accountTypeLabel(account.accountType)} · {maskAccountNumber(account.accountNumber)} ·{' '}
                      {formatCurrency(account.balance)}
                    </option>
                  ))}
                </select>
                {errors.senderAccountNumber && (
                  <span className="field-error">{errors.senderAccountNumber.message}</span>
                )}
              </label>

              {senderAccount && (
                <div className="party-preview">
                  <span className="avatar">{initialsOf(senderAccount.accountHolderName)}</span>
                  <div>
                    <small>Sender · debited from</small>
                    <strong>{senderAccount.accountHolderName}</strong>
                    <small>
                      {senderAccount.bankName} · {senderAccount.branchName}
                    </small>
                    <small>
                      {maskAccountNumber(senderAccount.accountNumber)} · IFSC {senderAccount.ifscCode}
                    </small>
                  </div>
                </div>
              )}

              <label>
                Recipient account number
                <input
                  inputMode="numeric"
                  placeholder="Enter 12-digit account number"
                  aria-invalid={Boolean(errors.receiverAccountNumber) || recipientBlocked}
                  {...register('receiverAccountNumber', { valueAsNumber: true })}
                />
                <span className="field-help">
                  We verify the account holder name, bank and branch with Bankly core before the transfer.
                </span>
                {errors.receiverAccountNumber && (
                  <span className="field-error">{errors.receiverAccountNumber.message}</span>
                )}
              </label>

              {receiverReady && sameAccount ? (
                <p className="field-error">Sender and recipient accounts must be different.</p>
              ) : receiverReady ? (
                <div aria-live="polite">
                  {recipientQuery.isFetching ? (
                    <p className="field-help">Verifying recipient account with Bankly core…</p>
                  ) : recipientQuery.isError ? (
                    <p className="field-error">
                      {recipientQuery.error.message || 'No Bankly account exists with this number.'}
                    </p>
                  ) : recipient ? (
                    <div className="recipient-card">
                      <span className="avatar">{initialsOf(recipient.accountHolderName)}</span>
                      <div className="recipient-copy">
                        <small>Recipient · verified account</small>
                        <strong>{recipient.accountHolderName}</strong>
                        <small>
                          {accountTypeLabel(recipient.accountType)} · {maskAccountNumber(recipient.accountNumber)}
                        </small>
                        <small>
                          {recipient.bankName || 'Bankly Bank'} · {recipient.branchName || 'Main Branch'}
                        </small>
                        <small>IFSC {recipient.ifscCode || '—'}</small>
                      </div>
                      <StatusBadge status={recipient.status} />
                    </div>
                  ) : null}
                  {recipient && recipient.status !== 'ACTIVE' && (
                    <p className="field-error">
                      This account is {recipient.status.toLowerCase()} and cannot receive transfers.
                    </p>
                  )}
                </div>
              ) : null}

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
                <input placeholder="What is this transfer for?" {...register('description')} />
                {errors.description && <span className="field-error">{errors.description.message}</span>}
              </label>

              <p className="security-note">
                <span>✦</span> Transfers are validated by the bank core before they are applied.
              </p>

              <button
                className="button button-primary button-wide"
                disabled={transferMutation.isPending || !canSubmit}
                type="submit"
              >
                {transferMutation.isPending ? 'Processing transfer…' : 'Send money'} <span aria-hidden="true">→</span>
              </button>
            </form>
          </article>

          <aside className="transfer-aside">
            <div className="aside-icon">↗</div>
            <h3>Saved payees</h3>
            {beneficiariesQuery.isPending ? (
              <p className="muted">Loading payees…</p>
            ) : beneficiaries.length === 0 ? (
              <p className="muted">No saved payees yet. Add one to prefill recipient details.</p>
            ) : (
              <ul className="payee-list">
                {beneficiaries.slice(0, 5).map((beneficiary) => (
                  <li key={beneficiary.id}>
                    <div>
                      <strong>{beneficiary.nickname || beneficiary.name}</strong>
                      <small>
                        {maskAccountNumber(beneficiary.accountNumber)}
                        {beneficiary.bankName ? ` · ${beneficiary.bankName}` : ''}
                      </small>
                    </div>
                    <button
                      type="button"
                      className="text-button"
                      onClick={() => setValue('receiverAccountNumber', beneficiary.accountNumber, { shouldValidate: true })}
                    >
                      Use
                    </button>
                  </li>
                ))}
              </ul>
            )}
            <div className="aside-divider" />
            <Link className="text-button" to="/beneficiaries">
              Manage payees →
            </Link>
            <span className="secure-label">
              <span className="status-dot" /> Protected connection
            </span>
          </aside>
        </section>
      )}
    </>
  )
}
