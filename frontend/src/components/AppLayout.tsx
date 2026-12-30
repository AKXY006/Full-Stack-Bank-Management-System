import { NavLink, Outlet } from 'react-router-dom'
import {
  ArrowLeftRight,
  Building2,
  Landmark,
  LayoutDashboard,
  LogOut,
  ShieldCheck,
  UserRound,
  Users,
  Wallet,
} from 'lucide-react'
import { useAuth } from '../auth/context'
import { initialsOf } from '../lib/format'
import { Brand } from './Brand'

interface NavItem {
  to: string
  label: string
  icon: typeof LayoutDashboard
  end?: boolean
}

const primaryNav: NavItem[] = [
  { to: '/', label: 'Overview', icon: LayoutDashboard, end: true },
  { to: '/accounts', label: 'Accounts', icon: Wallet },
  { to: '/transfer', label: 'Transfers', icon: ArrowLeftRight },
  { to: '/beneficiaries', label: 'Payees', icon: Users },
  { to: '/profile', label: 'Profile', icon: UserRound },
]

const adminNav: NavItem[] = [
  { to: '/admin', label: 'Admin home', icon: ShieldCheck, end: true },
  { to: '/admin/customers', label: 'Customers', icon: Users },
  { to: '/admin/accounts', label: 'All accounts', icon: Building2 },
  { to: '/admin/branches', label: 'Branches', icon: Landmark },
  { to: '/admin/operations', label: 'Operations', icon: ArrowLeftRight },
]

export function AppLayout() {
  const { user, isAdmin, logout } = useAuth()

  const renderItem = (item: NavItem) => {
    const Icon = item.icon
    return (
      <NavLink
        key={item.to}
        to={item.to}
        end={item.end}
        className={({ isActive }) => `nav-item${isActive ? ' active' : ''}`}
      >
        <span className="nav-icon" aria-hidden="true">
          <Icon size={16} strokeWidth={1.9} />
        </span>
        {item.label}
      </NavLink>
    )
  }

  return (
    <div className="app-shell">
      <aside className="sidebar">
        <Brand to="/" />
        <nav className="main-nav" aria-label="Main navigation">
          <span className="nav-caption">WORKSPACE</span>
          {primaryNav.map(renderItem)}
          {isAdmin && (
            <>
              <span className="nav-caption admin-caption">ADMINISTRATION</span>
              {adminNav.map(renderItem)}
            </>
          )}
        </nav>
        <div className="sidebar-bottom">
          <div className="support-card">
            <span className="support-icon">?</span>
            <strong>Need a hand?</strong>
            <span>Your money, all in one place.</span>
          </div>
          <div className="profile-row">
            <span className="avatar">{initialsOf(user?.fullName)}</span>
            <span className="profile-details">
              <strong>{user?.fullName}</strong>
              <small>{isAdmin ? 'Administrator' : 'Personal account'}</small>
            </span>
            <button
              className="logout-button"
              onClick={logout}
              type="button"
              aria-label="Sign out"
              title="Sign out"
            >
              <LogOut size={15} />
            </button>
          </div>
        </div>
      </aside>

      <main className="main-content">
        <Outlet />
        <footer className="app-footer">
          <span>Bankly · Personal banking</span>
          <span>Keep your sign-in details private.</span>
        </footer>
      </main>
    </div>
  )
}
