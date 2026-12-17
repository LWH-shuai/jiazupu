import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'
import zhCn from 'element-plus/es/locale/lang/zh-cn'
import 'element-plus/dist/index.css'
import App from './App.vue'
import router from './router'
import { permission } from './directives/permission'
import './styles/global.css'

const app = createApp(App)
app.use(createPinia())
app.use(router)
app.use(ElementPlus, { locale: zhCn })
app.directive('permission', permission)
app.mount('#app')

// ---- 无感更新兜底：服务端发布新版后，旧页面的懒加载 chunk 会被下线 ----
// 预加载失败（vite:preloadError）或路由 chunk 加载失败时，自动刷新一次加载新版
// 30 秒内只刷一次，防止新旧版本交替期的循环刷新
function reloadForNewVersion() {
  const key = 'app_chunk_reload_at'
  const last = Number(sessionStorage.getItem(key) || 0)
  if (Date.now() - last < 30_000) return
  sessionStorage.setItem(key, String(Date.now()))
  window.location.reload()
}

window.addEventListener('vite:preloadError', reloadForNewVersion)
router.onError((error) => {
  if (
    /Failed to fetch dynamically imported module|Importing a module script failed|Loading (CSS )?chunk/.test(
      error.message
    )
  ) {
    reloadForNewVersion()
  }
})
