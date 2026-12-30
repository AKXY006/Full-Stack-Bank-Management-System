import type { ReactNode } from 'react'

type Tone = 'error' | 'success' | 'info'

interface BannerProps {
  tone?: Tone
  children: ReactNode
  action?: ReactNode
  onDismiss?: () => void
}

export function Banner({ tone = 'info', children, action, onDismiss }: BannerProps) {
  return (
    <div className={`banner banner-${tone}`} role={tone === 'error' ? 'alert' : 'status'}>
      <span>{children}</span>
      <span className="banner-actions">
        {action}
        {onDismiss && (
          <button type="button" onClick={onDismiss} aria-label="Dismiss message">
            ×
          </button>
        )}
      </span>
    </div>
  )
}
