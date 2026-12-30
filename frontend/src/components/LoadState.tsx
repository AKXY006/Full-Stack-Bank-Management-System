interface LoadingPanelProps {
  label?: string
}

export function LoadingPanel({ label = 'Loading…' }: LoadingPanelProps) {
  return (
    <div className="loading-card" role="status" aria-live="polite">
      <span className="spinner" aria-hidden="true" />
      {label}
    </div>
  )
}

interface ErrorPanelProps {
  message: string
  onRetry?: () => void
}

export function ErrorPanel({ message, onRetry }: ErrorPanelProps) {
  return (
    <div className="error-panel" role="alert">
      <div>
        <strong>We could not load this section</strong>
        <p>{message}</p>
      </div>
      {onRetry && (
        <button className="button button-outline" type="button" onClick={onRetry}>
          Try again
        </button>
      )}
    </div>
  )
}
