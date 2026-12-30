import { Link } from 'react-router-dom'
import { PageHeader } from '../components/PageHeader'

export function NotFoundPage() {
  return (
    <>
      <PageHeader eyebrow="NOT FOUND" title="Page not found" />
      <div className="surface-card">
        <p className="empty-copy">The page you are looking for does not exist or has moved.</p>
        <Link className="button button-primary" to="/">
          Back to overview
        </Link>
      </div>
    </>
  )
}
