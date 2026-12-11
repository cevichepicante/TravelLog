// openapi.json을 파일로 내보낸다. 앱 클라이언트 코드 생성의 입력으로 쓴다.
// usage: npm run openapi
import { writeFileSync } from 'node:fs'
import { fileURLToPath } from 'node:url'
import { createApp, OPENAPI_INFO } from '../src/app'

const doc = createApp().getOpenAPI31Document(OPENAPI_INFO)
const out = fileURLToPath(new URL('../openapi.json', import.meta.url))
writeFileSync(out, JSON.stringify(doc, null, 2) + '\n')
console.log(`wrote ${out} (${Object.keys(doc.paths ?? {}).length} paths)`)
