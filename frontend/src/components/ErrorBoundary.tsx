import { Component } from 'react'
import type { ErrorInfo, ReactNode } from 'react'

interface ErrorBoundaryProps {
  children: ReactNode
}

interface ErrorBoundaryState {
  error: Error | null
}

export class ErrorBoundary extends Component<ErrorBoundaryProps, ErrorBoundaryState> {
  state: ErrorBoundaryState = { error: null }

  static getDerivedStateFromError(error: Error): ErrorBoundaryState {
    return { error }
  }

  componentDidCatch(error: Error, info: ErrorInfo): void {
    console.error('Unhandled UI error', error, info.componentStack)
  }

  render() {
    if (this.state.error) {
      return (
        <main className="fatal-error">
          <div className="fatal-error-card">
            <span className="eyebrow">SOMETHING WENT WRONG</span>
            <h1>The app hit an unexpected error.</h1>
            <p>Your session is safe. Reload the page to continue, or contact support if the problem persists.</p>
            <button className="button button-primary" type="button" onClick={() => window.location.reload()}>
              Reload Bankly
            </button>
          </div>
        </main>
      )
    }
    return this.props.children
  }
}
