// 请求封装（api.md 1.3～1.8、coding-standards 3.2「前端请求约定」）：统一响应解包、失败抛 ApiError、server_time 校准、
// 调用方显式传入时才带 Idempotency-Key、后台轮询带 X-Background-Request、未登录 / 会话过期交给各端处理。
// 接口地址由调用方注入，不写死主机。读写都不自动重试（api.md 1.4）。
import { ApiError } from '../errors/api-error'
import { ERROR_CODES, ERROR_MESSAGES } from '../errors/catalog'
import { createServerClock, type ServerClock } from '../format/countdown'
import type { ApiEnvelope } from '../types/common'

export type HttpMethod = 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE'
export type QueryValue = string | number | boolean | null | undefined
export type Query = Record<string, QueryValue | readonly QueryValue[]>

export const DEFAULT_API_BASE_URL = '/api/v1'
export const IDEMPOTENCY_KEY_HEADER = 'Idempotency-Key'
export const BACKGROUND_REQUEST_HEADER = 'X-Background-Request'

export interface ApiClientOptions {
  /** 接口根路径，缺省 `/api/v1`（同源，经 Vite 代理 / Nginx 转发）；各应用可由环境变量注入 */
  baseUrl?: string
  /** 缺省使用全局 fetch（测试时注入替身） */
  fetch?: typeof fetch
  /** 服务器时钟：每次响应用 `server_time` 校准，倒计时以它为准 */
  clock?: ServerClock
  /** 每个请求附加的请求头，如 Windows 客户端的 `X-Inkstone-Client: desktop/<版本>`（api.md 1.3） */
  headers?: Record<string, string> | (() => Record<string, string>)
  /** 40101 / 40102：买家端弹登录框、后台跳登录页并记录原地址（ux-spec 6.9）；回调后错误照常抛出 */
  onAuthError?: (error: ApiError) => void
}

export interface RequestOptions {
  method?: HttpMethod
  /** 查询参数：null / undefined 不发送，数组按同名参数重复发送 */
  query?: Query
  /** 普通对象按 JSON 发送；FormData 按 multipart 发送（上传，api.md 1.10） */
  body?: unknown
  headers?: Record<string, string>
  /**
   * Idempotency-Key（api.md 1.8）：只有传入时才发送该请求头，客户端不自动生成；只用于 1.8 登记的 5 个接口
   * （API-148 / 231 / 237 / 271 / 303），其封装函数把键作为必填参数。键用 `newIdempotencyKey()` 生成，上一次提交以
   * `is_network_error` 或 40902 结束时再次提交沿用同一个键。GET 从不携带。
   */
  idempotencyKey?: string
  /** 定时刷新、角标轮询等非用户主动的请求：带 `X-Background-Request: 1`，不刷新后台空闲计时（api.md 1.3） */
  background?: boolean
  signal?: AbortSignal
}

export interface ApiClient {
  request<T>(path: string, options?: RequestOptions): Promise<T>
  get<T>(
    path: string,
    query?: Query,
    options?: Omit<RequestOptions, 'method' | 'query' | 'body'>,
  ): Promise<T>
  post<T>(
    path: string,
    body?: unknown,
    options?: Omit<RequestOptions, 'method' | 'body'>,
  ): Promise<T>
  put<T>(
    path: string,
    body?: unknown,
    options?: Omit<RequestOptions, 'method' | 'body'>,
  ): Promise<T>
  patch<T>(
    path: string,
    body?: unknown,
    options?: Omit<RequestOptions, 'method' | 'body'>,
  ): Promise<T>
  delete<T>(path: string, options?: Omit<RequestOptions, 'method'>): Promise<T>
  readonly clock: ServerClock
  readonly baseUrl: string
}

/** 拼接查询串（键值都做 URL 编码；金额等按字符串原样传，api.md 1.7）。 */
export function buildQuery(query: Query | undefined): string {
  if (!query) return ''
  const params = new URLSearchParams()
  for (const [key, value] of Object.entries(query)) {
    const values: readonly QueryValue[] = Array.isArray(value) ? value : [value as QueryValue]
    for (const v of values) {
      if (v !== null && v !== undefined) params.append(key, String(v))
    }
  }
  const text = params.toString()
  return text ? `?${text}` : ''
}

