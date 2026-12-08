import { describe, expect, it, vi } from 'vitest'
import { ApiError } from '../errors/api-error'
import { createServerClock } from '../format/countdown'
import { buildQuery, createApiClient } from './client'
import { getDicts } from './common'
import { newIdempotencyKey } from './idempotency'

const SERVER_TIME = '2026-11-21T14:35:12+08:00'
const UUID = /^[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/

function envelope(code: number, data: unknown, extra: Record<string, unknown> = {}) {
  return {
    code,
    message: code === 0 ? 'ok' : '失败文案',
    data,
    request_id: '5f0c3a9e2b7d41c8a1e6d0b4c9f27a13',
    server_time: SERVER_TIME,
    ...extra,
  }
}

function jsonResponse(body: unknown, status = 200) {
  return new Response(JSON.stringify(body), {
    status,
    headers: { 'Content-Type': 'application/json' },
  })
}

function setup(response: Response | (() => Promise<Response>), options = {}) {
  const fetch = vi.fn<typeof globalThis.fetch>(() =>
    typeof response === 'function' ? response() : Promise.resolve(response),
  )
  const client = createApiClient({ fetch, ...options })
  const call = (i = 0) => {
    const [url, init] = fetch.mock.calls[i]!
    return { url: String(url), init: init!, headers: init!.headers as Record<string, string> }
  }
  return { fetch, client, call }
}

describe('统一响应解包（api.md 1.4）', () => {
  it('code=0 返回 data，并用 server_time 校准服务器时钟', async () => {
    const clock = createServerClock(() => Date.parse('2026-11-21T14:00:00+08:00'))
    const { client, call } = setup(jsonResponse(envelope(0, { order_no: '2026112114350001' })), {
      clock,
    })

    await expect(client.get('/buyer/orders/2026112114350001')).resolves.toEqual({
      order_no: '2026112114350001',
    })
    expect(clock.now()).toBe(Date.parse(SERVER_TIME))
    expect(call().url).toBe('/api/v1/buyer/orders/2026112114350001')
    expect(call().init.method).toBe('GET')
    expect(call().init.credentials).toBe('same-origin')
    expect(client.clock).toBe(clock)
  })

  it('接口根路径可注入，不写死；多余斜杠被规整', async () => {
    const { client, call } = setup(jsonResponse(envelope(0, null)), {
      baseUrl: 'https://example.test/api/v1/',
    })
    await client.get('common/dicts')
    expect(call().url).toBe('https://example.test/api/v1/common/dicts')
    expect(client.baseUrl).toBe('https://example.test/api/v1/')
  })

  it('查询参数：空值不发送，数组重复同名参数，金额按字符串原样', async () => {
    const { client, call } = setup(jsonResponse(envelope(0, [])))
    await client.get('/buyer/products', {
      min_price: '100.00',
      category: ['INKSTONE', 'TEA_TRAY'],
      keyword: undefined,
      shop_id: null,
      page: 2,
      only_purchasable: true,
    })
    expect(call().url).toBe(
      '/api/v1/buyer/products?min_price=100.00&category=INKSTONE&category=TEA_TRAY&page=2&only_purchasable=true',
    )
    expect(buildQuery(undefined)).toBe('')
    expect(buildQuery({ a: null })).toBe('')
  })
})

describe('失败响应抛 ApiError { code, message, data, errors, request_id }', () => {
  it('带 data 的业务码（18413 complete_method）', async () => {
    const { client } = setup(
      jsonResponse(envelope(18413, { complete_method: 'AUTO_CONFIRMED' }), 409),
    )
    const error = await client.post('/buyer/orders/1/confirm-receipt').catch((e: unknown) => e)
    expect(error).toBeInstanceOf(ApiError)
    expect(error).toMatchObject({
      code: 18413,
      serverMessage: '失败文案',
      data: { complete_method: 'AUTO_CONFIRMED' },
      errors: [],
      request_id: '5f0c3a9e2b7d41c8a1e6d0b4c9f27a13',
      http_status: 409,
      is_network_error: false,
    })
    expect((error as ApiError).displayMessage).toBe('订单已完成')
  })

  it('40001：errors 原样保留，data 为 null；request_id 不解析格式', async () => {
    const errors = [
      { field: 'tracking_no', code: 'PATTERN', message: '运单号需为 6–30 位字母或数字' },
    ]
    const { client } = setup(
      jsonResponse(envelope(40001, null, { errors, request_id: '任意-不透明-值' }), 400),
    )
    const error = (await client.post('/merchant/orders/1/ship', {}).catch((e) => e)) as ApiError
    expect(error.code).toBe(40001)
    expect(error.errors).toEqual(errors)
    expect(error.data).toBeNull()
    expect(error.request_id).toBe('任意-不透明-值')
  })

  it('40101 / 40102 先交给各端处理（onAuthError），再照常抛出', async () => {
    const onAuthError = vi.fn()
    const { client } = setup(jsonResponse(envelope(40102, null), 401), { onAuthError })
    const error = await client.get('/merchant/home').catch((e) => e)
    expect(error).toBeInstanceOf(ApiError)
    expect(onAuthError).toHaveBeenCalledOnce()
    expect(onAuthError.mock.calls[0]![0].code).toBe(40102)
  })

  it('非登录类错误不触发 onAuthError', async () => {
    const onAuthError = vi.fn()
    const { client } = setup(jsonResponse(envelope(18404, null), 404), { onAuthError })
    await expect(client.get('/buyer/orders/x')).rejects.toBeInstanceOf(ApiError)
    expect(onAuthError).not.toHaveBeenCalled()
  })

  it('断网 / 代理不可达：按 50301 提示并标记为网络错误', async () => {
    const { client } = setup(() => Promise.reject(new TypeError('Failed to fetch')))
    const error = (await client.get('/buyer/home').catch((e) => e)) as ApiError
    expect(error.code).toBe(50301)
    expect(error.is_network_error).toBe(true)
    expect(error.http_status).toBe(0)
    expect(error.displayMessage).toBe('服务暂不可用，请稍后重试')
  })

  it('响应不是 JSON（如代理返回的 HTML 错误页）或不是统一结构：按 50301 处理', async () => {
    const html = setup(new Response('<html>502</html>', { status: 502 }))
    const e1 = (await html.client.get('/x').catch((e) => e)) as ApiError
    expect([e1.code, e1.http_status, e1.is_network_error]).toEqual([50301, 502, true])

    const odd = setup(jsonResponse({ hello: 'world' }, 500))
    const e2 = (await odd.client.get('/x').catch((e) => e)) as ApiError
    expect([e2.code, e2.http_status]).toEqual([50301, 500])
  })

  it('主动取消（AbortError）原样抛出，不转成业务错误', async () => {
    const abort = new DOMException('aborted', 'AbortError')
    const { client } = setup(() => Promise.reject(abort))
    await expect(client.get('/x')).rejects.toBe(abort)
  })

  it('超时（AbortSignal.timeout 的 TimeoutError）按网络错误 50301 处理', async () => {
    const { client } = setup(() => Promise.reject(new DOMException('timed out', 'TimeoutError')))
    const error = (await client.get('/x').catch((e) => e)) as ApiError
    expect(error).toBeInstanceOf(ApiError)
    expect([error.code, error.is_network_error, error.http_status]).toEqual([50301, true, 0])
    expect(error.request_id).toBeNull()
  })

  it('非统一结构响应：2xx 也按 50301，不校准时钟、不触发 onAuthError', async () => {
    const onAuthError = vi.fn()
    const clock = createServerClock(() => 1000)
    const { client } = setup(new Response('<html>cpolar offline</html>', { status: 200 }), {
      onAuthError,
      clock,
    })
    const error = (await client.get('/x').catch((e) => e)) as ApiError
    expect([error.code, error.http_status, error.is_network_error]).toEqual([50301, 200, true])
    expect(clock.isSynced).toBe(false)
    expect(onAuthError).not.toHaveBeenCalled()
  })

  it('失败后不自动重试（只请求一次）', async () => {
    const { client, fetch } = setup(() => Promise.reject(new TypeError('Failed to fetch')))
    await expect(client.post('/buyer/orders/1/cancel', {})).rejects.toBeInstanceOf(ApiError)
    expect(fetch).toHaveBeenCalledTimes(1)
  })
})

describe('请求头约定（api.md 1.3、1.8）', () => {
  it('写操作缺省不带 Idempotency-Key（客户端不自动生成，api.md 1.8），JSON 请求体', async () => {
    const { client, call } = setup(() => Promise.resolve(jsonResponse(envelope(0, null))))
    await client.post('/buyer/orders/2026112114350001/cancel', { reason: 'BUYER_OTHER' })
    await client.put('/merchant/shop', {})
    await client.patch('/ops/params/P-01', { value: '30' })
    await client.delete('/buyer/addresses/1')
    for (let i = 0; i < 4; i++) expect(call(i).headers['Idempotency-Key']).toBeUndefined()
    expect(call(0).headers['Content-Type']).toBe('application/json')
    expect(call(0).init.body).toBe('{"reason":"BUYER_OTHER"}')
    expect(call(2).init.method).toBe('PATCH')
    expect(call(3).init.method).toBe('DELETE')
    expect(call(3).init.body).toBeUndefined()
  })

  it('传入键时原样带上，同一次操作的重发沿用同一个键；GET 即使传入也不带', async () => {
    const { client, call } = setup(() => Promise.resolve(jsonResponse(envelope(0, null))))
    const key = newIdempotencyKey()
    await client.post(
      '/buyer/payments',
      { order_nos: ['2026112114350001'] },
      { idempotencyKey: key },
    )
    await client.post(
      '/buyer/payments',
      { order_nos: ['2026112114350001'] },
      { idempotencyKey: key },
    )
    await client.get('/buyer/orders', undefined, { idempotencyKey: key })
    expect(call(0).headers['Idempotency-Key']).toBe(key)
    expect(call(1).headers['Idempotency-Key']).toBe(key)
    expect(call(2).headers['Idempotency-Key']).toBeUndefined()
  })

  it('后台轮询带 X-Background-Request: 1；用户主动请求不带', async () => {
    const { client, call } = setup(() => Promise.resolve(jsonResponse(envelope(0, 3))))
    await client.get('/merchant/notices/unread-count', undefined, { background: true })
    await client.get('/merchant/notices/unread-count')
    expect(call(0).headers['X-Background-Request']).toBe('1')
    expect(call(1).headers['X-Background-Request']).toBeUndefined()
  })

  it('应用级附加请求头（如 Windows 客户端标识）与单次请求头合并', async () => {
    const { client, call } = setup(() => Promise.resolve(jsonResponse(envelope(0, null))), {
      headers: () => ({ 'X-Inkstone-Client': 'desktop/1.0.0' }),
    })
    await client.get('/buyer/home', undefined, { headers: { 'X-Extra': '1' } })
    expect(call().headers).toMatchObject({
      Accept: 'application/json',
      'X-Inkstone-Client': 'desktop/1.0.0',
      'X-Extra': '1',
    })
  })

  it('上传：FormData 原样发送，不设置 Content-Type（由浏览器生成 multipart 边界）', async () => {
    const { client, call } = setup(jsonResponse(envelope(0, { file_id: 1 })))
    const form = new FormData()
    form.append('purpose', 'CS_IMAGE')
    await client.post('/buyer/files', form)
    expect(call().init.body).toBe(form)
    expect(call().headers['Content-Type']).toBeUndefined()
  })
})

describe('Idempotency-Key 生成', () => {
  it('优先使用 crypto.randomUUID', () => {
    expect(newIdempotencyKey()).toMatch(UUID)
  })

  it('非安全上下文（无 randomUUID）时用 getRandomValues 组装 UUID v4', () => {
    const original = globalThis.crypto.randomUUID
    Object.defineProperty(globalThis.crypto, 'randomUUID', { value: undefined, configurable: true })
    try {
      const keys = new Set(Array.from({ length: 20 }, () => newIdempotencyKey()))
      expect(keys.size).toBe(20)
      for (const key of keys) expect(key).toMatch(UUID)
    } finally {
      Object.defineProperty(globalThis.crypto, 'randomUUID', {
        value: original,
        configurable: true,
      })
    }
  })
})

describe('API-395 公共字典', () => {
  it('不传 types 返回全部；传 types 以逗号分隔', async () => {
    const data = { dicts: { SHOP_STATUS: [] } }
    const { client, call } = setup(() => Promise.resolve(jsonResponse(envelope(0, data))))
    await expect(getDicts(client)).resolves.toEqual(data)
    await getDicts(client, ['ORDER_STATUS', 'CANCEL_REASON'])
    expect(call(0).url).toBe('/api/v1/common/dicts')
    expect(call(1).url).toBe('/api/v1/common/dicts?types=ORDER_STATUS%2CCANCEL_REASON')
  })
})
