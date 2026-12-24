# Melodia

A secure music streaming REST API built with Spring Boot 3.5, Spring Data JPA,
Spring Security and PostgreSQL. Artists publish albums, albums contain songs
with uploaded audio files, and users like songs, follow artists and build
playlists. All data is exchanged as JSON; Swagger UI documents every endpoint.

## Run

1. Create the database: `CREATE DATABASE melodia;`
   (If you ran the midterm version before, drop and recreate it: the users
   table now has password and role columns.)
2. Set your PostgreSQL password in `src/main/resources/application.properties`
   (default: `postgres` / `postgres`).
3. Run `MelodiaApplication` and open **http://localhost:8080**, which redirects
   to Swagger UI.

On first start, Hibernate creates the tables and demo data is inserted
(7 artists, 11 songs, 4 users, 2 playlists). Uploaded files are saved in
`uploads/`. Tests (`mvn test`) run on an in-memory H2 database.

### Demo accounts

| Username | Password | Role |
|---|---|---|
| `admin` | `admin123` | ADMIN |
| `nino_k` | `password123` | USER |
| `giorgi.m` | `password123` | USER |
| `demo` | `password123` | USER |

In Swagger UI, click **Authorize** and enter a username and password. New
accounts can be created with `POST /api/auth/register`.

## Security

| Requests | Access |
|---|---|
| Swagger UI, `/v3/api-docs`, `POST /api/auth/register` | public |
| `GET` on songs, artists, albums, genres, playlists, images | public |
| `/api/profile/**`, `POST /api/songs/{id}/play` | any logged-in user |
| Changing a playlist | its owner or an ADMIN (checked in `PlaylistService`) |
| Changing songs, artists, albums, genres; `/api/users/**` | ADMIN |

- **`SecurityConfig`** replaces Spring Boot's default setup: HTTP Basic
  authentication, stateless (no session, no login form), CSRF disabled
  because no session cookie is used.
- **`DatabaseUserDetailsService`** implements `UserDetailsService` and loads
  users from the `app_users` table.
- Passwords are hashed with **`BCryptPasswordEncoder`**; only the hash is
  stored (`password_hash`) and it is never returned by the API.
- Logout: with stateless HTTP Basic there is no server session to end; the
  client simply stops sending the credentials.

## Error handling

`ApiExceptionHandler` (`@RestControllerAdvice`) turns every exception into
the same JSON format:

```json
{ "timestamp": "...", "status": 404, "error": "Not Found",
  "message": "Song with id 999 was not found", "path": "/api/songs/999",
  "fieldErrors": {} }
```

Handled cases include 400 (validation, with `fieldErrors`; bad JSON; bad
parameters), 403, 404 (unknown id or URL), 405, 409 (duplicates), 413, 415
and 500. Login failures happen inside Spring Security's filters, before any
controller runs, so `RestAuthenticationEntryPoint` (401) and
`RestAccessDeniedHandler` (403) write the same JSON format.

## Swagger / OpenAPI

springdoc-openapi generates the documentation from the controllers.

- Swagger UI: http://localhost:8080/swagger-ui.html
- OpenAPI JSON: http://localhost:8080/v3/api-docs

`OpenApiConfig` registers HTTP Basic as the security scheme, so protected
endpoints can be tried after clicking **Authorize**. Controllers use `@Tag`
and `@Operation`; public endpoints are marked with `@SecurityRequirements`.

## Data model

| Entity | Relationships |
|---|---|
| Artist | `@OneToMany` albums |
| Album | `@ManyToOne` artist, `@OneToMany` songs |
| Song | `@ManyToOne` album, `@ManyToMany` genres |
| Genre | linked to songs through `song_genres` |
| User | `@OneToMany` playlists, `@ManyToMany` liked songs and followed artists; `role` (USER/ADMIN) |
| Playlist | `@ManyToOne` owner, `@ManyToMany` songs |

## Midterm requirements

| Requirement | Where |
|---|---|
| Layered packages | `controller`, `service`, `repository`, `entity`, `dto`, `config`, `security`, `exception` |
| Constructor injection | all beans, no field `@Autowired` |
| Method-name queries | e.g. `findByGenresNameIgnoreCaseAndDurationSecondsLessThanEqual`, `findByUsernameIgnoreCase` |
| `@Query` | `SongRepository.search`, `incrementPlayCount`, `findMostLiked`, `findRecommendedForUser`; native: `GenreRepository.countSongsPerGenre` |
| `@Transactional` | every service method that changes data |
| Validation | `dto/*Request` classes + `@Valid` in controllers |
| File upload | `POST /api/songs` (multipart), artist photos, album covers; stored in `uploads/`, file name saved in the database |
| Pagination & sorting | e.g. `GET /api/songs?page=0&size=5&sort=playCount,desc` |

## Endpoints

| Area | Base URL |
|---|---|
| Registration | `POST /api/auth/register` |
| Own profile, likes, follows, recommendations, playlists | `/api/profile` |
| Songs (search, upload, stream, play count, charts) | `/api/songs` |
| Artists, albums, genres | `/api/artists`, `/api/albums`, `/api/genres` |
| Playlists | `/api/playlists` |
| User management (ADMIN) | `/api/users` |

All endpoints are listed in Swagger UI and in the Postman collection
`postman/Melodia.postman_collection.json` (Basic auth set on the collection;
change the `username`/`password` variables to switch users).

## Music credits

The demo songs are 30-second segments of royalty-free tracks from
[Pixabay](https://pixabay.com), used under the
[Pixabay Content License](https://pixabay.com/service/license-summary/):
tracks by Brotheration_Records, Elijah_K, Kond1, JuliusH, AlexGuz, OiBeats
and Tunetank. Album groupings and dates are demo values. Cover images were
generated for this project.
