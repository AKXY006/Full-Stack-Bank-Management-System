import type { ApiEnvelope, ApiErrorBody } from '../types/api'

const baseUrl = (import.meta.env.VITE_API_BASE_URL ?? '').replace(/\/+$/, '')

let accessToken: string | null = null
let refreshHandler: (() => Promise<string | null>) | null = null
let sessionExpiredHandler: (() => void) | null = null
let refreshInFlight: Promise<string | null> | null = null

export class ApiError extends Error {
  readonly status: number
  readonly code: string
  readonly fieldErrors: Record<string, string>

  constructor(message: string, status: number, code = 'REQUEST_FAILED', fieldErrors: Record<string, string> = {}) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.code = code
    this.fieldErrors = fieldErrors
  }
}

export function setAccessToken(token: string | null): void {
  accessToken = token
}

export function getAccessToken(): string | null {
  return accessToken
}

interface ApiHooks {
  /** Rotates the refresh token and returns a fresh access token, or null. */
  onRefresh: () => Promise<string | null>
  /** Called when the session can no longer be recovered. */
  onSessionExpired: () => void
}

export function configureApi(hooks: ApiHooks): void {
  refreshHandler = hooks.onRefresh
  sessionExpiredHandler = hooks.onSessionExpired
}

type Method = 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE'

export interface RequestOptions {
  method?: Method
  body?: unknown
  signal?: AbortSignal
  /** Attach the bearer token and allow a single transparent refresh. Defaults to true. */
  auth?: boolean
  retryOnUnauthorized?: boolean
  headers?: Record<string, string>
}

async function send(path: string, options: RequestOptions): Promise<Response> {
  const { method = 'GET', body, signal, auth = true, headers = {} } = options
  const useAuth = auth && accessToken !== null

  return fetch(`${baseUrl}${path}`, {
    method,
    signal,
    headers: {
      Accept: 'application/json',
      ...(body === undefined ? {} : { 'Content-Type': 'application/json' }),
      ...(useAuth ? { Authorization: `Bearer ${accessToken}` } : {}),
      ...headers,
    },
    ...(body === undefined ? {} : { body: JSON.stringify(body) }),
  })
}

async function readBody(response: Response): Promise<unknown> {
  if (response.status === 204) {
    return null
  }
  const text = await response.text()
  if (!text) {
    return null
  }
  try {
    return JSON.parse(text) as unknown
  } catch {
    return text
  }
}

function toApiError(status: number, payload: unknown): ApiError {
  if (payload && typeof payload === 'object') {
    const body = payload as ApiErrorBody
    return new ApiError(
      body.message || `Request failed with status ${status}`,
      status,
      body.code || 'REQUEST_FAILED',
      body.fieldErrors ?? {},
    )
  }
  if (typeof payload === 'string' && payload.trim() && !payload.trim().startsWith('<')) {
    return new ApiError(payload, status)
  }
  return new ApiError(`Request failed with status ${status}`, status)
}

async function attemptRefresh(): Promise<string | null> {
  if (!refreshHandler) {
    return null
  }
  if (!refreshInFlight) {
    refreshInFlight = refreshHandler().finally(() => {
      refreshInFlight = null
    })
  }
  return refreshInFlight
}

/**
 * Performs an HTTP call and returns the parsed JSON without unwrapping the
 * Spring `ResponseStructure` envelope. Auth endpoints use this directly.
 */
export async function http<T>(path: string, options: RequestOptions = {}): Promise<T> {
  let response = await send(path, options)

  if (response.status === 401 && options.auth !== false && options.retryOnUnauthorized !== false) {
    const renewed = await attemptRefresh()
    if (renewed) {
      response = await send(path, options)
    } else {
      sessionExpiredHandler?.()
    }
  }

  const payload = await readBody(response)

  if (!response.ok) {
    throw toApiError(response.status, payload)
  }

  return payload as T
}

/** Unwraps `{ statusCode, success, message, data }` responses. */
export async function api<T>(path: string, options: RequestOptions = {}): Promise<T> {
  const payload = await http<ApiEnvelope<T>>(path, options)
  if (payload && typeof payload === 'object' && 'data' in payload) {
    if (payload.success === false) {
      throw new ApiError(payload.message || 'Request failed', payload.statusCode || 500)
    }
    return payload.data
  }
  return payload as T
}

export type QueryValue = string | number | boolean | undefined | null

export function toQuery(params: Record<string, QueryValue>): string {
  const search = new URLSearchParams()
  for (const [key, value] of Object.entries(params)) {
    if (value !== undefined && value !== null && value !== '') {
      search.set(key, String(value))
    }
  }
  const query = search.toString()
  return query ? `?${query}` : ''
}

export function newIdempotencyKey(): string {
  if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
    return crypto.randomUUID()
  }
  return `idem-${Date.now()}-${Math.random().toString(36).slice(2, 10)}`
}
