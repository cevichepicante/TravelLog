import { createRoute, z } from '@hono/zod-openapi'
import {
  CountryCode, LocalDate, Latitude, Longitude, Memo, PageQuery, PathId, Timestamp,
  dataOf, itemsOf, pageOf,
} from '../schemas/common'
import {
  Badge, CountryDetail, MediaType, NewPlace, Photo, Place, PlaceSearchResult, PlaceSource,
  Schedule, Trip, TripSummary, User, VisitedCountry,
} from '../schemas/models'
import { auth, errors, json, jsonBody, noContent } from './helpers'

// api-spec.md v2의 엔드포인트 계약. 구현은 index.ts에서 라우트별로 연결한다.
// Friends(나중 단계)는 설계 확정 후 추가한다.

const dateRangeOk = (v: { startDate?: string; endDate?: string }) =>
  !v.startDate || !v.endDate || v.startDate <= v.endDate
const dateRangeIssue = { message: 'INVALID_DATE_RANGE: endDate가 startDate보다 이릅니다', path: ['endDate'] }

// ── Auth ─────────────────────────────────────────────────────

const AuthProvider = z.enum(['GOOGLE', 'KAKAO', 'APPLE']).openapi('AuthProvider')
const Tokens = z.object({ accessToken: z.string(), refreshToken: z.string() })
const AuthResult = dataOf(Tokens.extend({ user: User }))

export const signUp = createRoute({
  method: 'post', path: '/auth/sign-up', tags: ['Auth'], summary: '회원가입',
  request: {
    body: jsonBody(z.object({
      provider: AuthProvider,
      idToken: z.string(),
      nickname: z.string().min(1).max(30),
      handle: z.string().regex(/^[a-z0-9_]{3,20}$/),
    })),
  },
  responses: { 201: json(AuthResult, '가입 성공'), ...errors(400, 409) },
})

export const signIn = createRoute({
  method: 'post', path: '/auth/sign-in', tags: ['Auth'], summary: '로그인',
  request: { body: jsonBody(z.object({ provider: AuthProvider, idToken: z.string() })) },
  responses: { 200: json(AuthResult, '로그인 성공'), ...errors(400, 404) },
})

export const refreshToken = createRoute({
  method: 'post', path: '/auth/token/refresh', tags: ['Auth'], summary: '토큰 갱신',
  request: { body: jsonBody(z.object({ refreshToken: z.string() })) },
  responses: { 200: json(dataOf(Tokens), '갱신 성공'), ...errors(400, 401) },
})

export const signOut = createRoute({
  method: 'post', path: '/auth/sign-out', tags: ['Auth'], summary: '로그아웃', security: auth,
  responses: { 204: noContent, ...errors(401) },
})

// ── Users ────────────────────────────────────────────────────

export const getMe = createRoute({
  method: 'get', path: '/users/me', tags: ['Users'], summary: '내 프로필 (통계 포함)', security: auth,
  responses: { 200: json(dataOf(User), '내 프로필'), ...errors(401) },
})

export const updateMe = createRoute({
  method: 'patch', path: '/users/me', tags: ['Users'], summary: '프로필 수정', security: auth,
  request: { body: jsonBody(z.object({ nickname: z.string().min(1).max(30), avatarEmoji: z.string().nullable() }).partial()) },
  responses: { 200: json(dataOf(User), '수정된 프로필'), ...errors(400, 401) },
})

// ── Trips ────────────────────────────────────────────────────

const TripPath = PathId('tripId', 'trip')

const TripInput = z.object({
  title: z.string().min(1).max(100).openapi({ description: '필수. 사용자 미입력 시 앱이 날짜 + 국가로 채움' }),
  countryCode: CountryCode,
  cities: z.array(z.string().min(1)).max(30).default([]),
  startDate: LocalDate,
  endDate: LocalDate,
})

