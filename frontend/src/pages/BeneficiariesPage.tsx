import { useEffect, useState } from 'react'
import { zodResolver } from '@hookform/resolvers/zod'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useForm, useWatch } from 'react-hook-form'
import { accountsApi, beneficiariesApi } from '../api/banking'
import type { Beneficiary } from '../types/api'
import { Banner } from '../components/Banner'
import { ConfirmDialog } from '../components/ConfirmDialog'
import { EmptyState } from '../components/EmptyState'
import { ErrorPanel, LoadingPanel } from '../components/LoadState'
import { PageHeader } from '../components/PageHeader'
import { StatusBadge } from '../components/StatusBadge'
import { queryKeys } from '../lib/queryKeys'
import { accountTypeLabel, formatDate, initialsOf, maskAccountNumber } from '../lib/format'
import { applyServerErrors, beneficiarySchema } from '../lib/validation'
import type { BeneficiaryValues } from '../lib/validation'

export function BeneficiariesPage() {
  const queryClient = useQueryClient()
  const [editing, setEditing] = useState<Beneficiary | null>(null)
  const [deleting, setDeleting] = useState<Beneficiary | null>(null)
  const [banner, setBanner] = useState('')
  const [notice, setNotice] = useState('')

  const beneficiariesQuery = useQuery({ queryKey: queryKeys.beneficiaries, queryFn: beneficiariesApi.list })

  const {
    register,
    handleSubmit,
    reset,
    setError,
    setValue,
    control,
    formState: { errors, isSubmitting },
  } = useForm<BeneficiaryValues>({
    resolver: zodResolver(beneficiarySchema),
    defaultValues: { name: '', accountNumber: 0, bankName: '', nickname: '' },
  })

  const accountNumber = useWatch({ control, name: 'accountNumber' })
  const nameValue = useWatch({ control, name: 'name' })
  const bankNameValue = useWatch({ control, name: 'bankName' })
  const accountReady =
    !editing && Number.isInteger(accountNumber) && /^\d{12}$/.test(String(accountNumber))

  const recipientQuery = useQuery({
    queryKey: queryKeys.recipientLookup(Number(accountNumber)),
    queryFn: () => accountsApi.lookupRecipient(Number(accountNumber)),
    enabled: accountReady,
    retry: false,
  })
  const recipient = recipientQuery.data

  useEffect(() => {
    if (editing || !recipient) {
      return
    }
    if (!nameValue?.trim()) {
      setValue('name', recipient.accountHolderName, { shouldValidate: true })
    }
    if (!bankNameValue?.trim() && recipient.bankName) {
      setValue('bankName', recipient.bankName, { shouldValidate: true })
    }
  }, [editing, recipient, nameValue, bankNameValue, setValue])

  const saveMutation = useMutation({
    mutationFn: (values: BeneficiaryValues) =>
      editing
        ? beneficiariesApi.update(editing.id, {
            name: values.name,
            bankName: values.bankName?.trim() || undefined,
            nickname: values.nickname?.trim() || undefined,
          })
        : beneficiariesApi.create({
            name: values.name,
            accountNumber: values.accountNumber,
            bankName: values.bankName?.trim() || undefined,
            nickname: values.nickname?.trim() || undefined,
          }),
    onSuccess: () => {
      setBanner('')
      setNotice(editing ? 'Payee updated.' : 'Payee saved.')
      setEditing(null)
      reset({ name: '', accountNumber: 0, bankName: '', nickname: '' })
      void queryClient.invalidateQueries({ queryKey: queryKeys.beneficiaries })
    },
    onError: (error) => setBanner(applyServerErrors(error, setError)),
  })

  const deleteMutation = useMutation({
    mutationFn: (beneficiaryId: number) => beneficiariesApi.remove(beneficiaryId),
    onSuccess: () => {
      setDeleting(null)
      setNotice('Payee removed.')
      setBanner('')
      if (editing && deleting && editing.id === deleting.id) {
        setEditing(null)
        reset({ name: '', accountNumber: 0, bankName: '', nickname: '' })
      }
      void queryClient.invalidateQueries({ queryKey: queryKeys.beneficiaries })
    },
    onError: (error) => {
      setDeleting(null)
      setBanner(error.message)
    },
  })

  const startEdit = (beneficiary: Beneficiary) => {
    setBanner('')
    setNotice('')
    setEditing(beneficiary)
    reset({
      name: beneficiary.name,
      accountNumber: beneficiary.accountNumber,
      bankName: beneficiary.bankName ?? '',
      nickname: beneficiary.nickname ?? '',
    })
  }

  const cancelEdit = () => {
    setEditing(null)
    reset({ name: '', accountNumber: 0, bankName: '', nickname: '' })
  }

  const beneficiaries = beneficiariesQuery.data ?? []

  return (
    <>
      <PageHeader
        eyebrow="PAYEE DIRECTORY"
        title="Beneficiaries"
        description="Save the accounts you pay often to avoid typing them each time."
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

      <section className="content-grid">
        <article className="surface-card">
          <div className="section-heading">
            <div>
              <span className="eyebrow">SAVED PAYEES</span>
              <h2>
                {beneficiaries.length} {beneficiaries.length === 1 ? 'beneficiary' : 'beneficiaries'}
              </h2>
            </div>
          </div>

          {beneficiariesQuery.isPending ? (
            <LoadingPanel label="Loading payees…" />
          ) : beneficiariesQuery.isError ? (
            <ErrorPanel message={beneficiariesQuery.error.message} onRetry={() => void beneficiariesQuery.refetch()} />
          ) : beneficiaries.length === 0 ? (
            <EmptyState
              title="No saved payees"
              description="Add someone you pay regularly. You can still transfer to any account number without saving it."
            />
          ) : (
            <div className="payee-grid">
              {beneficiaries.map((beneficiary) => (
                <article className="payee-card" key={beneficiary.id}>
                  <span className="avatar avatar-large">{initialsOf(beneficiary.name)}</span>
                  <div className="payee-copy">
                    <strong>{beneficiary.nickname || beneficiary.name}</strong>
                    <small>
                      {beneficiary.name} · {maskAccountNumber(beneficiary.accountNumber)}
                    </small>
                    <small>
                      {beneficiary.bankName || 'Bankly'} · added {formatDate(beneficiary.createdAt)}
                    </small>
                  </div>
                  <div className="payee-actions">
                    <button className="text-button" type="button" onClick={() => startEdit(beneficiary)}>
                      Edit
                    </button>
                    <button className="text-button danger-text" type="button" onClick={() => setDeleting(beneficiary)}>
                      Remove
                    </button>
                  </div>
                </article>
              ))}
            </div>
          )}
        </article>

        <article className="surface-card">
          <span className="eyebrow">{editing ? 'EDIT PAYEE' : 'ADD A PAYEE'}</span>
          <h2>{editing ? editing.name : 'New beneficiary'}</h2>
          <form
            className="form-stack compact-form"
            onSubmit={handleSubmit((values) => {
              setBanner('')
              setNotice('')
              saveMutation.mutate(values)
            })}
            noValidate
          >
            <label>
              Beneficiary name
              <input placeholder="e.g. Rohan Mehta" aria-invalid={Boolean(errors.name)} {...register('name')} />
              {errors.name && <span className="field-error">{errors.name.message}</span>}
            </label>
            <label>
              Account number
              <input
                inputMode="numeric"
                placeholder="Account number"
                readOnly={Boolean(editing)}
                aria-invalid={Boolean(errors.accountNumber)}
                {...register('accountNumber', { valueAsNumber: true })}
              />
              {editing && <span className="field-help">The account number cannot be changed after saving.</span>}
              {!editing && (
                <span className="field-help">
                  Enter a 12-digit Bankly account number. We verify the holder name, bank and branch.
                </span>
              )}
              {errors.accountNumber && <span className="field-error">{errors.accountNumber.message}</span>}
            </label>

            {accountReady && (
              <div aria-live="polite">
                {recipientQuery.isFetching ? (
                  <p className="field-help">Verifying account with Bankly core…</p>
                ) : recipientQuery.isError ? (
                  <p className="field-error">
                    {recipientQuery.error.message || 'No Bankly account exists with this number.'}
                  </p>
                ) : recipient ? (
                  <div className="recipient-card">
                    <span className="avatar">{initialsOf(recipient.accountHolderName)}</span>
                    <div className="recipient-copy">
                      <small>Verified Bankly account</small>
                      <strong>{recipient.accountHolderName}</strong>
                      <small>
                        {accountTypeLabel(recipient.accountType)} · {maskAccountNumber(recipient.accountNumber)}
                      </small>
                      <small>
                        {recipient.bankName || 'Bankly Bank'} · {recipient.branchName || 'Main Branch'}
                      </small>
                    </div>
                    <StatusBadge status={recipient.status} />
                  </div>
                ) : null}
                {recipient && recipient.status !== 'ACTIVE' && (
                  <p className="field-error">
                    This account is {recipient.status.toLowerCase()} and cannot be saved as a beneficiary.
                  </p>
                )}
              </div>
            )}
            <label>
              Bank name <span className="label-optional">(optional)</span>
              <input placeholder="e.g. HDFC Bank" {...register('bankName')} />
              {errors.bankName && <span className="field-error">{errors.bankName.message}</span>}
            </label>
            <label>
              Nickname <span className="label-optional">(optional)</span>
              <input placeholder="e.g. Rent" {...register('nickname')} />
              {errors.nickname && <span className="field-error">{errors.nickname.message}</span>}
            </label>
            <div className="button-row">
              <button
                className="button button-primary"
                type="submit"
                disabled={
                  isSubmitting ||
                  saveMutation.isPending ||
                  (!editing &&
                    accountReady &&
                    (recipientQuery.isFetching ||
                      recipientQuery.isError ||
                      (recipient !== undefined && recipient.status !== 'ACTIVE')))
                }
              >
                {saveMutation.isPending ? 'Saving…' : editing ? 'Save changes' : 'Add beneficiary'}
              </button>
              {editing && (
                <button className="button button-outline" type="button" onClick={cancelEdit}>
                  Cancel
                </button>
              )}
            </div>
          </form>
        </article>
      </section>

      <ConfirmDialog
        open={deleting !== null}
        title="Remove this payee?"
        description={deleting ? `${deleting.name} will be removed from your saved payees.` : undefined}
        confirmLabel="Remove payee"
        tone="danger"
        busy={deleteMutation.isPending}
        onConfirm={() => deleting && deleteMutation.mutate(deleting.id)}
        onCancel={() => setDeleting(null)}
      />
    </>
  )
}
