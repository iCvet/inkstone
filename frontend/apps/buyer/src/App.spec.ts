import { mount } from '@vue/test-utils'
import { createPinia } from 'pinia'
import { describe, expect, it } from 'vitest'
import { createMemoryHistory } from 'vue-router'
import App from './App.vue'
import { createAppRouter } from './router'

async function mountAt(path: string) {
  const router = createAppRouter(createMemoryHistory())
  await router.push(path)
  await router.isReady()
  const wrapper = mount(App, { global: { plugins: [createPinia(), router] } })
  return { wrapper, router }
}

describe('买家端应用骨架', () => {
  it('根路径渲染首页占位，页面编号为 PG-001', async () => {
    const { wrapper, router } = await mountAt('/')
    expect(router.currentRoute.value.meta.pageId).toBe('PG-001')
    expect(wrapper.find('h1').text()).toBe('砚台文化电商平台')
  })

  it('未知路径渲染「页面不存在」并提供返回首页链接', async () => {
    const { wrapper, router } = await mountAt('/no-such-page')
    expect(router.currentRoute.value.name).toBe('NotFound')
    expect(wrapper.find('h1').text()).toBe('页面不存在')
    expect(wrapper.find('a').attributes('href')).toBe('/')
  })
})