export const listTrips = createRoute({
  method: 'get', path: '/trips', tags: ['Trips'], summary: '여행 목록 (최신 시작일 순)', security: auth,
  request: {
    query: PageQuery.extend({
      q: z.string().optional().openapi({ description: '제목·도시 검색' }),
      countryCode: CountryCode.optional(),
    }),
  },
  responses: { 200: json(pageOf(TripSummary), '여행 목록'), ...errors(400, 401) },
})

export const createTrip = createRoute({
  method: 'post', path: '/trips', tags: ['Trips'], summary: '여행 생성', security: auth,
  request: { body: jsonBody(TripInput.refine(dateRangeOk, dateRangeIssue)) },
  responses: { 201: json(dataOf(Trip), '생성된 여행 (photos·places·badges는 빈 배열)'), ...errors(400, 401) },
})

export const getTrip = createRoute({
  method: 'get', path: '/trips/{tripId}', tags: ['Trips'], summary: '여행 상세 (사진·장소·뱃지 포함)', security: auth,
  request: { params: TripPath },
  responses: { 200: json(dataOf(Trip), '여행 상세'), ...errors(401, 403, 404) },
})

export const updateTrip = createRoute({
  method: 'patch', path: '/trips/{tripId}', tags: ['Trips'], summary: '여행 수정', security: auth,
  request: { params: TripPath, body: jsonBody(TripInput.partial().refine(dateRangeOk, dateRangeIssue)) },
  responses: { 200: json(dataOf(Trip), '수정된 여행'), ...errors(400, 401, 403, 404) },
})

export const deleteTrip = createRoute({
  method: 'delete', path: '/trips/{tripId}', tags: ['Trips'], summary: '여행 삭제 (사진 파일·장소 함께 삭제)', security: auth,
  request: { params: TripPath },
  responses: { 204: noContent, ...errors(401, 403, 404) },
})

// ── Uploads · Photos ─────────────────────────────────────────

const UploadContentType = z.enum([
  'image/jpeg', 'image/png', 'image/heic', 'image/webp', 'video/mp4', 'video/quicktime',
])

export const createPresignedUrls = createRoute({
  method: 'post', path: '/uploads/presigned-urls', tags: ['Photos'], summary: 'R2 업로드 URL 발급 (최대 50개)', security: auth,
  request: {
    body: jsonBody(z.object({
      files: z.array(z.object({
        fileName: z.string().min(1),
        contentType: UploadContentType,
        sizeBytes: z.number().int().positive(),
      })).min(1).max(50),
    })),
  },
  responses: {
    200: json(itemsOf(z.object({ uploadKey: z.string(), uploadUrl: z.url(), expiresAt: Timestamp })), '요청 files와 같은 순서'),
    ...errors(400, 401, 413),
  },
})

export const addPhotos = createRoute({
  method: 'post', path: '/trips/{tripId}/photos', tags: ['Photos'], summary: '사진·영상 일괄 등록 (최대 50개)', security: auth,
  request: {
    params: TripPath,
    body: jsonBody(z.object({
      items: z.array(z.object({
        uploadKey: z.string(),
        thumbnailUploadKey: z.string().nullable().default(null).openapi({ description: 'VIDEO는 필수' }),
        mediaType: MediaType,
        width: z.number().int().positive(),
        height: z.number().int().positive(),
        durationSec: z.number().positive().nullable().default(null),
        takenAt: Timestamp.nullable().default(null).openapi({ description: '앱이 EXIF에서 읽은 값' }),
        latitude: Latitude.nullable().default(null),
        longitude: Longitude.nullable().default(null),
        memo: Memo.default(null),
      }).refine((p) => p.mediaType !== 'VIDEO' || p.thumbnailUploadKey, {
        message: 'VIDEO는 thumbnailUploadKey가 필요합니다', path: ['thumbnailUploadKey'],
      })).min(1).max(50),
    })),
  },
  responses: { 201: json(itemsOf(Photo), '등록된 사진'), ...errors(400, 401, 403, 404) },
})

