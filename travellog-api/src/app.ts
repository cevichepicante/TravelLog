import { OpenAPIHono } from '@hono/zod-openapi'
import type { OpenAPIObjectConfigure } from '@hono/zod-openapi'
import { swaggerUI } from '@hono/swagger-ui'
import { allRoutes } from './routes/contracts'

export const OPENAPI_INFO = {
  openapi: '3.1.0',
  info: { title: 'TravelLog API', version: '2.0.0', description: 'api-spec.md v2 기준' },
  servers: [{ url: 'https://api.travellog.app/v1' }],
} satisfies Exclude<OpenAPIObjectConfigure<any, any>, Function>

export const createApp = () => {
  const app = new OpenAPIHono({
    // 검증 실패를 공통 오류 형식으로 변환
    defaultHook: (result, c) => {
      if (!result.success) {
        const issue = result.error.issues[0]
        const where = issue?.path.join('.') || 'body'
        return c.json({ error: { code: 'VALIDATION_FAILED', message: `${where}: ${issue?.message ?? 'invalid'}` } }, 400)
      }
    },
  })

  app.openAPIRegistry.registerComponent('securitySchemes', 'bearerAuth', {
    type: 'http', scheme: 'bearer', bearerFormat: 'JWT',
  })

  // 서버 골격 단계: 모든 계약을 501로 연결. 구현할 때 라우트별로 실제 핸들러로 바꾼다.
  for (const route of allRoutes) {
    app.openapi(route, ((c: any) =>
      c.json({ error: { code: 'NOT_IMPLEMENTED', message: `${route.method.toUpperCase()} ${route.path}는 아직 구현되지 않았습니다.` } }, 501)) as any)
  }

  app.doc31('/openapi.json', OPENAPI_INFO)
  app.get('/docs', swaggerUI({ url: '/openapi.json' }))
  app.get('/', (c) => c.redirect('/docs'))

  return app
}
