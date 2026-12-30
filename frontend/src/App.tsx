import { useEffect } from 'react'
import { Route, Routes, useLocation } from 'react-router-dom'
import { AppLayout } from './components/AppLayout'
import { AuthLayout } from './components/AuthLayout'
import { AdminRoute, ProtectedRoute } from './components/RouteGuards'
import { AccountDetailPage } from './pages/AccountDetailPage'
import { AccountsPage } from './pages/AccountsPage'
import { BeneficiariesPage } from './pages/BeneficiariesPage'
import { DashboardPage } from './pages/DashboardPage'
import { LoginPage } from './pages/LoginPage'
import { NotFoundPage } from './pages/NotFoundPage'
import { ProfilePage } from './pages/ProfilePage'
import { RegisterPage } from './pages/RegisterPage'
import { TransferPage } from './pages/TransferPage'
import { AdminAccountsPage } from './pages/admin/AdminAccountsPage'
import { AdminBranchesPage } from './pages/admin/AdminBranchesPage'
import { AdminCustomersPage } from './pages/admin/AdminCustomersPage'
import { AdminOperationsPage } from './pages/admin/AdminOperationsPage'
import { AdminOverviewPage } from './pages/admin/AdminOverviewPage'

function ScrollToTop() {
  const { pathname } = useLocation()

  useEffect(() => {
    window.scrollTo(0, 0)
  }, [pathname])

  return null
}

export default function App() {
  return (
    <>
      <ScrollToTop />
      <Routes>
        <Route element={<AuthLayout />}>
          <Route path="/login" element={<LoginPage />} />
          <Route path="/register" element={<RegisterPage />} />
        </Route>

        <Route element={<ProtectedRoute />}>
          <Route element={<AppLayout />}>
            <Route index element={<DashboardPage />} />
            <Route path="accounts" element={<AccountsPage />} />
            <Route path="accounts/:accountId" element={<AccountDetailPage />} />
            <Route path="transfer" element={<TransferPage />} />
            <Route path="beneficiaries" element={<BeneficiariesPage />} />
            <Route path="profile" element={<ProfilePage />} />

            <Route element={<AdminRoute />}>
              <Route path="admin" element={<AdminOverviewPage />} />
              <Route path="admin/customers" element={<AdminCustomersPage />} />
              <Route path="admin/accounts" element={<AdminAccountsPage />} />
              <Route path="admin/branches" element={<AdminBranchesPage />} />
              <Route path="admin/operations" element={<AdminOperationsPage />} />
            </Route>

            <Route path="*" element={<NotFoundPage />} />
          </Route>
        </Route>
      </Routes>
    </>
  )
}
