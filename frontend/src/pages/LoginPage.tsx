import { useState } from 'react'
import { zodResolver } from '@hookform/resolvers/zod'
import { useForm } from 'react-hook-form'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/context'
import { Banner } from '../components/Banner'
import { applyServerErrors, loginSchema } from '../lib/validation'
import type { LoginValues } from '../lib/validation'

export function LoginPage() {
  const { login } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const [banner, setBanner] = useState('')
  const [flash] = useState(() => (location.state as { message?: string } | null)?.message ?? '')
  const [flashVisible, setFlashVisible] = useState(Boolean(flash))

  const {
    register,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm<LoginValues>({
    resolver: zodResolver(loginSchema),
    defaultValues: { email: '', password: '' },
  })

  const onSubmit = handleSubmit(async (values) => {
    setBanner('')
    try {
      await login(values)
      const from = (location.state as { from?: string } | null)?.from
      navigate(from && from.startsWith('/') ? from : '/', { replace: true })
    } catch (error) {
      setBanner(applyServerErrors(error, setError))
    }
  })

  return (
    <>
      <span className="eyebrow">WELCOME TO BANKLY</span>
      <h2>Good to see you again</h2>
      <p className="muted">Sign in to securely access your banking dashboard.</p>

      {flashVisible && flash && (
        <Banner tone="success" onDismiss={() => setFlashVisible(false)}>
          {flash}
        </Banner>
      )}

      {banner && (
        <Banner tone="error" onDismiss={() => setBanner('')}>
          {banner}
        </Banner>
      )}

      <form className="form-stack" onSubmit={onSubmit} noValidate>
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
          Password
          <input
            type="password"
            autoComplete="current-password"
            placeholder="Your password"
            aria-invalid={Boolean(errors.password)}
            {...register('password')}
          />
          {errors.password && <span className="field-error">{errors.password.message}</span>}
        </label>
        <button className="button button-primary button-wide" disabled={isSubmitting} type="submit">
          {isSubmitting ? 'Signing in…' : 'Sign in securely'} <span aria-hidden="true">→</span>
        </button>
      </form>

      <p className="auth-switch">
        New to Bankly? <Link to="/register">Create account</Link>
      </p>
      <p className="security-note">
        <span>✦</span> Your password is encrypted and never stored in plain text.
      </p>

      {import.meta.env.DEV && (
        <details className="demo-hint">
          <summary>Demo credentials</summary>
          <p>
            Admin: <code>admin@bankly.local</code> / <code>Admin@12345</code>
          </p>
          <p>Or register a new customer account in a few seconds.</p>
        </details>
      )}
    </>
  )
}
