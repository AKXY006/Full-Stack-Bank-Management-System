import { useState } from 'react'
import { zodResolver } from '@hookform/resolvers/zod'
import { useMutation, useQuery } from '@tanstack/react-query'
import { useForm } from 'react-hook-form'
import { Link, useNavigate } from 'react-router-dom'
import { accountsApi, beneficiariesApi } from '../api/banking'
import { authApi } from '../api/auth'
import { useAuth } from '../auth/context'
import { Banner } from '../components/Banner'
import { EmptyState } from '../components/EmptyState'
import { ErrorPanel, LoadingPanel } from '../components/LoadState'
import { PageHeader } from '../components/PageHeader'
import { StatusBadge } from '../components/StatusBadge'
import { queryKeys } from '../lib/queryKeys'
import {
  accountTypeLabel,
  formatCurrency,
  formatDate,
  initialsOf,
  maskAccountNumber,
  titleCase,
} from '../lib/format'
import { applyServerErrors, changePasswordSchema, profileSchema } from '../lib/validation'
import type { ChangePasswordValues, ProfileValues } from '../lib/validation'

export function ProfilePage() {
  const { user, refreshUser, logout } = useAuth()
  const navigate = useNavigate()
  const [banner, setBanner] = useState('')
  const [notice, setNotice] = useState('')

  const accountsQuery = useQuery({ queryKey: queryKeys.accounts, queryFn: accountsApi.list })
  const beneficiariesQuery = useQuery({ queryKey: queryKeys.beneficiaries, queryFn: beneficiariesApi.list })

  const profileForm = useForm<ProfileValues>({
    resolver: zodResolver(profileSchema),
    defaultValues: { fullName: user?.fullName ?? '', phone: user?.phone ?? '' },
  })

  const passwordForm = useForm<ChangePasswordValues>({
    resolver: zodResolver(changePasswordSchema),
    defaultValues: { currentPassword: '', newPassword: '', confirmPassword: '' },
  })

  const profileMutation = useMutation({
    mutationFn: (values: ProfileValues) =>
      authApi.updateProfile({ fullName: values.fullName, phone: values.phone?.trim() || undefined }),
    onSuccess: async () => {
      setBanner('')
      setNotice('Profile updated.')
      await refreshUser()
    },
    onError: (error) => setBanner(applyServerErrors(error, profileForm.setError)),
  })

  const passwordMutation = useMutation({
    mutationFn: (values: ChangePasswordValues) =>
      authApi.changePassword({ currentPassword: values.currentPassword, newPassword: values.newPassword }),
    onSuccess: () => {
      logout()
      navigate('/login', {
        replace: true,
        state: { message: 'Password changed. Sign in again with your new password.' },
      })
    },
    onError: (error) => setBanner(applyServerErrors(error, passwordForm.setError)),
  })

  const accounts = accountsQuery.data ?? []
  const beneficiaries = beneficiariesQuery.data ?? []
  const activeAccounts = accounts.filter((account) => account.status === 'ACTIVE')
  const primaryAccount = activeAccounts[0] ?? accounts[0]
  const totalBalance = accounts
    .filter((account) => account.status !== 'CLOSED')
    .reduce((sum, account) => sum + Number(account.balance), 0)
  const customerId = user ? `BNK-${String(user.id).padStart(6, '0')}` : '—'

  return (
    <>
      <PageHeader
        eyebrow="YOUR PROFILE"
        title="Profile & security"
        description="Your customer record, linked bank accounts and branch details in one place."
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

      <section className="surface-card profile-banner">
        <div className="profile-banner-main">
          <span className="avatar avatar-hero">{initialsOf(user?.fullName)}</span>
          <div>
            <span className="eyebrow">INTERNET BANKING CUSTOMER</span>
            <h2>{user?.fullName}</h2>
            <span className="muted">{user?.email}</span>
            <div className="profile-badges">
              <StatusBadge status={user?.role ?? 'CUSTOMER'} />
              <StatusBadge status={user?.status ?? 'ACTIVE'} />
              {user?.phone ? <span className="meta-chip">Mobile number on record</span> : <span className="meta-chip">Mobile not added</span>}
            </div>
          </div>
        </div>

        <dl className="profile-facts">
          <div>
            <dt>Customer ID</dt>
            <dd>{customerId}</dd>
          </div>
          <div>
            <dt>Member since</dt>
            <dd>{formatDate(user?.createdAt)}</dd>
          </div>
          <div>
            <dt>Primary branch</dt>
            <dd>
              {primaryAccount
                ? `${primaryAccount.bankName} · ${primaryAccount.branchName}`
                : 'No branch linked yet'}
            </dd>
          </div>
          <div>
            <dt>Linked accounts</dt>
            <dd>
              {accounts.length} total · {activeAccounts.length} active
            </dd>
          </div>
          <div>
            <dt>Total relationship balance</dt>
            <dd>{formatCurrency(totalBalance)}</dd>
          </div>
          <div>
            <dt>Saved payees</dt>
            <dd>{beneficiaries.length}</dd>
          </div>
        </dl>

        <div className="profile-banner-actions">
          <Link className="button button-outline" to="/accounts">
            Manage accounts
          </Link>
          <button className="button button-ghost" type="button" onClick={logout}>
            Sign out of this session
          </button>
        </div>
      </section>

      <section className="surface-card profile-accounts">
        <div className="section-heading">
          <div>
            <span className="eyebrow">ACCOUNT & BRANCH DETAILS</span>
            <h2>Linked bank accounts</h2>
          </div>
          <Link className="text-button" to="/accounts">
            Open a new account →
          </Link>
        </div>

        {accountsQuery.isPending ? (
          <LoadingPanel label="Loading linked accounts…" />
        ) : accountsQuery.isError ? (
          <ErrorPanel message={accountsQuery.error.message} onRetry={() => void accountsQuery.refetch()} />
        ) : accounts.length === 0 ? (
          <EmptyState
            title="No linked accounts yet"
            description="Open a savings, current or fixed deposit account to start banking with Bankly."
            action={
              <Link className="button button-dark" to="/accounts">
                Open account
              </Link>
            }
          />
        ) : (
          <div className="profile-account-grid">
            {accounts.map((account) => (
              <article className="profile-account-card" key={account.accountId}>
                <div className="profile-account-top">
                  <div>
                    <span className="eyebrow">{accountTypeLabel(account.accountType)} account</span>
                    <strong>{account.accountHolderName}</strong>
                    <small>{maskAccountNumber(account.accountNumber)}</small>
                  </div>
                  <StatusBadge status={account.status} />
                </div>
                <dl className="detail-list compact-detail-list">
                  <div>
                    <dt>Bank name</dt>
                    <dd>{account.bankName}</dd>
                  </div>
                  <div>
                    <dt>Branch name</dt>
                    <dd>{account.branchName}</dd>
                  </div>
                  <div>
                    <dt>IFSC</dt>
                    <dd>{account.ifscCode}</dd>
                  </div>
                  <div>
                    <dt>Available balance</dt>
                    <dd>{formatCurrency(account.balance)}</dd>
                  </div>
                  <div>
                    <dt>Opened on</dt>
                    <dd>{formatDate(account.openedAt)}</dd>
                  </div>
                </dl>
                <Link className="text-button" to={`/accounts/${account.accountId}`}>
                  View statement →
                </Link>
              </article>
            ))}
          </div>
        )}
      </section>

      <section className="detail-grid">
        <article className="surface-card">
          <span className="eyebrow">PERSONAL DETAILS</span>
          <h2>Update profile</h2>
          <form
            className="form-stack compact-form"
            onSubmit={profileForm.handleSubmit((values) => {
              setBanner('')
              setNotice('')
              profileMutation.mutate(values)
            })}
            noValidate
          >
            <label>
              Full name
              <input {...profileForm.register('fullName')} aria-invalid={Boolean(profileForm.formState.errors.fullName)} />
              {profileForm.formState.errors.fullName && (
                <span className="field-error">{profileForm.formState.errors.fullName.message}</span>
              )}
            </label>
            <label>
              Email address
              <input value={user?.email ?? ''} readOnly disabled />
              <span className="field-help">Email changes require identity verification.</span>
            </label>
            <label>
              Mobile number <span className="label-optional">(optional)</span>
              <input
                inputMode="numeric"
                placeholder="10-digit mobile number"
                {...profileForm.register('phone')}
                aria-invalid={Boolean(profileForm.formState.errors.phone)}
              />
              {profileForm.formState.errors.phone && (
                <span className="field-error">{profileForm.formState.errors.phone.message}</span>
              )}
            </label>
            <button className="button button-primary" type="submit" disabled={profileMutation.isPending}>
              {profileMutation.isPending ? 'Saving…' : 'Save profile'}
            </button>
          </form>
        </article>

        <article className="surface-card">
          <span className="eyebrow">SECURITY</span>
          <h2>Change password</h2>
          <p className="muted">Changing your password signs out every active session.</p>
          <form
            className="form-stack compact-form"
            onSubmit={passwordForm.handleSubmit((values) => {
              setBanner('')
              setNotice('')
              passwordMutation.mutate(values)
            })}
            noValidate
          >
            <label>
              Current password
              <input
                type="password"
                autoComplete="current-password"
                {...passwordForm.register('currentPassword')}
                aria-invalid={Boolean(passwordForm.formState.errors.currentPassword)}
              />
              {passwordForm.formState.errors.currentPassword && (
                <span className="field-error">{passwordForm.formState.errors.currentPassword.message}</span>
              )}
            </label>
            <label>
              New password
              <input
                type="password"
                autoComplete="new-password"
                placeholder="At least 8 characters"
                {...passwordForm.register('newPassword')}
                aria-invalid={Boolean(passwordForm.formState.errors.newPassword)}
              />
              {passwordForm.formState.errors.newPassword && (
                <span className="field-error">{passwordForm.formState.errors.newPassword.message}</span>
              )}
            </label>
            <label>
              Confirm new password
              <input
                type="password"
                autoComplete="new-password"
                {...passwordForm.register('confirmPassword')}
                aria-invalid={Boolean(passwordForm.formState.errors.confirmPassword)}
              />
              {passwordForm.formState.errors.confirmPassword && (
                <span className="field-error">{passwordForm.formState.errors.confirmPassword.message}</span>
              )}
            </label>
            <button className="button button-dark" type="submit" disabled={passwordMutation.isPending}>
              {passwordMutation.isPending ? 'Updating…' : 'Update password'}
            </button>
          </form>
        </article>
      </section>

      <section className="surface-card profile-payees">
        <div className="section-heading">
          <div>
            <span className="eyebrow">PAYEE DIRECTORY</span>
            <h2>Saved beneficiaries</h2>
          </div>
          <Link className="text-button" to="/beneficiaries">
            Manage payees →
          </Link>
        </div>

        {beneficiariesQuery.isPending ? (
          <LoadingPanel label="Loading saved payees…" />
        ) : beneficiariesQuery.isError ? (
          <ErrorPanel message={beneficiariesQuery.error.message} onRetry={() => void beneficiariesQuery.refetch()} />
        ) : beneficiaries.length === 0 ? (
          <p className="empty-copy">No saved payees yet. Add regular recipients for faster transfers.</p>
        ) : (
          <div className="profile-payee-grid">
            {beneficiaries.slice(0, 6).map((beneficiary) => (
              <article className="profile-payee-card" key={beneficiary.id}>
                <span className="avatar">{initialsOf(beneficiary.name)}</span>
                <div>
                  <strong>{beneficiary.nickname || beneficiary.name}</strong>
                  <small>
                    {beneficiary.name} · {maskAccountNumber(beneficiary.accountNumber)}
                  </small>
                  <small>{beneficiary.bankName || 'Bankly Bank'} · added {formatDate(beneficiary.createdAt)}</small>
                </div>
              </article>
            ))}
          </div>
        )}
      </section>

      <p className="field-help profile-footnote">
        Account role: {titleCase(user?.role ?? 'CUSTOMER')} · Keep your contact details current so Bankly can reach you
        about account activity.
      </p>
    </>
  )
}