function joinUrl(baseUrl: string, path: string): string {
  return `${baseUrl.replace(/\/+$/, '')}/${path.replace(/^\/+/, '')}`
}

function isEnvelope(value: unknown): value is ApiEnvelope {
  return (
    typeof value === 'object' &&
    value !== null &&
    typeof (value as ApiEnvelope).code === 'number' &&
    typeof (value as ApiEnvelope).message === 'string'
  )
}

/**
 * 请求未到达服务端（含 `TimeoutError`）或响应不是统一结构（代理 / 穿透返回的 HTML、截断的响应体，与 HTTP 状态无关）：
 * 按 50301 提示并标记 `is_network_error`；`request_id` 为 null，不校准时钟、不触发登录处理（api.md 1.4）。
 */
function unavailableError(httpStatus: number): ApiError {
  return new ApiError({
    code: ERROR_CODES.SERVICE_UNAVAILABLE,
    message: ERROR_MESSAGES[ERROR_CODES.SERVICE_UNAVAILABLE],
    http_status: httpStatus,
    is_network_error: true,
  })
}

/** 只有主动取消原样抛出；`AbortSignal.timeout()` 产生的 `TimeoutError` 按网络错误处理（api.md 1.4）。 */
const isAbort = (error: unknown) =>
  typeof error === 'object' && error !== null && (error as { name?: unknown }).name === 'AbortError'

export function createApiClient(options: ApiClientOptions = {}): ApiClient {
  const baseUrl = options.baseUrl ?? DEFAULT_API_BASE_URL
  const clock = options.clock ?? createServerClock()
  const fetchImpl = options.fetch ?? ((input, init) => globalThis.fetch(input, init))

  async function request<T>(path: string, req: RequestOptions = {}): Promise<T> {
    const method = req.method ?? 'GET'
    const headers: Record<string, string> = {
      Accept: 'application/json',
      ...(typeof options.headers === 'function' ? options.headers() : options.headers),
      ...req.headers,
    }
    let body: BodyInit | undefined
    if (req.body instanceof FormData) {
      body = req.body // 由浏览器设置 multipart 边界
    } else if (req.body !== undefined) {
      headers['Content-Type'] = 'application/json'
      body = JSON.stringify(req.body)
    }
    if (method !== 'GET' && req.idempotencyKey !== undefined) {
      headers[IDEMPOTENCY_KEY_HEADER] = req.idempotencyKey
    }
    if (req.background) headers[BACKGROUND_REQUEST_HEADER] = '1'

    let response: Response
    try {
      response = await fetchImpl(joinUrl(baseUrl, path) + buildQuery(req.query), {
        method,
        headers,
        body,
        credentials: 'same-origin',
        signal: req.signal,
      })
    } catch (error) {
      if (isAbort(error)) throw error
      throw unavailableError(0)
    }

    let envelope: unknown
    try {
      envelope = await response.json()
    } catch (error) {
      if (isAbort(error)) throw error
      throw unavailableError(response.status)
    }
    if (!isEnvelope(envelope)) throw unavailableError(response.status)

    clock.sync(envelope.server_time)
    if (envelope.code === 0) return envelope.data as T

    const error = new ApiError({
      code: envelope.code,
      message: envelope.message,
      data: envelope.data,
      errors: envelope.errors,
      request_id: envelope.request_id,
      http_status: response.status,
    })
    if (error.isAuthError) options.onAuthError?.(error)
    throw error
  }

  return {
    request,
    get: (path, query, opts) => request(path, { ...opts, method: 'GET', query }),
    post: (path, body, opts) => request(path, { ...opts, method: 'POST', body }),
    put: (path, body, opts) => request(path, { ...opts, method: 'PUT', body }),
    patch: (path, body, opts) => request(path, { ...opts, method: 'PATCH', body }),
    delete: (path, opts) => request(path, { ...opts, method: 'DELETE' }),
    clock,
    baseUrl,
  }
}
