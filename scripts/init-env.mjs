import { randomBytes } from 'node:crypto'
import { readFileSync, writeFileSync } from 'node:fs'

const secret = () => randomBytes(32).toString('hex')
const values = {
  DB_PASSWORD: secret(),
  MYSQL_ROOT_PASSWORD: secret(),
  REDIS_PASSWORD: secret(),
  JWT_SECRET: secret(),
  BOOTSTRAP_ADMIN: 'campus-admin',
  BOOTSTRAP_PASSWORD: randomBytes(18).toString('base64url')
}

const template = readFileSync(new URL('../.env.example', import.meta.url), 'utf8')
const content = template.replace(/^([A-Z_]+)=\r?$/gm, (line, key) =>
  Object.hasOwn(values, key) ? `${key}=${values[key]}` : line)

try {
  // 已有数据库和管理员依赖原配置。即使重复运行，也不能重置现有凭据。
  writeFileSync(new URL('../.env', import.meta.url), content, { flag: 'wx', mode: 0o600 })
  console.log('配置已写入 .env。首次登录请查看文件中的 BOOTSTRAP_ADMIN 和 BOOTSTRAP_PASSWORD。')
} catch (error) {
  if (error.code !== 'EEXIST') throw error
  console.error('.env 已存在，原配置保持不变。')
  process.exitCode = 1
}
