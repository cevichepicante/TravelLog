import { z } from '@hono/zod-openapi'

// ── 기본 값 형식 ──────────────────────────────────────────────

export const Id = (prefix: string) =>
  z.string().openapi({ example: `${prefix}_01JABCDEF0123456789XYZ` })

export const CountryCode = z
  .string()
  .regex(/^[A-Z]{3}$/)
  .openapi({ description: 'ISO 3166-1 alpha-3 국가 코드', example: 'JPN' })

export const LocalDate = z.iso.date().openapi({ description: 'YYYY-MM-DD', example: '2024-03-10' })

export const Timestamp = z.iso.datetime().openapi({ description: 'ISO 8601 UTC', example: '2024-03-10T09:00:00Z' })

export const Latitude = z.number().min(-90).max(90).openapi({ example: 34.6937 })
export const Longitude = z.number().min(-180).max(180).openapi({ example: 135.5023 })

export const Memo = z.string().max(1000).nullable().openapi({ description: '항목당 메모 1개. 없으면 null', example: null })

// ── 응답 래퍼 ────────────────────────────────────────────────

export const dataOf = <T extends z.ZodType>(schema: T) => z.object({ data: schema })

export const itemsOf = <T extends z.ZodType>(schema: T) => z.object({ data: z.object({ items: z.array(schema) }) })

export const pageOf = <T extends z.ZodType>(schema: T) =>
  z.object({
    data: z.object({
      items: z.array(schema),
      nextCursor: z.string().nullable(),
      hasMore: z.boolean(),
    }),
  })

export const PageQuery = z.object({
  cursor: z.string().optional().openapi({ description: '이전 응답의 nextCursor' }),
  limit: z.coerce.number().int().min(1).max(100).default(20).openapi({ description: '기본 20, 최대 100' }),
})

export const ErrorResponse = z
  .object({
    error: z.object({
      code: z.string().openapi({ example: 'TRIP_NOT_FOUND' }),
      message: z.string().openapi({ example: '여행을 찾을 수 없습니다.' }),
    }),
  })
  .openapi('ErrorResponse')

export const PathId = (name: string, prefix: string) =>
  z.object({ [name]: Id(prefix).openapi({ param: { name, in: 'path' } }) })
