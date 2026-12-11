# travellog-api

TravelLog 백엔드. Hono + Cloudflare Workers (DB: D1, 파일: R2).
API 계약은 [`../api-spec.md`](../api-spec.md) v2를 기준으로 하고, 코드의 Zod 스키마에서 OpenAPI 문서를 자동 생성한다.

## 구조

| 경로 | 내용 |
|---|---|
| `src/schemas/common.ts` | 공통 값 형식 (ID, 국가 코드, 날짜, 좌표), 응답 래퍼, 오류 형식 |
| `src/schemas/models.ts` | 도메인 객체 (User, Trip, Photo, Place, Badge, Schedule, Map) |
| `src/routes/contracts.ts` | 엔드포인트 계약 (경로, 요청 검증, 응답) |
| `src/app.ts` | 앱 조립, 검증 오류 변환, `/openapi.json`, `/docs` |
| `scripts/export-openapi.ts` | `openapi.json` 파일 내보내기 |
| `openapi.json` | 생성된 OpenAPI 3.1 문서 (앱 클라이언트 코드 생성 입력) |

## 명령

```sh
npm install
npm run dev        # http://127.0.0.1:8787/docs 에서 Swagger UI
npm run typecheck
npm run openapi    # openapi.json 다시 생성 (스키마를 바꾼 뒤 실행)
npm run deploy     # Cloudflare 계정 로그인 필요
```

## 현재 상태

모든 엔드포인트가 계약만 선언되어 있고 `501 NOT_IMPLEMENTED`를 반환한다. 요청 검증은 이미 동작한다.
구현할 때는 `src/app.ts`의 501 연결 대신 라우트별 핸들러를 `app.openapi(route, handler)`로 등록한다.
