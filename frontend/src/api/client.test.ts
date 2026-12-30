import { beforeEach, describe, expect, it, vi } from 'vitest'
import { ApiError, api, configureApi, setAccessToken } from './client'

function jsonResponse(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: { 'Content-Type': 'application/json' },
  })
}

describe('api client', () => {
  beforeEach(() => {
    setAccessToken(null)
    configureApi({
      onRefresh: async () => null,
      onSessionExpired: () => undefined,
    })
  })

  it('unwraps the Spring response envelope', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn(async () =>
        jsonResponse({
          statusCode: 200,
          success: true,
          message: 'Accounts fetched',
          data: [{ accountId: 1, balance: 5000 }],
        }),
      ),
    )

    await expect(api('/account')).resolves.toEqual([{ accountId: 1, balance: 5000 }])
  })

  it('maps error responses to ApiError with field errors', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn(async () =>
        jsonResponse(
          {
            status: 400,
            code: 'VALIDATION_FAILED',
            message: 'Please correct the highlighted fields',
            fieldErrors: { email: 'Enter a valid email address' },
          },
          400,
        ),
      ),
    )

    const error = await api('/auth/register', { method: 'POST', body: {} }).catch((reason: unknown) => reason)

    expect(error).toBeInstanceOf(ApiError)
    expect((error as ApiError).status).toBe(400)
    expect((error as ApiError).fieldErrors.email).toBe('Enter a valid email address')
  })

  it('refreshes once and retries the original request', async () => {
    setAccessToken('expired-token')
    let refreshCalls = 0
    configureApi({
      onRefresh: async () => {
        refreshCalls += 1
        setAccessToken('fresh-token')
        return 'fresh-token'
      },
      onSessionExpired: () => undefined,
    })

    const fetchMock = vi
      .fn()
      .mockResolvedValueOnce(jsonResponse({ message: 'Unauthorized' }, 401))
      .mockResolvedValueOnce(
        jsonResponse({ statusCode: 200, success: true, message: 'ok', data: { id: 7 } }),
      )
    vi.stubGlobal('fetch', fetchMock)

    await expect(api('/auth/me')).resolves.toEqual({ id: 7 })
    expect(refreshCalls).toBe(1)

    const retryInit = fetchMock.mock.calls[1][1] as RequestInit
    expect((retryInit.headers as Record<string, string>).Authorization).toBe('Bearer fresh-token')
  })

  it('reports an expired session when refresh fails', async () => {
    const onSessionExpired = vi.fn()
    configureApi({
      onRefresh: async () => null,
      onSessionExpired,
    })
    vi.stubGlobal('fetch', vi.fn(async () => jsonResponse({ message: 'Unauthorized' }, 401)))

    await expect(api('/account')).rejects.toBeInstanceOf(ApiError)
    expect(onSessionExpired).toHaveBeenCalledOnce()
  })
})
