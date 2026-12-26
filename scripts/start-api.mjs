import { spawn } from 'node:child_process'
import { existsSync, readdirSync } from 'node:fs'
import { join } from 'node:path'
import { fileURLToPath } from 'node:url'

const root = fileURLToPath(new URL('../', import.meta.url))
const config = join(root, '.env')
if (existsSync(config)) process.loadEnvFile(config)
const target = join(root, 'campus-book-api', 'target')
const jar = existsSync(target) && readdirSync(target).find(file =>
  /^campus-book-api-.+\.jar$/.test(file) && !/-(?:sources|javadoc)\.jar$/.test(file))

if (!jar) {
  console.error('请先在项目根目录运行 Maven package 构建后端。')
  process.exit(1)
}

// 统一工作目录，确保每次启动从同一位置读写 upload。
const api = spawn('java', ['-Duser.timezone=Asia/Shanghai', '-jar', join(target, jar)], {
  cwd: root, stdio: 'inherit'
})
api.on('error', () => {
  console.error('无法启动 Java，请检查 JDK 21 和 PATH。')
  process.exitCode = 1
})
api.on('exit', code => { process.exitCode = code ?? 1 })
