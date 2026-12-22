# Architecture Cloud Design
<img src="https://github.com/SandyAryadika/Ifishy-C242-PS164/blob/main/CloudComputing/Architecture%20Ifishy.png" alt="Ifishy architecture">
<br>
The architecture of IFISHY involves:

- Backend API: Node.js/Express service, packaged as a Docker image.
- PostgreSQL (shared Docker container): Manages relational database operations (database `ifishy`, shared with other portfolio backends).
- Cloudflare R2: Stores user images (avatars, post images, scan images).
- Logging: Structured application logs.

# [Ifishy API Endpoints Documentation](https://docs.google.com/spreadsheets/d/1AnR8ifyktgZRyspRoGS_CgjIDOoaJQElb6PeBWj_5q8/edit?gid=0#gid=0)
This API supports user management, community interaction, and article access. This README is authoritative for the current R2 upload flow; update the linked spreadsheet separately if it still describes multipart uploads.

- `GET /health` checks database connectivity (and Redis when configured) and returns `200` or `503`.
- `GET /dashboard/:email` and `GET /profile/:email` require a Bearer token and only return the authenticated user's own data; requests for another email return `403 FORBIDDEN`. Emails are matched case-insensitively.
- `PUT /update` and `DELETE /delete` require a Bearer token.
- `POST /api/auth/logout` requires a Bearer token and revokes that specific token (`jti`) until it expires. Registering an already-used email or username returns `409 CONFLICT`; registration and login treat emails case-insensitively.
- JSON and URL-encoded request bodies are limited to `100kb` (`413 PAYLOAD_TOO_LARGE` when exceeded).
- Profile photos are attached through `POST /upload-photo` or `PUT /update-photo-profile` using an existing `imageKey`.
- Community posts, comments, replies, votes, shares, and bookmarks are available under `/community`, `/comments`, and `/bookmark`.
- `/articles` and `/articles/:id` expose seeded articles. The scraping endpoint has been removed; article data is managed through `prisma/seed.js`.
- `POST /scan-history` saves a scan, while `GET /scan-history/:userId` requires a token and only returns the caller's own history. An empty history returns `200` with `data: []`.
- All resource IDs are UUID strings. PostgreSQL stores them as native `uuid` values (16 bytes), including users, posts, comments, replies, bookmarks, articles, and scan history. Path and body IDs must be valid UUIDs; invalid IDs return `400` or `404`.
- List endpoints use `limit` (default `10`, maximum `100`) and `offset` (default `0`).
- The backend does not expose `/predict`; prediction and image compression are handled on-device by the mobile app.

## Image Upload Flow
The backend does not accept multipart image uploads. Images are uploaded directly to Cloudflare R2 with a presigned URL:

1. `POST /api/auth/uploads/presign` with `{ purpose, contentType, size }` (`size` in bytes is required and must not exceed the policy limit).
2. Upload the file bytes with HTTP `PUT` to the returned `uploadUrl`, sending the exact `Content-Type` header and the declared `Content-Length` (these values are part of the R2 signature).
3. `POST /api/auth/uploads/complete` with `{ key }` to verify the object exists, its size/type are allowed, and its magic bytes match the declared image type.
4. Attach the returned `key` as `imageKey` on the target endpoint (avatar, post, or scan).

Upload policies:

| Purpose | Prefix | Max size | Content types |
| --- | --- | --- | --- |
| `avatar` | `avatars/{userId}/` | 5 MB | JPEG, PNG, WebP |
| `post` | `posts/{userId}/` | 10 MB | JPEG, PNG, WebP |
| `scan` | `scans/{userId}/` | 15 MB | JPEG, PNG, WebP |

Object keys use the format `{prefix}/{userId}/{uuid}.{ext}`, where `{userId}` is the user's UUID and `{uuid}` is a server-generated UUID. Avatar and post images are public and served from `R2_PUBLIC_BASE_URL`. Scan images use `R2_BUCKET_PRIVATE` with short-lived signed URLs when that bucket is configured. Upload IDs and keys are not secrets. Presign requests are rate-limited (30/minute per IP and 60/hour per authenticated user); clients should compress images before requesting a presigned URL. Mobile clients must treat all IDs as strings, not integers.

