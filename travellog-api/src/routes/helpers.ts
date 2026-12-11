import type { z } from '@hono/zod-openapi'
import { ErrorResponse } from '../schemas/common'

export const auth = [{ bearerAuth: [] }]

export const jsonBody = <T extends z.ZodType>(schema: T, description?: string) => ({
  required: true,
  description,
  content: { 'application/json': { schema } },
})

export const json = <T extends z.ZodType>(schema: T, description: string) => ({
  description,
  content: { 'application/json': { schema } },
})

export const noContent = { description: '성공 (바디 없음)' } as const

const errorText = {
  400: '잘못된 요청 (VALIDATION_FAILED 등)',
  401: '인증 필요',
  403: '다른 사용자의 리소스',
  404: '리소스 없음',
  409: '충돌',
  413: '업로드 용량 초과',
  501: '아직 구현되지 않음 (서버 골격 단계)',
} as const

type ErrorStatus = keyof typeof errorText

/** 지정한 상태 코드들에 공통 ErrorResponse를 붙인다. 501은 구현 전까지 모든 라우트에 포함. */
export const errors = <S extends ErrorStatus>(...statuses: S[]) =>
  Object.fromEntries(
    [...statuses, 501].map((s) => [s, json(ErrorResponse, errorText[s as ErrorStatus])]),
  ) as Record<S | 501, ReturnType<typeof json<typeof ErrorResponse>>>
