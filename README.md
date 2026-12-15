# Therapist Matching

Therapist matching that shows its reasoning. It filters on hard requirements first, then ranks whoever is left with a score that breaks down into points a person can check.

![The page showing matches with a score breakdown](docs/screenshot.png)

All providers in the demo are fictional. This is an engineering project, not clinical advice, and its weights have not been clinically validated.

## At a glance

| | |
|---|---|
| **Problem** | Matching services rarely say why they suggested someone, so nobody can check or challenge it |
| **Approach** | Hard requirements first, then a fixed score where every point has a stated reason |
| **Built with** | Java 21, Spring Boot, Postgres, Flyway, React, TypeScript, Docker |
| **Checks** | Unit and API tests, a real Postgres in CI, and the full container started and called |

## How matching works

1. **Filter.** A provider is left out if they are not accepting clients, not licensed in the client's state, treat none of the stated concerns, share no language or session format, have no session-length gap in common, or are unaffordable. Every failed requirement is counted, so an empty result can be explained.
2. **Rank.** Concerns are worth 60 points, preferred approach 25 and schedule 15. If the client states no preference on a factor, it is dropped and the others are rescaled.

Each match lists the points it earned and why:

<img src="docs/score.png" width="680" alt="One match: 40 of 60 points for concerns, 13 of 25 for approach, 15 of 15 for schedule">

When nobody fits, it says what ruled people out, so the client knows what to relax:

<img src="docs/no-match.png" width="680" alt="No one fits, with a count for each reason">

| Decision | Reason |
|---|---|
| Fixed rules, no language model | The same input always gives the same result, and each point can be traced |
| Filter before scoring | A strong match on one factor cannot hide a missed requirement |
| Client answers are not stored or logged by the application | They are sensitive, and matching does not need to keep them |
| Provider changes need an admin key | Writes are refused until a key is configured |

## Run the demo

Requires Java 21 or later and Node.js 24. No database is needed.

```bash
cd backend
./mvnw spring-boot:run -Dspring-boot.run.profiles=demo
```

In a second terminal:

```bash
cd frontend
npm ci
npm run dev
```

Open http://localhost:5173.

Or run the page and the API together in one container, at http://localhost:8080:

```bash
docker build -t therapist-matching .
docker run --rm -p 8080:8080 -e SPRING_PROFILES_ACTIVE=demo therapist-matching
```

`render.yaml` deploys that same image to Render's free plan.

## Run with Postgres

Leave out the demo profile and set these variables. Flyway creates the tables on startup.

| Variable | Default |
|---|---|
| `DATABASE_URL` | `jdbc:postgresql://localhost:5432/therapist_matching` |
| `DATABASE_USER` | `therapist_matching` |
| `DATABASE_PASSWORD` | empty |
| `ADMIN_KEY` | empty, which refuses all provider changes |

| Endpoint | Purpose |
|---|---|
| `POST /v1/matches` | Rank providers for a set of needs |
| `PUT /v1/providers/{id}` | Create or replace a provider; needs `X-Admin-Key` |
| `GET /actuator/health` | Service status |

## Where things are

| Path | What it does |
|---|---|
| [`backend/src/main/java/dev/therapistmatching/domain/`](backend/src/main/java/dev/therapistmatching/domain/) | The filter and the score, with no framework code |
| [`backend/src/main/java/dev/therapistmatching/api/`](backend/src/main/java/dev/therapistmatching/api/) | The HTTP endpoints |
| [`backend/src/main/java/dev/therapistmatching/store/`](backend/src/main/java/dev/therapistmatching/store/) | Providers from Postgres, or made-up ones for the demo |
| [`backend/src/main/resources/db/migration/`](backend/src/main/resources/db/migration/) | The tables |
| [`frontend/src/`](frontend/src/) | The page |

## Test

```bash
cd backend && ./mvnw verify
cd frontend && npm test && npm run build
```

The storage test runs against a real Postgres container and is skipped when Docker is not available.

## Known limits

- All providers are loaded for each request. A large directory would need filtering in SQL.
- Availability is weekly and in one time zone. There is no booking.
- Concerns and approaches match on exact terms, with no synonyms.