export const updatePhoto = createRoute({
  method: 'patch', path: '/photos/{photoId}', tags: ['Photos'], summary: '사진 수정 (null을 보내면 값 삭제)', security: auth,
  request: {
    params: PathId('photoId', 'photo'),
    body: jsonBody(z.object({
      memo: Memo, takenAt: Timestamp.nullable(), latitude: Latitude.nullable(), longitude: Longitude.nullable(),
      order: z.number().int().min(0),
    }).partial()),
  },
  responses: { 200: json(dataOf(Photo), '수정된 사진'), ...errors(400, 401, 403, 404) },
})

export const deletePhoto = createRoute({
  method: 'delete', path: '/photos/{photoId}', tags: ['Photos'], summary: '사진 삭제 (R2 파일 포함)', security: auth,
  request: { params: PathId('photoId', 'photo') },
  responses: { 204: noContent, ...errors(401, 403, 404) },
})

// ── Places ───────────────────────────────────────────────────

export const searchPlaces = createRoute({
  method: 'get', path: '/places/search', tags: ['Places'], summary: '외부 장소 검색 (서버가 대신 호출)', security: auth,
  request: {
    query: z.object({
      q: z.string().min(1),
      source: PlaceSource.exclude(['MANUAL']).optional().openapi({ description: '생략 시 서버가 국가로 선택' }),
      countryCode: CountryCode.optional(),
      latitude: z.coerce.number().min(-90).max(90).optional(),
      longitude: z.coerce.number().min(-180).max(180).optional(),
    }),
  },
  responses: { 200: json(itemsOf(PlaceSearchResult), '검색 결과'), ...errors(400, 401) },
})

export const addPlaces = createRoute({
  method: 'post', path: '/trips/{tripId}/places', tags: ['Places'], summary: '장소 일괄 등록', security: auth,
  request: { params: TripPath, body: jsonBody(z.object({ items: z.array(NewPlace).min(1).max(50) })) },
  responses: { 201: json(itemsOf(Place), '등록된 장소'), ...errors(400, 401, 403, 404) },
})

export const updatePlace = createRoute({
  method: 'patch', path: '/places/{placeId}', tags: ['Places'], summary: '장소 수정 (방문 시각, 메모, 순서)', security: auth,
  request: {
    params: PathId('placeId', 'place'),
    body: jsonBody(z.object({ visitedAt: Timestamp.nullable(), memo: Memo, order: z.number().int().min(0) }).partial()),
  },
  responses: { 200: json(dataOf(Place), '수정된 장소'), ...errors(400, 401, 403, 404) },
})

export const deletePlace = createRoute({
  method: 'delete', path: '/places/{placeId}', tags: ['Places'], summary: '장소 삭제', security: auth,
  request: { params: PathId('placeId', 'place') },
  responses: { 204: noContent, ...errors(401, 403, 404) },
})

// ── Map ──────────────────────────────────────────────────────

export const listVisitedCountries = createRoute({
  method: 'get', path: '/map/countries', tags: ['Map'], summary: '기록이 있는 나라 (지구본 마킹)', security: auth,
  responses: { 200: json(itemsOf(VisitedCountry), '방문 국가'), ...errors(401) },
})

export const getCountryDetail = createRoute({
  method: 'get', path: '/map/countries/{countryCode}', tags: ['Map'], summary: '나라 상세: 뱃지 + 여행 목록', security: auth,
  request: { params: z.object({ countryCode: CountryCode.openapi({ param: { name: 'countryCode', in: 'path' } }) }) },
  responses: { 200: json(dataOf(CountryDetail), '나라 상세'), ...errors(400, 401) },
})

// ── Badges ───────────────────────────────────────────────────

