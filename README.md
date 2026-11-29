# Newsora API

Spring Boot REST API for the Newsora news site and newsroom CMS. This repository provides public content, editorial APIs, authentication, persistence, migrations, image uploads, and OpenAPI documentation.

Frontend repository: https://github.com/HoHaiHa/news-app-front-end

## Features

- Public news, search, category, topic, media, and SEO APIs.
- Country-aware content for Vietnam and the United States; articles can target multiple countries.
- CMS APIs for articles, categories, topics, media, site settings, users, and audit history.
- JWT access tokens with short lifetimes and rotating refresh tokens in HttpOnly cookies.
- Role-based authorization for editors and administrators.
- H2 for local development and PostgreSQL support for deployment.
- Flyway migrations and OpenAPI 3 documentation.
- Image uploads up to 10 MB; supported formats are PNG, JPEG, GIF, and WebP. Storage can use local disk in development or Cloudflare R2 in deployment.

## Technology

- Java 21 and Spring Boot 4.2
- Spring MVC, Spring Data JPA, Spring Security, OAuth2 Resource Server, Bean Validation
- H2 / PostgreSQL, Flyway, Springdoc OpenAPI

## Requirements

JDK 21 and Git. The Maven wrapper is included, so a separate Maven installation is not required.

## Run locally

From the backend repository directory:

~~~powershell
$env:ADMIN_EMAIL = 'admin@newsapp.local'
$env:ADMIN_PASSWORD = 'Change-this-local-password-2026'
$env:NEWS_JWT_SECRET = 'replace-with-a-random-secret-of-at-least-32-bytes'
$env:CORS_ALLOWED_ORIGINS = 'http://localhost:3000'
.\mvnw.cmd spring-boot:run
~~~

The API listens at http://localhost:8080. Local data defaults to an H2 file at data/news-app-live, relative to the backend working directory.

If ADMIN_PASSWORD is empty and bootstrap is enabled, the first administrator gets a randomly generated one-time password printed in the backend log. A configured password must be at least 12 characters. Bootstrap creates an administrator only when the user table is empty.

Start the frontend separately. Its default API base URL is http://localhost:8080/api.

## OpenAPI and health

- Swagger UI: http://localhost:8080/swagger-ui.html
- OpenAPI JSON: http://localhost:8080/v3/api-docs
- Health: http://localhost:8080/actuator/health

Administrative endpoints use the bearerAuth JWT scheme. Use the access token returned by POST /api/auth/login in Swagger's Authorize dialog.

## API overview

| Area | Base path | Access |
| --- | --- | --- |
| Authentication | /api/auth | Public login/refresh/logout; JWT for profile/password |
| Public content | /api/public | Public |
| Articles and editorial content | /api/admin | JWT; role checks apply |
| User administration | /api/admin/users | JWT; administrator only |
| Image uploads | /api/admin/uploads | JWT; role checks apply |
| Sitemap and robots | /sitemap.xml, /robots.txt | Public |

Key operations include:

- Public: GET /api/public/home, /categories, /articles, /articles/{slug}, /topics, /media/{type}, and /seo.
- Authentication: POST /api/auth/login, /refresh, /logout; GET /api/auth/me; POST /api/auth/password.
- Articles: GET/POST /api/admin/articles, GET/PUT/DELETE /api/admin/articles/{id}, PATCH /api/admin/articles/{id}/status.
- Categories, topics, and media: CRUD endpoints under /api/admin/categories, /api/admin/topics, and /api/admin/media.
- Settings and audit: GET/PUT /api/admin/settings and GET /api/admin/audit.
- Users: CRUD endpoints under /api/admin/users.
- Images: POST /api/admin/uploads/images using multipart/form-data.

List APIs use zero-based page and size parameters where applicable. Public content requests accept a country code; VN is the default.

## Configuration

Configuration is read from environment variables or standard Spring properties. The backend does not automatically load a .env file; .env.example is a reference template.

