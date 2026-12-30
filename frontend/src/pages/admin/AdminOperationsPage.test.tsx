import { afterEach, describe, expect, it, vi } from 'vitest'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { AdminOperationsPage } from './AdminOperationsPage'

function envelope(data: unknown): Response {
  return new Response(
    JSON.stringify({ statusCode: 200, success: true, message: 'ok', data, timestamp: '2026-01-01T00:00:00Z' }),
    { status: 200, headers: { 'Content-Type': 'application/json' } },
  )
}

const emptyPage = {
  content: [],
  page: 0,
  size: 15,
  totalElements: 0,
  totalPages: 0,
  first: true,
  last: true,
}

afterEach(() => {
  vi.unstubAllGlobals()
})

describe('AdminOperationsPage', () => {
  it('posts a teller transfer with numeric account numbers and amount', async () => {
    let postedBody: Record<string, unknown> | null = null
    vi.stubGlobal(
      'fetch',
      vi.fn(async (input: RequestInfo | URL, init?: RequestInit) => {
        const url = String(input)
        if (url.includes('/admin/transactions')) {
          return envelope(emptyPage)
        }
        if (url.includes('/admin/transfers') && init?.method === 'POST') {
          postedBody = JSON.parse(String(init.body)) as Record<string, unknown>
          return envelope({ reference: 'TXN-TEST-1' })
        }
        throw new Error(`Unexpected request: ${url}`)
      }),
    )

    const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } })
    const user = userEvent.setup()
    render(
      <QueryClientProvider client={queryClient}>
        <AdminOperationsPage />
      </QueryClientProvider>,
    )

    await user.type(screen.getByLabelText('Sender account number'), '100000000001')
    await user.type(screen.getByLabelText('Receiver account number'), '100000000002')
    const amountInputs = screen.getAllByLabelText(/Amount \(₹\)/)
    await user.type(amountInputs[1], '250.50')
    await user.click(screen.getByRole('button', { name: 'Post transfer' }))

    expect(await screen.findByText(/Transfer posted · TXN-TEST-1/)).toBeInTheDocument()
    expect(postedBody).toMatchObject({
      senderAccountNumber: 100000000001,
      receiverAccountNumber: 100000000002,
      amount: 250.5,
    })
  })
})