export const listBadges = createRoute({
  method: 'get', path: '/badges', tags: ['Badges'], summary: '뱃지 카탈로그', security: auth,
  request: {
    query: z.object({
      countryCode: CountryCode.optional(),
      owned: z.enum(['true', 'false']).optional().openapi({ description: 'true면 보유 뱃지만' }),
    }),
  },
  responses: { 200: json(itemsOf(Badge), '뱃지 목록'), ...errors(400, 401) },
})

export const setTripBadges = createRoute({
  method: 'put', path: '/trips/{tripId}/badges', tags: ['Badges'], summary: '여행의 뱃지 목록 교체 (빈 배열이면 모두 해제)', security: auth,
  request: { params: TripPath, body: jsonBody(z.object({ badgeIds: z.array(z.string()).max(30) })) },
  responses: { 200: json(itemsOf(Badge), '여행에 등록된 뱃지'), ...errors(400, 401, 403, 404) },
})

// ── Schedules ────────────────────────────────────────────────

const SchedulePath = PathId('scheduleId', 'sch')

const ScheduleInput = TripInput.extend({ memo: Memo.default(null) })

export const listSchedules = createRoute({
  method: 'get', path: '/schedules', tags: ['Schedules'], summary: '일정 목록 (시작일 순)', security: auth,
  request: { query: PageQuery },
  responses: { 200: json(pageOf(Schedule), '일정 목록'), ...errors(400, 401) },
})

export const createSchedule = createRoute({
  method: 'post', path: '/schedules', tags: ['Schedules'], summary: '일정 생성', security: auth,
  request: { body: jsonBody(ScheduleInput.refine(dateRangeOk, dateRangeIssue)) },
  responses: { 201: json(dataOf(Schedule), '생성된 일정'), ...errors(400, 401) },
})

export const getSchedule = createRoute({
  method: 'get', path: '/schedules/{scheduleId}', tags: ['Schedules'], summary: '일정 상세', security: auth,
  request: { params: SchedulePath },
  responses: { 200: json(dataOf(Schedule), '일정 상세'), ...errors(401, 403, 404) },
})

export const updateSchedule = createRoute({
  method: 'patch', path: '/schedules/{scheduleId}', tags: ['Schedules'], summary: '일정 수정', security: auth,
  request: { params: SchedulePath, body: jsonBody(ScheduleInput.partial().refine(dateRangeOk, dateRangeIssue)) },
  responses: { 200: json(dataOf(Schedule), '수정된 일정'), ...errors(400, 401, 403, 404) },
})

export const deleteSchedule = createRoute({
  method: 'delete', path: '/schedules/{scheduleId}', tags: ['Schedules'], summary: '일정 삭제 (기록으로 만든 여행은 남음)', security: auth,
  request: { params: SchedulePath },
  responses: { 204: noContent, ...errors(401, 403, 404) },
})

export const convertScheduleToTrip = createRoute({
  method: 'post', path: '/schedules/{scheduleId}/trip', tags: ['Schedules'],
  summary: '기록으로 저장: 일정 내용으로 여행 생성', security: auth,
  request: {
    params: SchedulePath,
    body: {
      required: false,
      description: '바꿀 값만 덮어씀 (실제 다녀온 날짜가 다를 때 등)',
      content: { 'application/json': { schema: TripInput.partial().refine(dateRangeOk, dateRangeIssue) } },
    },
  },
  responses: { 201: json(dataOf(Trip), '생성된 여행 (fromScheduleId = scheduleId)'), ...errors(400, 401, 403, 404, 409) },
})

export const allRoutes = [
  signUp, signIn, refreshToken, signOut,
  getMe, updateMe,
  listTrips, createTrip, getTrip, updateTrip, deleteTrip,
  createPresignedUrls, addPhotos, updatePhoto, deletePhoto,
  searchPlaces, addPlaces, updatePlace, deletePlace,
  listVisitedCountries, getCountryDetail,
  listBadges, setTripBadges,
  listSchedules, createSchedule, getSchedule, updateSchedule, deleteSchedule, convertScheduleToTrip,
]
