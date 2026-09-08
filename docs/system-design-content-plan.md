# System Design Content Plan

## Goal

System Design is a separate preparation track. It teaches one repeatable path from clarifying an
open-ended problem to operating a secure, resilient distributed system. The order follows learning
dependencies rather than grouping unrelated infrastructure terms.

The track is visible to administrators and to learners with a System Design grant. Every material
below starts as a disabled `Coming soon` item. Adding a reviewed resource bundle is only the content
prerequisite for publishing a topic. Keep the catalogue row `COMING_SOON` until a later frontend
slice also adds System Design reader routing and navigation; only then promote it to `ACTIVE` in a
forward migration.

## Learning path

```text
System Design
├── 1. Design Foundations
│   ├── System Design Interview Process
│   ├── Functional Requirements
│   ├── Non-Functional Requirements
│   ├── Back-of-the-Envelope Estimation
│   ├── API Design
│   └── Data Modeling
├── 2. From Client to Server
│   ├── Domain Name System (DNS)
│   ├── TCP, UDP and HTTP
│   ├── Persistent Connections and WebSockets
│   ├── Forward and Reverse Proxies
│   ├── API Gateway
│   ├── Load Balancing
│   └── Service Discovery
├── 3. Data Storage
│   ├── Relational Databases
│   ├── NoSQL Databases
│   ├── Indexes and Query Patterns
│   ├── Transactions and Isolation Levels
│   ├── Object and Blob Storage
│   └── Choosing the Right Storage
├── 4. Scaling Data
│   ├── Database Replication
│   ├── Partitioning and Sharding
│   ├── Consistency Models
│   ├── CAP Theorem
│   ├── Consistent Hashing
│   └── Distributed ID Generation
├── 5. Caching and Content Delivery
│   ├── Caching Fundamentals
│   ├── Cache Strategies
│   ├── Cache Invalidation
│   ├── Distributed Caches
│   └── Content Delivery Networks
├── 6. Asynchronous Processing
│   ├── Background Jobs
│   ├── Message Queues
│   ├── Publish–Subscribe
│   ├── Event Streaming
│   ├── Delivery Guarantees
│   └── Idempotency
├── 7. Distributed System Patterns
│   ├── Distributed Coordination
│   ├── Leader Election
│   ├── Distributed Locks
│   ├── Transactional Outbox
│   ├── Saga Pattern
│   └── Rate Limiting
├── 8. Reliability and Resilience
│   ├── Timeouts
│   ├── Retries and Exponential Backoff
│   ├── Circuit Breakers
│   ├── Fault Isolation
│   ├── Health Checks and Failover
│   ├── Disaster Recovery
│   └── Multi-Region Systems
├── 9. Observability and Security
│   ├── Metrics, Logs and Traces
│   ├── Monitoring and Alerting
│   ├── SLI, SLO and SLA
│   ├── Capacity Planning and Cost
│   ├── Authentication and Authorization
│   ├── Encryption and Secrets
│   └── Abuse Prevention
└── 10. Design Exercises
    ├── Design a URL Shortener
    ├── Design a Rate Limiter
    ├── Design a Notification System
    ├── Design a Chat Application
    ├── Design a News Feed
    ├── Design a File Storage System
    ├── Design Search and Autocomplete
    └── Design a Video Streaming Platform
```

## Authoring rules

- Write topics in the displayed order unless a later dependency review changes the plan.
- Explain general system-design decisions first; use PostgreSQL, Redis, Kafka, Kubernetes, AWS, or
  other products only as concrete examples inside the relevant topic.
- Do not add a miscellaneous section. Reliability, operations, and security are part of the main
  learning path.
- Keep design exercises last so they integrate concepts already introduced earlier.
- Use `curriculum-authoring.md` for the resource-bundle, checksum, and forward-migration mechanics.
  Its current frontend registry examples are Algorithms-specific, so a later System Design reader
  slice must add routing, registry, and navigation support before any System Design topic is promoted
  to `ACTIVE`.

## Explicit non-goals

- No reader content, reader routing, copied private material, quizzes, or practice answers in this
  slice.
- No individualized topic order, weekly schedule, releases, or per-topic grants.
- No separate infrastructure-product catalogue.
- No change to Algorithms or to track-level access rules.
