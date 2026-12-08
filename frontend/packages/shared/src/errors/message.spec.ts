import { describe, expect, it } from 'vitest'
import { ApiError, fieldErrorMessages, fieldErrorsOf, isApiError } from './api-error'
import { ERROR_CODES } from './catalog'
import { FALLBACK_ERROR_MESSAGE, getErrorMessage, getErrorTemplate } from './message'

describe('getErrorMessage：本地模板 + data 渲染，缺模板或缺键时退回服务端文案', () => {
  it('有模板且键齐全：用本地模板渲染（18003 库存不足）', () => {
    expect(getErrorMessage(18003, { available: 3 }, '服务端文案')).toBe('库存不足，当前仅剩 3 件')
  })

  it('有模板、多个占位符：按名填充，金额字符串原样（26002、18004）', () => {
    expect(getErrorMessage(26002, { max_size: '5MB', max_mb: 5, kind_name: '图片' })).toBe(
      '图片超过 5MB，请重新选择',
    )
    expect(getErrorMessage(18004, { current_price: '6900.00' })).toBe(
      '价格已变化，当前价格 ¥6900.00',
    )
  })

  it('缺模板（未登记的码）：退回服务端文案；没有服务端文案时用 50000 统一文案', () => {
    expect(getErrorMessage(39999, null, '新的业务提示')).toBe('新的业务提示')
    expect(getErrorMessage(39999, null)).toBe(FALLBACK_ERROR_MESSAGE)
    expect(FALLBACK_ERROR_MESSAGE).toBe('系统繁忙，请稍后重试')
  })

  it('缺键：退回服务端文案；data 为 null 或键为 null 同样退回', () => {
    expect(getErrorMessage(18003, {}, '库存不足，当前仅剩 2 件')).toBe('库存不足，当前仅剩 2 件')
    expect(getErrorMessage(18003, null, '服务端')).toBe('服务端')
    expect(getErrorMessage(18003, { available: null }, '服务端')).toBe('服务端')
  })

  it('缺键且没有服务端文案：本地模板原样（占位符保留，与后端渲染规则一致）', () => {
    expect(getErrorMessage(18003, {})).toBe('库存不足，当前仅剩 {available} 件')
  })

  it('无占位符的码：直接用本地模板（18413 订单已完成）', () => {
    expect(getErrorMessage(18413, { complete_method: 'AUTO_CONFIRMED' }, 'x')).toBe('订单已完成')
  })

  it('未列入 2.5 的码不读 data', () => {
    expect(getErrorTemplate(18002)).toBe('该孤品已被其他买家拍下')
    expect(getErrorMessage(18002, { anything: 1 })).toBe('该孤品已被其他买家拍下')
  })
})

describe('ApiError', () => {
  it('带 data 的码保留 data，并可按码收窄类型（18413 complete_method）', () => {
    const error: unknown = new ApiError({
      code: 18413,
      message: '订单已完成',
      data: { complete_method: 'AUTO_CONFIRMED' },
      request_id: 'c0a8012e-5f1b-4f7a-9c1e-2b7d1f0a9e33',
      http_status: 409,
    })
    expect(isApiError(error)).toBe(true)
    expect(isApiError(error, 18003)).toBe(false)
    if (!isApiError(error, ERROR_CODES.TRADE_ORDER_COMPLETED)) throw new Error('应为 18413')
    expect(error.data?.complete_method).toBe('AUTO_CONFIRMED')
    expect(error.request_id).toBe('c0a8012e-5f1b-4f7a-9c1e-2b7d1f0a9e33')
    expect(error.displayMessage).toBe('订单已完成')
    expect(error.isAuthError).toBe(false)
    expect(error).toBeInstanceOf(Error)
  })

  it('未列入 2.5 的码：data 一律 null', () => {
    const error = new ApiError({ code: 18002, message: 'x', data: { sku_id: 1 } })
    expect(error.data).toBeNull()
    expect(error.errors).toEqual([])
    expect(error.request_id).toBeNull()
    expect(error.http_status).toBe(0)
    expect(error.is_network_error).toBe(false)
  })

  it('40101 / 40102 为登录类错误', () => {
    expect(new ApiError({ code: 40101, message: '请先登录' }).isAuthError).toBe(true)
    expect(new ApiError({ code: 40102, message: '登录已过期，请重新登录' }).isAuthError).toBe(true)
  })

  it('非 ApiError 不识别', () => {
    expect(isApiError(new Error('x'))).toBe(false)
    expect(isApiError(null)).toBe(false)
  })
})

describe('字段级错误只按 field 回显 message（不依赖 errors[].code）', () => {
  it('40001 errors：同一字段取第一条', () => {
    const error = new ApiError({
      code: 40001,
      message: '参数校验失败',
      errors: [
        { field: 'tracking_no', code: 'PATTERN', message: '运单号需为 6–30 位字母或数字' },
        { field: 'tracking_no', code: 'REQUIRED', message: '第二条' },
        { field: 'items[0].sku_id', code: 'ANY_FUTURE_CODE', message: '格式不正确' },
      ],
    })
    expect(fieldErrorsOf(error)).toEqual({
      tracking_no: '运单号需为 6–30 位字母或数字',
      'items[0].sku_id': '格式不正确',
    })
  })

  it('422 data.problems（12001）同样按字段回显', () => {
    const error = new ApiError({
      code: 12001,
      message: '商品信息不完整，请按提示修改',
      data: { problems: [{ field: 'name', code: 'REQUIRED', message: '请填写商品名称' }] },
    })
    expect(fieldErrorsOf(error)).toEqual({ name: '请填写商品名称' })
  })

  it('没有字段问题时为空对象', () => {
    expect(fieldErrorsOf(new ApiError({ code: 18002, message: 'x' }))).toEqual({})
    expect(fieldErrorMessages(undefined)).toEqual({})
  })

  it('字段名与对象原型上的属性同名时不丢提示（constructor、toString）', () => {
    expect(
      fieldErrorMessages([
        { field: 'constructor', code: 'REQUIRED', message: '提示 1' },
        { field: 'toString', code: 'REQUIRED', message: '提示 2' },
      ]),
    ).toEqual({ constructor: '提示 1', toString: '提示 2' })
  })
})
