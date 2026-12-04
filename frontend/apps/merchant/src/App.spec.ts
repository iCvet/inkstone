import { flushPromises, mount } from '@vue/test-utils'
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
  await flushPromises()
  return { wrapper, router }
}

describe('商家后台应用骨架', () => {
  it('根路径渲染首页占位，页面编号为 PG-104', async () => {
    const { wrapper, router } = await mountAt('/')
    expect(router.currentRoute.value.meta.pageId).toBe('PG-104')
    expect(wrapper.find('h1').text()).toBe('商家后台')
    expect(wrapper.text()).toContain('首页建设中')
  })

  it('未知路径显示「页面不存在」，点击「返回首页」回到首页', async () => {
    const { wrapper, router } = await mountAt('/no-such-page')
    expect(router.currentRoute.value.name).toBe('NotFound')
    expect(wrapper.text()).toContain('页面不存在')

    await wrapper.get('button').trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.name).toBe('Home')
  })
})