`DELETE /api/auth/uploads` removes an unattached upload. It returns `409 CONFLICT` when the key is still referenced by a profile photo, post, or scan. Replacing a profile photo or post image deletes the old object immediately, and deleting an account removes all of its objects; the cleanup script is only for orphaned objects left by interrupted operations.

# Technology Stack
IFISHY utilizes a robust and modern tech stack for its development and deployment:

### Backend
- Node.js: The core runtime environment for backend development.
- Express.js: A lightweight framework for routing and middleware.
- Prisma: ORM and migration tool for PostgreSQL.
- Cloudflare R2: S3-compatible object storage for user images.
- Redis: Cache and distributed rate limiting (falls back to in-memory limits when unset).
- jose: JWT signing and verification.
- bcrypt: Password hashing.
- Zod: Request validation.
- Pino: Structured logging.

### Database
- PostgreSQL (shared Docker container `shared-postgres`): Relational database operations managed via Prisma ORM.

# Running Locally
Prerequisites: Node.js 22+, PostgreSQL, and (optionally) Redis. R2 is required only for upload-related endpoints.

### Step 1: Install Dependencies
```bash
npm install
```

### Step 2: Configure Environment Variables
Create a `.env` file based on `.env.example`. The minimum required values are `JWT_SECRET` and `DATABASE_URL`.

```env
PORT=9080
# Minimum 32 characters; generate with: openssl rand -hex 32
JWT_SECRET=change-me-to-a-long-random-secret-at-least-32-chars
DATABASE_URL=postgresql://user:password@127.0.0.1:5442/ifishy?schema=public
REDIS_URL=redis://127.0.0.1:6399
CORS_ORIGINS=http://localhost:3000,http://localhost:5173
LOG_LEVEL=info
# Set to 1 (or true) when running behind one trusted reverse proxy (Cloudflare Tunnel/nginx)
TRUST_PROXY=false
R2_ACCOUNT_ID=
R2_ACCESS_KEY_ID=
R2_SECRET_ACCESS_KEY=
R2_BUCKET_PUBLIC=ifishy
R2_BUCKET_PRIVATE=ifishy-private
R2_PUBLIC_BASE_URL=https://media.example.com
```

`validateEnv` rejects `JWT_SECRET` shorter than 32 characters or matching known default/weak values, requires `DATABASE_URL` to be a `postgres://` or `postgresql://` URL, validates `PORT` when present, and rejects partially configured R2 credentials. Leave all R2 fields empty to run without object storage (upload endpoints return `503 STORAGE_UNAVAILABLE`).

### Step 3: Prepare the Database
```bash
npx prisma generate
npm run prisma:deploy
npm run db:seed
```

The seed is idempotent and only inserts the three starter articles when the articles table is empty.

### Step 4: Run the Application
```bash
npm run dev:node
```

The API listens on `PORT` (default `8080`; the local `.env.example` uses `9080`). Verify it with:

```bash
curl http://localhost:9080/health
curl http://localhost:9080/api/articles
```

### Step 5: Run Tests
```bash
npm test
npm run lint
npm run test:integration
```

`test:integration` uses `DATABASE_URL` and creates temporary users/posts, then deletes them. Run `npm run prisma:deploy` and `npm run db:seed` first. Set `REDIS_URL` to an empty value to use in-memory rate limiting during tests.

# Storage Maintenance
### Backfill legacy `/uploads`
Legacy database values such as `/uploads/image-post/foo.png` can be migrated to R2 from a local directory:

```bash
npm run storage:backfill -- --source=/path/to/uploads
npm run storage:backfill -- --source=/path/to/uploads --apply
```

The script is a dry run by default. It validates image signatures, uploads valid files, and rewrites `users.profile_photo`, `posts.image_url`, and `scan_history.fish_image`.

### Remove orphaned objects
Objects that are not referenced by the database can be removed after a grace period:

```bash
npm run storage:cleanup
npm run storage:cleanup -- --apply
npm run storage:cleanup -- --older-than-hours=48 --apply
```

The default is a 24-hour dry run. Attached objects are never deleted by the script.

