import { createApp } from 'vue'
import { ElLoading } from 'element-plus'
import { Search, Refresh, Iphone, User, Lock } from '@element-plus/icons-vue'
import 'element-plus/es/components/loading/style/css'
import 'element-plus/es/components/message/style/css'
import 'element-plus/es/components/message-box/style/css'
import 'element-plus/es/components/notification/style/css'
import './style.css'
import App from './App.vue'
import router from './router'

const app = createApp(App)
// 字符串形式的图标属性需要全局注册，其余图标随页面加载。
for (const [name, icon] of Object.entries({ Search, Refresh, Iphone, User, Lock })) {
  app.component(name, icon)
}
app.use(ElLoading)
app.use(router)
app.mount('#app')
