import { Navigate, Outlet } from 'react-router-dom'
import { useAuth } from '../auth/context'
import { Brand } from './Brand'
import { LoadingPanel } from './LoadState'

export function AuthLayout() {
  const { status } = useAuth()

  if (status === 'loading') {
    return (
      <div className="route-loader">
        <LoadingPanel label="Restoring your secure session…" />
      </div>
    )
  }

  if (status === 'authenticated') {
    return <Navigate to="/" replace />
  }

  return (
    <main className="auth-page">
      <section className="auth-story">
        <Brand light to="/login" />
        <div className="story-copy">
          <span className="pill">
            <span className="status-dot" /> Banking, made personal
          </span>
          <h1>
            Your money.
            <br />
            Your next move.
          </h1>
          <p>A simpler, clearer way to stay on top of your accounts and move money with confidence.</p>
          <div className="story-card">
            <span className="story-card-label">YOUR FINANCES, IN FOCUS</span>
            <div className="story-card-lines">
              <i />
              <i />
              <i />
            </div>
            <div className="story-card-bottom">
              <span>Everyday banking</span>
              <strong>•••• 2048</strong>
            </div>
          </div>
        </div>
        <span className="auth-footnote">Password hashing · Token-based sign-in</span>
      </section>

      <section className="auth-panel">
        <div className="auth-form-wrap">
          <Outlet />
        </div>
      </section>
    </main>
  )
}