### Legacy static files
The backend no longer serves `/uploads`; avatars and post images are served from R2 through `R2_PUBLIC_BASE_URL`. Keep `R2_PUBLIC_BASE_URL` pointed at the custom domain bound to the public bucket.

# Running with Docker

### Production Stack (Docker Compose)
Menjalankan backend dan Redis 7; PostgreSQL 16 adalah container bersama (`shared-postgres`) di external Docker network `shared-db` (satu container untuk semua backend portofolio, database terpisah per aplikasi):
```bash
# Shared network & database disiapkan di stack /mnt/ssd/postgres
# Dari root repositori; siapkan .env (JWT_SECRET >= 32 karakter, DB_PASS sesuai role `ifishy`)
docker compose up -d --build
```
Stack produksi secara otomatis menjalankan `npx prisma migrate deploy` dan inisialisasi seed artikel saat kontainer backend start. Backend di-bind ke `127.0.0.1` sehingga hanya dapat diakses lewat reverse proxy/Cloudflare Tunnel, sedangkan Redis hanya dapat diakses dari jaringan internal Compose. Healthcheck backend memeriksa `GET /health`.

### Development Stack (Hot-Reload)
Menjalankan stack dev dengan volume mounting untuk hot reload:
```bash
# Dari root repositori
docker compose -f docker-compose.dev.yml up -d
```

### Standalone Docker Image
Build dan jalankan image backend saja:
```bash
docker build -t ifishy-backend .
docker run --env-file .env -p 8080:8080 ifishy-backend
```

# Environment Variables
- `PORT`: HTTP port. Default `8080`.
- `JWT_SECRET`: Secret used to sign and verify JWT access tokens. Required, minimum 32 characters, and must not be a default/weak value. Tokens are signed with HS256 including `iss: ifishy-api`, `aud: ifishy-client`, a random `jti`, and a 2-day expiry.
- `DATABASE_URL`: Prisma PostgreSQL connection string (`postgresql://` or `postgres://`). Required.
- `REDIS_URL`: Optional Redis connection string for cache, token revocation, and distributed rate limiting. When unset, rate limits and revoked-token storage fall back to in-memory per instance.
- `CORS_ORIGINS`: Comma-separated browser origins. When empty, browser cross-origin requests are denied; requests without an `Origin` header (mobile clients) are still allowed.
- `TRUST_PROXY`: Set to `1`/`true` (or a hop count/subnet) when running behind a trusted reverse proxy such as Cloudflare Tunnel or nginx so `req.ip` reflects the client address. Default: disabled.
- `LOG_LEVEL`: Pino log level. Default `info`.
- `R2_ACCOUNT_ID`: Cloudflare account ID.
- `R2_ACCESS_KEY_ID`: R2 access key ID.
- `R2_SECRET_ACCESS_KEY`: R2 secret access key.
- `R2_BUCKET_PUBLIC`: R2 bucket used for avatar and post uploads.
- `R2_BUCKET_PRIVATE`: Optional separate private R2 bucket for scan images. When set, scan URLs are short-lived signed URLs.
- `R2_PUBLIC_BASE_URL`: Public custom domain for the public bucket (for example `https://media.example.com`).

# Operational Notes
- All image endpoints validate ownership of the object key against the authenticated user.
- Authenticated requests verify the token signature/claims, reject revoked tokens, and confirm the user still exists in the database.
- Login/register are rate-limited to 10 attempts per minute per IP and per normalized email; `POST /api/auth/uploads/presign` is limited to 30 requests per minute per IP and 60 per hour per user; the global API limiter allows 300 requests per minute. Set `REDIS_URL` for shared limits across multiple instances; without it, limits are per instance.
- Access tokens are sent as `Authorization: Bearer <token>`. Logout revokes the presented token until its `exp` (stored in Redis when configured, with an in-memory fallback).
- Scan history metadata is private: a user can only read their own history. Configure `R2_BUCKET_PRIVATE` to keep scan images private; otherwise scans fall back to the public bucket.
- Replacing a profile photo or post image deletes the previous R2 object. Deleting an account removes all objects under the user's avatar, post, and scan prefixes.
