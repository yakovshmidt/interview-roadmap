# User Roadmap API

The roadmap is a directed acyclic graph (DAG). Its nodes are the active tracks available to one
user. Its edges describe recommended order only; they do not unlock content or replace track
grants.

The backend creates this default for each account:

```text
Algorithms → System Design → Behavioral ─┐
                           └→ CV ─────────┴→ Job Search
```

Missing grants hide their nodes and connected edges. An empty edge list leaves all granted tracks
independent. Parallelism needs no flag: two successors of the same node are parallel. Convergence
is expressed by two edges pointing to the same successor.

## Read a user's graph as an administrator

```bash
curl --cookie "SESSION=<session>" \
  http://127.0.0.1:5173/api/v1/admin/users/<user-id>/roadmap
```

The signed-in learner can read the accessible portion of the same graph:

```bash
curl --cookie "SESSION=<session>" \
  http://127.0.0.1:5173/api/v1/learn/roadmap
```

## Replace a user's graph

First fetch the CSRF token using the same administrator session. Use the returned `headerName` and
`token` in the `PUT` request.

```bash
curl --cookie "SESSION=<session>" \
  http://127.0.0.1:5173/api/v1/auth/csrf
```

```bash
curl --request PUT \
  --cookie "SESSION=<session>" \
  --header "Content-Type: application/json" \
  --header "X-CSRF-TOKEN: <token>" \
  --data '{
    "edges": [
      {"fromTrackKey": "algorithms", "toTrackKey": "system-design"},
      {"fromTrackKey": "system-design", "toTrackKey": "behavioral"},
      {"fromTrackKey": "system-design", "toTrackKey": "cv"},
      {"fromTrackKey": "behavioral", "toTrackKey": "job-search"},
      {"fromTrackKey": "cv", "toTrackKey": "job-search"}
    ]
  }' \
  http://127.0.0.1:5173/api/v1/admin/users/<user-id>/roadmap
```

Every referenced track must already be granted to the target user. Administrators may reference any
active track for their own graph because they have catalogue-wide access. Invalid input returns a
stable problem code such as `INVALID_ROADMAP`, `ROADMAP_TRACK_NOT_ACCESSIBLE`, or `ROADMAP_CYCLE`.
