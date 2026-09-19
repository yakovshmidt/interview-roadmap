# Backend Architecture

## Runtime shape

The backend is one Java and Spring Boot modular monolith with one PostgreSQL database. It owns
authentication, account status, roles, track grants, curriculum availability, and ordering. React
never connects to PostgreSQL and never decides whether protected content is accessible.

Redis, Kafka, microservices, Kubernetes, subscription billing, and scheduled releases are absent.

## Feature packages

```text
com.interviewroadmap
├── identity/                  Google/local login, users, roles, track grants, admin audit
├── catalog/                   tracks, topics, current resource bundles
├── progress/                  learner checkpoint completion
├── roadmap/                   per-user track DAG configuration
└── shared/                    deliberately small cross-cutting infrastructure
```

Each feature may contain only the layers it needs:

```text
controller/                    routes and transport conversion
config/                        explicit application-bean composition
service/                       use cases, transactions, business rules
  mapper/                      reusable service mappings
  validator/                   reusable business validation
repository/                    Spring Data repositories or real storage adapters
model/
  entity/                      JPA entities and resource-backed domain entities
  request/                     endpoint input DTOs
  response/                    endpoint output DTOs
```

Dependencies point from controllers to services and from services to feature-owned repositories.
JPA entities never cross an HTTP boundary. Separate ports exist only for a real alternate source,
such as classpath curriculum resources.

## Persistence

- Flyway SQL is the schema source of truth.
- Spring Data JPA is the database access mechanism.
- Hibernate validates mappings and never creates or alters the schema.
- The pre-baseline migration set may be rewritten with owner approval and replayed from an empty,
  disposable PostgreSQL database.
- Database primary keys and unique constraints reject duplicate relationships.
- Mutating services own `@Transactional` boundaries.
- `app_user.version` provides optimistic locking for concurrent account-state changes.
- `user_roadmap.version` serializes full DAG replacements with optimistic compare-and-swap.
- `roadmap_template.version` protects administrator template replacement and deletion.
- H2 is not used in tests.

The current catalogue is intentionally small:

```text
track ──< topic
  ^
  └──< track_grant >── app_user

app_user ──< topic_checkpoint_completion >── topic
app_user ─── user_roadmap ──< user_roadmap_edge >── track
roadmap_template ──< roadmap_template_track >── track
                 └─< roadmap_template_edge >──── track
```

Material topics reference one current classpath manifest through `topic.resource_path`. Section
topics organize child topics and have no content resource. There is no topic-version, release,
assignment, or scheduled-availability persistence.

## Authentication and authorization

The application uses Google OpenID Connect and local credentials through Spring Security:

- Google tokens remain server-side.
- The browser receives an opaque `HttpOnly`, `Secure`, `SameSite=Lax` session cookie.
- Spring Session JDBC stores sessions in PostgreSQL.
- State-changing requests require CSRF protection.
- Local Vite and production Caddy proxy OAuth and API paths through one browser origin.
- Initial administrators come from an environment allowlist; no administrator password is stored
  in source code.
- Local passwords are salted and PBKDF2-hashed. Passwords and hashes never enter session principals,
  API responses, or logs.
- Local emails are normalized but not ownership-verified, so they cannot bootstrap administrators
  or auto-link or reserve an existing Google identity.
- Anonymous CSRF bootstrap is cookie-backed and does not allocate a JDBC session. Public auth
  endpoints have global, per-client, and keyed-identifier rate limits, a bounded limiter-key store,
  and a small concurrency budget for password work. The edge proxy must replace untrusted forwarded
  address headers.

Account status, role, and track access remain separate:

```text
Account status:  ACTIVE | SUSPENDED
Role:            USER | ADMIN
Track grant:     access to active topics and the coming-soon outline in one track
```

An active user without a grant can use the public application but cannot read a curriculum track.
Every protected endpoint checks a grant or the `ADMIN` role on the backend. Unauthorized catalogue
content returns `404` so hidden content metadata is not disclosed. Administrators retain content
access to all active tracks; the track-list and progress endpoints omit only explicit exclusions
from that administrator's personal roadmap.

## Content rules

- Use `track` and `topic` consistently in Java, SQL, APIs, and documentation.
- Track and topic keys are stable URL identifiers.
- Track positions are global; topic positions order siblings under the same parent.
- `SECTION` topics organize the tree. `ACTIVE` `MATERIAL` topics are readable and own content
  resources; `COMING_SOON` materials may omit resources.
- `ACTIVE`, `COMING_SOON`, and `ARCHIVED` express availability.
- A track grant exposes active topics and disabled coming-soon metadata in that track; archived
  topics remain hidden.
- The current topic bundle may contain an article, ordered problems, ordered resources, and an
  optional quiz.
- Updating the reviewed resource bundle updates content for every learner with the track.
- Git review and history provide editorial audit and rollback.

## Errors

API errors use `application/problem+json` with a stable application code. Every HTTP response has
an `X-Request-ID`; server error and Google-login logs include the same value. Validation errors
return `400`, authentication failures `401`, authorization failures `403` or content-hiding `404`,
and expected state conflicts `409`.

## Observability

- Spring Actuator records `http.server.requests` count, total time, maximum latency, status,
  outcome, method, exception, and normalized URI tags.
- Only active administrators can read Actuator discovery and metrics. The production reverse proxy
  must not route `/actuator` from the public internet when it is added.
- HTTP `5xx` responses produce one structured error event without request bodies, query strings,
  cookies, headers, or exception messages. Unhandled exceptions stop at this boundary and return a
  generic `application/problem+json` response so the servlet container does not log unsafe details.
- Google sign-in success and failure produce named events with the request ID, account status or
  safe OAuth error code, and exception type. Email addresses, Google subjects, authorization codes,
  and tokens are never logged.
- Production writes ECS JSON to stdout. Container logging remains the initial log transport.
- Metrics are diagnostic and reset with the application process. Historical charts and alerts
  require a later metrics backend.

## Testing strategy

### Unit tests

- Account state transitions
- Track-grant validation
- Track and topic ordering
- Curriculum resource validation

### PostgreSQL integration tests

- Clean Flyway replay
- Hibernate schema validation
- Spring Data mappings
- Unique and check constraints
- Repeated grant behavior

### Security tests

Test protected catalogue endpoints as:

- visitor;
- active user without a grant;
- active user with a different grant;
- active user with the required grant;
- suspended or revoked learner;
- administrator according to the explicit administrator policy.

### Contract tests

- HTTP response shapes and Problem Details
- Backend filtering of ungranted tracks and topics
- End-to-end happy paths with mocked OIDC, never a real Google account in CI

## Explicit non-goals

- Content versions or immutable publication snapshots
- Weekly or monthly releases
- Per-user topic selection and ordering
- Scheduled unlocks
- Quiz-attempt history, scores, and progress snapshots
- Payments and subscriptions
- JWT in browser storage
- Multiple backend services
