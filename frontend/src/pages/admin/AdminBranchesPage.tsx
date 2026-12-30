import { useState } from 'react'
import { zodResolver } from '@hookform/resolvers/zod'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useForm } from 'react-hook-form'
import { banksApi } from '../../api/banking'
import type { Bank } from '../../types/api'
import { Banner } from '../../components/Banner'
import { ConfirmDialog } from '../../components/ConfirmDialog'
import { EmptyState } from '../../components/EmptyState'
import { ErrorPanel, LoadingPanel } from '../../components/LoadState'
import { PageHeader } from '../../components/PageHeader'
import { queryKeys } from '../../lib/queryKeys'
import { formatDate } from '../../lib/format'
import { applyServerErrors, bankSchema } from '../../lib/validation'
import type { BankValues } from '../../lib/validation'

const emptyBankValues: BankValues = {
  bankName: '',
  ifscCode: '',
  branchName: '',
  contactNumber: '',
  email: '',
  address: { street: '', city: '', state: '', pincode: '' },
}

type BranchAction = { bank: Bank; action: 'delete' | 'deactivate' }

export function AdminBranchesPage() {
  const queryClient = useQueryClient()
  const [editing, setEditing] = useState<Bank | null>(null)
  const [confirm, setConfirm] = useState<BranchAction | null>(null)
  const [banner, setBanner] = useState('')
  const [notice, setNotice] = useState('')

  const banksQuery = useQuery({ queryKey: queryKeys.banks, queryFn: banksApi.list })

  const {
    register,
    handleSubmit,
    reset,
    setError,
    formState: { errors, isSubmitting },
  } = useForm<BankValues>({
    resolver: zodResolver(bankSchema),
    defaultValues: emptyBankValues,
  })

  const saveMutation = useMutation({
    mutationFn: (values: BankValues) => {
      const email = values.email.trim()
      const input = {
        bankName: values.bankName.trim(),
        branchName: values.branchName.trim(),
        contactNumber: values.contactNumber.trim(),
        email,
        address: {
          street: values.address.street.trim(),
          city: values.address.city.trim(),
          state: values.address.state.trim(),
          pincode: values.address.pincode.trim(),
        },
      }
      return editing
        ? banksApi.update(editing.bankId, input)
        : banksApi.create({ ...input, ifscCode: values.ifscCode.trim().toUpperCase() })
    },
    onSuccess: () => {
      setBanner('')
      setNotice(editing ? 'Branch updated.' : 'Branch added and available for new accounts.')
      setEditing(null)
      reset(emptyBankValues)
      void queryClient.invalidateQueries({ queryKey: queryKeys.banks })
    },
    onError: (error) => setBanner(applyServerErrors(error, setError)),
  })

  const actionMutation = useMutation({
    mutationFn: async ({ bank, action }: BranchAction) => {
      if (action === 'delete') {
        await banksApi.remove(bank.bankId)
      } else {
        await banksApi.update(bank.bankId, { active: false })
      }
    },
    onSuccess: (_result, { bank, action }) => {
      setConfirm(null)
      setBanner('')
      setNotice(`${bank.branchName} was ${action === 'delete' ? 'deleted' : 'deactivated'}.`)
      if (editing?.bankId === bank.bankId) {
        setEditing(null)
        reset(emptyBankValues)
      }
      void queryClient.invalidateQueries({ queryKey: queryKeys.banks })
    },
    onError: (error) => {
      setConfirm(null)
      setBanner(error.message)
    },
  })

  const startEdit = (bank: Bank) => {
    setBanner('')
    setNotice('')
    setEditing(bank)
    reset({
      bankName: bank.bankName,
      ifscCode: bank.ifscCode,
      branchName: bank.branchName,
      contactNumber: bank.contactNumber,
      email: bank.email ?? '',
      address: {
        street: bank.address.street,
        city: bank.address.city,
        state: bank.address.state,
        pincode: bank.address.pincode,
      },
    })
  }

  const cancelEdit = () => {
    setEditing(null)
    reset(emptyBankValues)
  }

  const branches = banksQuery.data ?? []

  return (
    <>
      <PageHeader
        eyebrow="ADMINISTRATION"
        title="Bank branches"
        description="Add or maintain the branches customers can choose when opening an account."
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
              <span className="eyebrow">ACTIVE BRANCHES</span>
              <h2>
                {branches.length} {branches.length === 1 ? 'branch' : 'branches'}
              </h2>
            </div>
          </div>

          {banksQuery.isPending ? (
            <LoadingPanel label="Loading branches…" />
          ) : banksQuery.isError ? (
            <ErrorPanel message={banksQuery.error.message} onRetry={() => void banksQuery.refetch()} />
          ) : branches.length === 0 ? (
            <EmptyState
              title="No active branches"
              description="Add the first branch using the form. Customers need an active branch to open an account."
            />
          ) : (
            <div className="table-wrap">
              <table className="data-table">
                <thead>
                  <tr>
                    <th scope="col">Branch</th>
                    <th scope="col">IFSC</th>
                    <th scope="col">Contact</th>
                    <th scope="col">Address</th>
                    <th scope="col">Added</th>
                    <th scope="col">Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {branches.map((bank) => (
                    <tr key={bank.bankId}>
                      <td>
                        <span className="cell-strong">{bank.bankName}</span>
                        <small className="cell-sub">{bank.branchName}</small>
                      </td>
                      <td>{bank.ifscCode}</td>
                      <td>
                        {bank.contactNumber}
                        <small className="cell-sub">{bank.email || 'No email'}</small>
                      </td>
                      <td>
                        {bank.address.street}
                        <small className="cell-sub">
                          {bank.address.city}, {bank.address.state} — {bank.address.pincode}
                        </small>
                      </td>
                      <td>{formatDate(bank.createdAt)}</td>
                      <td>
                        <span className="table-actions">
                          <button className="text-button" type="button" onClick={() => startEdit(bank)}>
                            Edit
                          </button>
                          <button
                            className="text-button"
                            type="button"
                            onClick={() => setConfirm({ bank, action: 'deactivate' })}
                          >
                            Deactivate
                          </button>
                          <button
                            className="text-button danger-text"
                            type="button"
                            onClick={() => setConfirm({ bank, action: 'delete' })}
                          >
                            Delete
                          </button>
                        </span>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </article>

        <article className="surface-card">
          <span className="eyebrow">{editing ? 'EDIT BRANCH' : 'NEW BRANCH'}</span>
          <h2>{editing ? editing.branchName : 'Add a bank branch'}</h2>
          <p className="muted">
            {editing
              ? 'Update branch contact details and address. The IFSC code cannot be changed.'
              : 'Create a branch so customers can open savings, current, or fixed deposit accounts there.'}
          </p>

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
              Bank name
              <input
                placeholder="e.g. Bankly Bank"
                aria-invalid={Boolean(errors.bankName)}
                {...register('bankName')}
              />
              {errors.bankName && <span className="field-error">{errors.bankName.message}</span>}
            </label>
            <label>
              IFSC code
              <input
                placeholder="e.g. BNKL0000001"
                readOnly={Boolean(editing)}
                aria-invalid={Boolean(errors.ifscCode)}
                {...register('ifscCode')}
              />
              {editing && <span className="field-help">IFSC cannot be changed after the branch is created.</span>}
              {errors.ifscCode && <span className="field-error">{errors.ifscCode.message}</span>}
            </label>
            <label>
              Branch name
              <input
                placeholder="e.g. Mumbai Central"
                aria-invalid={Boolean(errors.branchName)}
                {...register('branchName')}
              />
              {errors.branchName && <span className="field-error">{errors.branchName.message}</span>}
            </label>
            <label>
              Contact number
              <input
                inputMode="numeric"
                placeholder="10-digit mobile number"
                aria-invalid={Boolean(errors.contactNumber)}
                {...register('contactNumber')}
              />
              {errors.contactNumber && <span className="field-error">{errors.contactNumber.message}</span>}
            </label>
            <label>
              Email <span className="label-optional">(optional)</span>
              <input
                type="email"
                placeholder="branch@bank.com"
                aria-invalid={Boolean(errors.email)}
                {...register('email')}
              />
              {errors.email && <span className="field-error">{errors.email.message}</span>}
            </label>
            <label>
              Street address
              <input
                placeholder="e.g. 12 Marine Drive"
                aria-invalid={Boolean(errors.address?.street)}
                {...register('address.street')}
              />
              {errors.address?.street && <span className="field-error">{errors.address.street.message}</span>}
            </label>
            <div className="form-row">
              <label>
                City
                <input
                  placeholder="e.g. Mumbai"
                  aria-invalid={Boolean(errors.address?.city)}
                  {...register('address.city')}
                />
                {errors.address?.city && <span className="field-error">{errors.address.city.message}</span>}
              </label>
              <label>
                State
                <input
                  placeholder="e.g. Maharashtra"
                  aria-invalid={Boolean(errors.address?.state)}
                  {...register('address.state')}
                />
                {errors.address?.state && <span className="field-error">{errors.address.state.message}</span>}
              </label>
            </div>
            <label>
              Pincode
              <input
                inputMode="numeric"
                placeholder="6-digit pincode"
                aria-invalid={Boolean(errors.address?.pincode)}
                {...register('address.pincode')}
              />
              {errors.address?.pincode && <span className="field-error">{errors.address.pincode.message}</span>}
            </label>
            <div className="button-row">
              <button className="button button-primary" type="submit" disabled={isSubmitting || saveMutation.isPending}>
                {saveMutation.isPending ? 'Saving…' : editing ? 'Save changes' : 'Add branch'}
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
        open={confirm !== null}
        title={confirm?.action === 'delete' ? 'Delete this branch?' : 'Deactivate this branch?'}
        description={
          confirm
            ? confirm.action === 'delete'
              ? `${confirm.bank.bankName} · ${confirm.bank.branchName} will be permanently deleted. Branches with linked accounts cannot be deleted.`
              : `${confirm.bank.bankName} · ${confirm.bank.branchName} will be hidden from account opening. Existing accounts and balances stay unchanged.`
            : undefined
        }
        confirmLabel={confirm?.action === 'delete' ? 'Delete branch' : 'Deactivate branch'}
        tone="danger"
        busy={actionMutation.isPending}
        onConfirm={() => confirm && actionMutation.mutate(confirm)}
        onCancel={() => setConfirm(null)}
      />
    </>
  )
}