| Variable | Default | Purpose |
| --- | --- | --- |
| SERVER_PORT | 8080 | HTTP port |
| DATABASE_URL | jdbc:h2:file:./data/news-app-live;DB_CLOSE_ON_EXIT=FALSE | JDBC URL |
| DATABASE_USERNAME | sa | Database username |
| DATABASE_PASSWORD | empty | Database password |
| DATABASE_DRIVER | org.h2.Driver | JDBC driver |
| FRONTEND_URL | http://localhost:3000 | Frontend URL |
| PUBLIC_URL | http://localhost:3000 | Canonical public-site URL |
| CORS_ALLOWED_ORIGINS | http://localhost:3000 | Comma-separated browser origins |
| NEWS_JWT_SECRET | local development secret | JWT signing key; replace for deployment |
| NEWS_JWT_ISSUER | news-app | JWT issuer |
| ACCESS_TOKEN_MINUTES | 15 | Access-token lifetime |
| REFRESH_TOKEN_DAYS | 7 | Refresh-token lifetime |
| SECURE_COOKIES | false | Set true behind HTTPS |
| BOOTSTRAP_ADMIN | true | Create the initial administrator if no users exist |
| ADMIN_EMAIL | admin@newsapp.local | Initial administrator email |
| ADMIN_PASSWORD | empty | Initial password; generated once if empty |
| UPLOAD_DIR | ./uploads | Local image upload destination when STORAGE_PROVIDER=local |
| STORAGE_PROVIDER | local | Image storage backend: local or r2 |
| R2_ENDPOINT | empty | Account S3 API endpoint, for example https://<account-id>.r2.cloudflarestorage.com |
| R2_BUCKET | empty | R2 bucket name |
| R2_ACCESS_KEY_ID | empty | R2 token access key ID; keep private |
| R2_SECRET_ACCESS_KEY | empty | R2 token secret; keep private and never commit |
| R2_PUBLIC_BASE_URL | empty | Public bucket base URL used in image responses |

For PostgreSQL, set DATABASE_URL, DATABASE_USERNAME, DATABASE_PASSWORD, and DATABASE_DRIVER. Flyway runs migrations at startup; Hibernate validates the schema.

## Security notes

- Never commit real passwords, database credentials, or production JWT secrets.
- Use a unique, high-entropy NEWS_JWT_SECRET for each deployed environment.
- Set SECURE_COOKIES=true behind HTTPS and restrict CORS_ALLOWED_ORIGINS to trusted frontend origins.
- Persist the database and upload directory in deployments.
- Authorization is enforced by the API; hiding frontend controls is not an access-control boundary.

## Build

~~~powershell
.\mvnw.cmd test
.\mvnw.cmd package
java -jar target/news-app-back-end-0.1.0.jar
~~~

## Repository layout

~~~text
src/main/java/com/newsapp/backend/
  api/          REST controllers and request/response DTOs
  config/       Security, OpenAPI, bootstrap, and application configuration
  domain/       JPA entities and enums
  repository/   Spring Data repositories
  service/      Business logic
src/main/resources/
  db/migration/ Flyway migrations
  application.properties
~~~

For production, serve the frontend and API over HTTPS and route /api, /sitemap.xml, /robots.txt, /swagger-ui.html, and /v3/api-docs as appropriate. Disable public Swagger access if required by the deployment policy.

## Static Swagger documentation on GitHub

The complete OpenAPI 3.1 document is committed as [openapi.json](./openapi.json). GitHub can display this specification directly; it does not require the backend to be running. This file is a snapshot and should be refreshed when API routes or DTOs change.

Local Swagger UI is still available at http://localhost:8080/swagger-ui.html while the backend is running.
## Interactive Swagger UI

The repository deploys a static Swagger UI to GitHub Pages from the committed OpenAPI file. It displays the API contract without a running backend; request execution is disabled.

- Swagger UI: https://hohaiha.github.io/news-app-back-end/
- OpenAPI source: https://github.com/HoHaiHa/news-app-back-end/blob/main/openapi.json

The first deployment requires GitHub Pages to use GitHub Actions as its publishing source.
### Cloudflare R2 image storage

The upload API keeps its existing contract (`POST /api/admin/uploads/images`, multipart field `file`, response `{ "url": "..." }`). Set these variables in the backend environment to enable R2:

~~~text
STORAGE_PROVIDER=r2
R2_ENDPOINT=https://<account-id>.r2.cloudflarestorage.com
R2_BUCKET=newsora-media
R2_ACCESS_KEY_ID=<your R2 access key ID>
R2_SECRET_ACCESS_KEY=<your R2 secret access key>
R2_PUBLIC_BASE_URL=https://<your public bucket domain>
~~~

Use the bucket's S3 API endpoint and an R2 token scoped to this bucket with Object Read & Write. The S3 client uses region `auto`, path-style requests, and disables chunked encoding for R2 compatibility. The public base URL must point to a bucket domain that can serve uploaded objects. Cloudflare's `r2.dev` development URL is rate-limited; configure a custom domain for production.

For local Windows development, copy `.env.example` to `.env` (the file is ignored by Git), enter the R2 credentials there, set `STORAGE_PROVIDER=r2`, and run `.\mvnw.cmd spring-boot:run`. Spring imports this `.env` file automatically. For deployment, use the platform's secret manager instead. Do not paste secret keys into Git, issue trackers, or chat.

The one-time legacy migration is controlled by `R2_MIGRATE_LOCAL_UPLOADS=true`. On startup it uploads files from `uploads/` under their existing object keys and rewrites matching references in article cover/body/English-body fields, topic images, and media images. It writes `data/.r2-legacy-image-migration-complete` only after the migration succeeds. Keep the local files as a backup until you verify the R2 objects; the migration does not delete them. Turn the flag back off after success. In this development environment, all 3 existing PNG files were migrated and verified over HTTPS.

