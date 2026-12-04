import { createAppConfig } from '../../vite.base.ts'

export default createAppConfig({ port: 5175, base: '/ops/', inlineDeps: ['element-plus'] })
