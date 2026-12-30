import { Link } from 'react-router-dom'

interface BrandProps {
  light?: boolean
  to?: string
}

export function Brand({ light = false, to = '/' }: BrandProps) {
  return (
    <Link className={`brand${light ? ' brand-light' : ''}`} to={to} aria-label="Bankly home">
      <span className="brand-mark">B</span>
      <span>bankly</span>
    </Link>
  )
}
