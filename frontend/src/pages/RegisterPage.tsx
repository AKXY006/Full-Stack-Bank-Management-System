import { useState } from 'react'
import { zodResolver } from '@hookform/resolvers/zod'
import { useForm } from 'react-hook-form'
import { Link, useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/context'
import { Banner } from '../components/Banner'
import { applyServerErrors, registerSchema } from '../lib/validation'
import type { RegisterValues } from '../lib/validation'

export function RegisterPage() {
  const { register: registerAccount } = useAuth()
  const navigate = useNavigate()
  const [banner, setBanner] = useState('')

  const {
    register,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm<RegisterValues>({
    resolver: zodResolver(registerSchema),
    defaultValues: { fullName: '', email: '', phone: '', password: '', confirmPassword: '' },
  })

  const onSubmit = handleSubmit(async (values) => {
    setBanner('')
    try {
      await registerAccount({
        fullName: values.fullName,
        email: values.email,
        password: values.password,
        phone: values.phone?.trim() || undefined,
      })
      navigate('/', { replace: true })
    } catch (error) {
      setBanner(applyServerErrors(error, setError))
    }
  })

  return (
    <>
      <span className="eyebrow">OPEN YOUR ACCOUNT</span>
      <h2>Create your Bankly access</h2>
      <p className="muted">A few details and you are ready to start banking.</p>

      {banner && (
        <Banner tone="error" onDismiss={() => setBanner('')}>
          {banner}
        </Banner>
      )}

      <form className="form-stack" onSubmit={onSubmit} noValidate>
        <label>
          Full name
          <input
            autoComplete="name"
            placeholder="e.g. Aanya Sharma"
            aria-invalid={Boolean(errors.fullName)}
            {...register('fullName')}
          />
          {errors.fullName && <span className="field-error">{errors.fullName.message}</span>}
        </label>
        <label>
          Email address
          <input
            type="email"
            autoComplete="email"
            placeholder="you@example.com"
            aria-invalid={Boolean(errors.email)}
            {...register('email')}
          />
          {errors.email && <span className="field-error">{errors.email.message}</span>}
        </label>
        <label>
          Mobile number <span className="label-optional">(optional)</span>
          <input
            inputMode="numeric"
            autoComplete="tel"
            placeholder="10-digit mobile number"
            aria-invalid={Boolean(errors.phone)}
            {...register('phone')}
          />
          {errors.phone && <span className="field-error">{errors.phone.message}</span>}
        </label>
        <label>
          Password
          <input
            type="password"
            autoComplete="new-password"
            placeholder="At least 8 characters"
            aria-invalid={Boolean(errors.password)}
            {...register('password')}
          />
          {errors.password && <span className="field-error">{errors.password.message}</span>}
        </label>
        <label>
          Confirm password
          <input
            type="password"
            autoComplete="new-password"
            placeholder="Repeat your password"
            aria-invalid={Boolean(errors.confirmPassword)}
            {...register('confirmPassword')}
          />
          {errors.confirmPassword && <span className="field-error">{errors.confirmPassword.message}</span>}
        </label>
        <button className="button button-primary button-wide" disabled={isSubmitting} type="submit">
          {isSubmitting ? 'Creating your account…' : 'Create account'} <span aria-hidden="true">→</span>
        </button>
      </form>

      <p className="auth-switch">
        Already have a Bankly login? <Link to="/login">Sign in</Link>
      </p>
      <p className="security-note">
        <span>✦</span> We never store your password in plain text.
      </p>
    </>
  )
}
