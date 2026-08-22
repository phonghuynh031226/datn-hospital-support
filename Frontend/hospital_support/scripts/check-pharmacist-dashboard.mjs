import fs from 'node:fs/promises'
import { parse, compileScript, compileTemplate } from '@vue/compiler-sfc'

const file = new URL('../src/views/pharmacist/DuocSiDashboard.vue', import.meta.url)
const source = await fs.readFile(file, 'utf8')
const { descriptor, errors } = parse(source, { filename: file.pathname })

if (errors.length > 0) throw errors[0]
compileScript(descriptor, { id: 'pharmacist-dashboard' })

const templateResult = compileTemplate({
  source: descriptor.template.content,
  filename: file.pathname,
  id: 'pharmacist-dashboard',
})
if (templateResult.errors.length > 0) throw templateResult.errors[0]

for (const menu of ['prescriptions', 'queue', 'reports', 'profile']) {
  if (!source.includes(`activeMenu === '${menu}'`)) {
    throw new Error(`Missing pharmacist menu: ${menu}`)
  }
}

if (/const currentUser = ref\(null\)/.test(source)) {
  throw new Error('currentUser must have a safe initial object for the first render')
}

if (!/const pharmacistAvatarUrl\s*=/.test(source)) {
  throw new Error('pharmacistAvatarUrl is used by the template but is not defined')
}

console.log('pharmacist-dashboard: ok')
