import { z } from '@hono/zod-openapi'
import { CountryCode, Id, Latitude, LocalDate, Longitude, Memo, Timestamp } from './common'

// api-spec.md v2의 객체 정의를 그대로 옮긴 것. 명세를 바꾸면 여기부터 바꾼다.

// ── Users ────────────────────────────────────────────────────

export const UserStats = z
  .object({
    visitedCountryCnt: z.number().int().openapi({ description: '여행 기록이 있는 나라 수' }),
    tripCnt: z.number().int(),
    ownedBadgeCnt: z.number().int(),
    scheduleCnt: z.number().int(),
    photoCnt: z.number().int(),
    placeCnt: z.number().int(),
  })
  .openapi('UserStats')

export const User = z
  .object({
    id: Id('user'),
    nickname: z.string().openapi({ example: '소윤' }),
    handle: z.string().openapi({ description: '고유 ID. 친구 찾기에 사용', example: 'soyoon' }),
    avatarEmoji: z.string().nullable().openapi({ example: '🌸' }),
    stats: UserStats,
    storageUsedBytes: z.number().int(),
    storageTotalBytes: z.number().int().openapi({ description: '사용자별 업로드 한도' }),
  })
  .openapi('User')

// ── Badges ───────────────────────────────────────────────────

export const Badge = z
  .object({
    id: Id('badge'),
    name: z.string().openapi({ example: '후지산' }),
    imageUrl: z.url(),
    countryCode: CountryCode.nullable().openapi({ description: '나라 전용 뱃지면 코드, 공용이면 null' }),
    isFree: z.boolean(),
    isOwned: z.boolean().openapi({ description: '내가 쓸 수 있는지 (무료 뱃지는 항상 true)' }),
  })
  .openapi('Badge')

// ── Photos ───────────────────────────────────────────────────

export const MediaType = z.enum(['PHOTO', 'VIDEO']).openapi('MediaType')

export const Photo = z
  .object({
    id: Id('photo'),
    tripId: Id('trip'),
    order: z.number().int(),
    mediaType: MediaType,
    url: z.url(),
    thumbnailUrl: z.url(),
    width: z.number().int(),
    height: z.number().int(),
    durationSec: z.number().nullable().openapi({ description: 'VIDEO만' }),
    takenAt: Timestamp.nullable().openapi({ description: 'EXIF 촬영 시각' }),
    latitude: Latitude.nullable(),
    longitude: Longitude.nullable(),
    memo: Memo,
    createdAt: Timestamp,
  })
  .openapi('Photo')

// ── Places ───────────────────────────────────────────────────

export const PlaceSource = z.enum(['GOOGLE', 'NAVER', 'MANUAL']).openapi('PlaceSource')

const placeFields = {
  source: PlaceSource,
  sourceId: z.string().nullable().openapi({ description: '외부 장소 ID. MANUAL이면 null', example: 'ChIJ...' }),
  name: z.string().min(1).openapi({ example: '오사카성' }),
  address: z.string().nullable(),
  category: z.string().nullable().openapi({ example: '관광명소' }),
  latitude: Latitude,
  longitude: Longitude,
}

export const PlaceSearchResult = z.object(placeFields).openapi('PlaceSearchResult')

export const Place = z
  .object({
    id: Id('place'),
    tripId: Id('trip'),
    order: z.number().int(),
    ...placeFields,
    visitedAt: Timestamp.nullable().openapi({ description: '방문 시각. 모르면 null' }),
    memo: Memo,
    createdAt: Timestamp,
  })
  .openapi('Place')

export const NewPlace = z
  .object({ ...placeFields, visitedAt: Timestamp.nullable().default(null), memo: Memo.default(null) })
  .openapi('NewPlace')

// ── Trips ────────────────────────────────────────────────────

export const CoverPhoto = z.object({ id: Id('photo'), thumbnailUrl: z.url() }).openapi('CoverPhoto')

const tripBase = {
  id: Id('trip'),
  title: z.string().openapi({ example: '2024.03 일본' }),
  countryCode: CountryCode,
  cities: z.array(z.string()).openapi({ example: ['오사카', '교토'] }),
  startDate: LocalDate,
  endDate: LocalDate,
  coverPhoto: CoverPhoto.nullable(),
  badges: z.array(Badge),
}

export const TripSummary = z
  .object({ ...tripBase, photoCnt: z.number().int(), placeCnt: z.number().int() })
  .openapi('TripSummary')

export const Trip = z
  .object({
    ...tripBase,
    photos: z.array(Photo),
    places: z.array(Place),
    fromScheduleId: Id('sch').nullable().openapi({ description: '일정에서 만든 여행이면 일정 ID' }),
    createdAt: Timestamp,
    updatedAt: Timestamp,
  })
  .openapi('Trip')

// ── Schedules ────────────────────────────────────────────────

export const Schedule = z
  .object({
    id: Id('sch'),
    title: z.string().openapi({ example: '2025.02 일본' }),
    countryCode: CountryCode,
    cities: z.array(z.string()),
    startDate: LocalDate,
    endDate: LocalDate,
    memo: Memo,
    tripId: Id('trip').nullable().openapi({ description: '기록으로 저장했으면 생성된 여행 ID' }),
    createdAt: Timestamp,
    updatedAt: Timestamp,
  })
  .openapi('Schedule')

// ── Map ──────────────────────────────────────────────────────

export const VisitedCountry = z
  .object({ countryCode: CountryCode, tripCnt: z.number().int(), lastVisitedAt: LocalDate })
  .openapi('VisitedCountry')

export const CountryDetail = z
  .object({
    countryCode: CountryCode,
    badges: z.array(Badge).openapi({ description: '이 나라 여행들에 등록된 뱃지 (중복 제거)' }),
    trips: z.array(TripSummary).openapi({ description: '최신 시작일 순' }),
  })
  .openapi('CountryDetail')
