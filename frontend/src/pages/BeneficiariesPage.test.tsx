import { afterEach, describe, expect, it, vi } from 'vitest'
import { render, screen } from '@testing-library/react'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { BeneficiariesPage } from './BeneficiariesPage'

function envelope(data: unknown): Response {
  return new Response(
    JSON.stringify({ statusCode: 200, success: true, message: 'ok', data, timestamp: '2026-01-01T00:00:00Z' }),
    { status: 200, headers: { 'Content-Type': 'application/json' } },
  )
}

const beneficiary = {
  id: 1,
  name: 'Rohan Mehta',
  accountNumber: 100000000001,
  bankName: 'Bankly Bank',
  nickname: 'Rent',
  createdAt: '2026-01-01T10:00:00Z',
}

function renderPage() {
  const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } })
  return render(
    <QueryClientProvider client={queryClient}>
      <BeneficiariesPage />
    </QueryClientProvider>,
  )
}

afterEach(() => {
  vi.unstubAllGlobals()
})

describe('BeneficiariesPage', () => {
  it('shows a singular count for one saved payee', async () => {
    vi.stubGlobal('fetch', vi.fn(async () => envelope([beneficiary])))
    renderPage()

    expect(await screen.findByRole('heading', { name: '1 beneficiary' })).toBeInTheDocument()
    expect(screen.getByText('Rent')).toBeInTheDocument()
  })

  it('shows a plural count for multiple saved payees', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn(async () =>
        envelope([
          beneficiary,
          { ...beneficiary, id: 2, name: 'Neha Kapoor', accountNumber: 100000000002, nickname: null },
        ]),
      ),
    )
    renderPage()

    expect(await screen.findByRole('heading', { name: '2 beneficiaries' })).toBeInTheDocument()
  })
})
