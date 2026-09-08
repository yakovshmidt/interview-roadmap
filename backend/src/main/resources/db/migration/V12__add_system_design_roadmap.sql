insert into track (key, title, availability, position)
values ('system-design', 'System Design', 'ACTIVE', 2);

with section_catalog (key, title, description, position) as (
  values
    ('design-foundations', 'Design Foundations', 'Learn a repeatable process for turning an open-ended prompt into clear requirements, estimates, interfaces, and data.', 1),
    ('client-to-server', 'From Client to Server', 'Follow a request across the network and through the components that route it to a healthy service.', 2),
    ('data-storage', 'Data Storage', 'Choose and model storage around access patterns, correctness, and operational constraints.', 3),
    ('scaling-data', 'Scaling Data', 'Distribute growing datasets while reasoning about consistency, ownership, and failure.', 4),
    ('caching-and-content-delivery', 'Caching and Content Delivery', 'Reduce latency and origin load while keeping cached data sufficiently fresh.', 5),
    ('asynchronous-processing', 'Asynchronous Processing', 'Decouple work with jobs, queues, publication, and streams while preserving delivery correctness.', 6),
    ('distributed-system-patterns', 'Distributed System Patterns', 'Coordinate independent services and data changes without assuming a single transaction.', 7),
    ('reliability-and-resilience', 'Reliability and Resilience', 'Design predictable failure handling, recovery, and regional continuity.', 8),
    ('observability-and-security', 'Observability and Security', 'Make production behaviour measurable, affordable, and safe to operate.', 9),
    ('design-exercises', 'Design Exercises', 'Apply the complete process to representative systems with different bottlenecks and trade-offs.', 10)
)
insert into topic (
  track_id, parent_topic_id, key, title, description, availability, position, kind,
  resource_path, resource_sha256
)
select
  track.id,
  null,
  section.key,
  section.title,
  section.description,
  'ACTIVE',
  section.position,
  'SECTION',
  null,
  null
from section_catalog section
join track on track.key = 'system-design';

with planned_topic (parent_key, key, title, description, position) as (
  values
    ('design-foundations', 'system-design-interview-process', 'System Design Interview Process', 'Turn an ambiguous design prompt into an explicit sequence of decisions and trade-offs.', 1),
    ('design-foundations', 'functional-requirements', 'Functional Requirements', 'Identify the user-visible capabilities the system must provide.', 2),
    ('design-foundations', 'non-functional-requirements', 'Non-Functional Requirements', 'Define scale, latency, availability, durability, consistency, and other quality targets.', 3),
    ('design-foundations', 'back-of-the-envelope-estimation', 'Back-of-the-Envelope Estimation', 'Estimate traffic, storage, bandwidth, memory, and compute before selecting components.', 4),
    ('design-foundations', 'api-design', 'API Design', 'Design stable interfaces around the system workflows and failure model.', 5),
    ('design-foundations', 'data-modeling', 'Data Modeling', 'Translate access patterns and relationships into a practical logical data model.', 6),

    ('client-to-server', 'dns', 'Domain Name System (DNS)', 'Resolve service names and understand caching, routing, and failure at the DNS layer.', 1),
    ('client-to-server', 'network-protocols', 'TCP, UDP and HTTP', 'Choose transport and application protocols by their delivery and connection semantics.', 2),
    ('client-to-server', 'persistent-connections-and-websockets', 'Persistent Connections and WebSockets', 'Support low-latency bidirectional communication and reason about connection state.', 3),
    ('client-to-server', 'forward-and-reverse-proxies', 'Forward and Reverse Proxies', 'Place intermediaries between clients and services for routing, policy, and isolation.', 4),
    ('client-to-server', 'api-gateway', 'API Gateway', 'Centralize edge routing and cross-cutting request policy without moving domain logic to the edge.', 5),
    ('client-to-server', 'load-balancing', 'Load Balancing', 'Distribute requests across healthy instances using appropriate balancing strategies.', 6),
    ('client-to-server', 'service-discovery', 'Service Discovery', 'Locate changing service instances without hard-coded network addresses.', 7),

    ('data-storage', 'relational-databases', 'Relational Databases', 'Use relational structure, constraints, and transactions where correctness and joins matter.', 1),
    ('data-storage', 'nosql-databases', 'NoSQL Databases', 'Evaluate document, key-value, wide-column, and graph models against concrete access patterns.', 2),
    ('data-storage', 'indexes-and-query-patterns', 'Indexes and Query Patterns', 'Design indexes around reads and writes instead of treating them as a universal optimization.', 3),
    ('data-storage', 'transactions-and-isolation-levels', 'Transactions and Isolation Levels', 'Reason about atomicity, concurrency anomalies, and the guarantees a workflow requires.', 4),
    ('data-storage', 'object-and-blob-storage', 'Object and Blob Storage', 'Store large immutable objects separately from transactional metadata.', 5),
    ('data-storage', 'choosing-the-right-storage', 'Choosing the Right Storage', 'Select storage from requirements rather than popularity or habit.', 6),

    ('scaling-data', 'database-replication', 'Database Replication', 'Copy data for read scale and resilience while managing lag and failover.', 1),
    ('scaling-data', 'partitioning-and-sharding', 'Partitioning and Sharding', 'Split ownership of growing data and queries across independent partitions.', 2),
    ('scaling-data', 'consistency-models', 'Consistency Models', 'Choose what readers may observe when replicas and services change at different times.', 3),
    ('scaling-data', 'cap-theorem', 'CAP Theorem', 'Use the partition trade-off precisely without reducing system design to a slogan.', 4),
    ('scaling-data', 'consistent-hashing', 'Consistent Hashing', 'Redistribute keyed ownership with limited movement as nodes change.', 5),
    ('scaling-data', 'distributed-id-generation', 'Distributed ID Generation', 'Generate unique identifiers across writers while preserving the ordering properties the system needs.', 6),

    ('caching-and-content-delivery', 'caching-fundamentals', 'Caching Fundamentals', 'Use locality and reuse to reduce expensive repeated work.', 1),
    ('caching-and-content-delivery', 'cache-strategies', 'Cache Strategies', 'Choose cache-aside, read-through, write-through, or write-behind by consistency and write needs.', 2),
    ('caching-and-content-delivery', 'cache-invalidation', 'Cache Invalidation', 'Keep cached representations acceptably fresh under updates and failures.', 3),
    ('caching-and-content-delivery', 'distributed-caches', 'Distributed Caches', 'Scale cache capacity and availability beyond one process.', 4),
    ('caching-and-content-delivery', 'content-delivery-networks', 'Content Delivery Networks', 'Serve cacheable content near users while controlling origin access and invalidation.', 5),

    ('asynchronous-processing', 'background-jobs', 'Background Jobs', 'Move slow or deferrable work out of synchronous request paths.', 1),
    ('asynchronous-processing', 'message-queues', 'Message Queues', 'Buffer work and separate producers from consumers under uneven load.', 2),
    ('asynchronous-processing', 'publish-subscribe', 'Publish–Subscribe', 'Fan events out to independent consumers without coupling producers to each recipient.', 3),
    ('asynchronous-processing', 'event-streaming', 'Event Streaming', 'Retain ordered event logs for replay, state derivation, and independent consumption.', 4),
    ('asynchronous-processing', 'delivery-guarantees', 'Delivery Guarantees', 'Reason about loss, duplication, ordering, acknowledgement, and retry behaviour.', 5),
    ('asynchronous-processing', 'idempotency', 'Idempotency', 'Make retries safe by ensuring repeated operations produce one intended effect.', 6),

    ('distributed-system-patterns', 'distributed-coordination', 'Distributed Coordination', 'Coordinate ownership and shared decisions when participants fail independently.', 1),
    ('distributed-system-patterns', 'leader-election', 'Leader Election', 'Select one active coordinator while handling leases, failure, and split-brain risk.', 2),
    ('distributed-system-patterns', 'distributed-locks', 'Distributed Locks', 'Protect scarce cross-process operations while accounting for expiry and fencing.', 3),
    ('distributed-system-patterns', 'transactional-outbox', 'Transactional Outbox', 'Publish reliable events from a local database transaction without dual writes.', 4),
    ('distributed-system-patterns', 'saga-pattern', 'Saga Pattern', 'Coordinate multi-service workflows through explicit steps and compensating actions.', 5),
    ('distributed-system-patterns', 'rate-limiting', 'Rate Limiting', 'Protect capacity and enforce fair usage with bounded request admission.', 6),

    ('reliability-and-resilience', 'timeouts', 'Timeouts', 'Bound waiting time so unavailable dependencies cannot consume resources indefinitely.', 1),
    ('reliability-and-resilience', 'retries-and-exponential-backoff', 'Retries and Exponential Backoff', 'Retry transient failures without amplifying overload.', 2),
    ('reliability-and-resilience', 'circuit-breakers', 'Circuit Breakers', 'Stop repeated calls to an unhealthy dependency and probe for recovery safely.', 3),
    ('reliability-and-resilience', 'fault-isolation', 'Fault Isolation', 'Limit the blast radius with pools, bulkheads, and dependency boundaries.', 4),
    ('reliability-and-resilience', 'health-checks-and-failover', 'Health Checks and Failover', 'Detect unhealthy instances and move traffic without creating false recovery signals.', 5),
    ('reliability-and-resilience', 'disaster-recovery', 'Disaster Recovery', 'Define backup, restore, recovery-point, and recovery-time objectives.', 6),
    ('reliability-and-resilience', 'multi-region-systems', 'Multi-Region Systems', 'Distribute service across regions while handling latency, data ownership, and failover.', 7),

    ('observability-and-security', 'metrics-logs-and-traces', 'Metrics, Logs and Traces', 'Combine complementary telemetry to explain system behaviour.', 1),
    ('observability-and-security', 'monitoring-and-alerting', 'Monitoring and Alerting', 'Detect actionable failures without overwhelming operators with noise.', 2),
    ('observability-and-security', 'sli-slo-and-sla', 'SLI, SLO and SLA', 'Translate reliability goals into measurable indicators, objectives, and promises.', 3),
    ('observability-and-security', 'capacity-planning-and-cost', 'Capacity Planning and Cost', 'Plan headroom and cost using measured demand and explicit growth assumptions.', 4),
    ('observability-and-security', 'authentication-and-authorization', 'Authentication and Authorization', 'Verify identity and enforce least-privilege access at appropriate boundaries.', 5),
    ('observability-and-security', 'encryption-and-secrets', 'Encryption and Secrets', 'Protect data in transit and at rest while managing credentials safely.', 6),
    ('observability-and-security', 'abuse-prevention', 'Abuse Prevention', 'Design limits and detection for misuse, automation, fraud, and resource exhaustion.', 7),

    ('design-exercises', 'design-url-shortener', 'Design a URL Shortener', 'Apply identifiers, redirects, storage, caching, and traffic estimation.', 1),
    ('design-exercises', 'design-rate-limiter', 'Design a Rate Limiter', 'Apply admission algorithms, distributed state, and failure policy.', 2),
    ('design-exercises', 'design-notification-system', 'Design a Notification System', 'Apply preferences, queues, retries, providers, and delivery tracking.', 3),
    ('design-exercises', 'design-chat-application', 'Design a Chat Application', 'Apply persistent connections, ordering, presence, fan-out, and message storage.', 4),
    ('design-exercises', 'design-news-feed', 'Design a News Feed', 'Apply fan-out, ranking, caching, and high-volume read paths.', 5),
    ('design-exercises', 'design-file-storage-system', 'Design a File Storage System', 'Apply object storage, metadata, uploads, replication, and sharing.', 6),
    ('design-exercises', 'design-search-and-autocomplete', 'Design Search and Autocomplete', 'Apply indexing, ranking, prefix lookup, freshness, and query serving.', 7),
    ('design-exercises', 'design-video-streaming-platform', 'Design a Video Streaming Platform', 'Apply upload processing, encoding, metadata, CDN delivery, and playback scale.', 8)
)
insert into topic (
  track_id, parent_topic_id, key, title, description, availability, position, kind,
  resource_path, resource_sha256
)
select
  track.id,
  parent.id,
  planned.key,
  planned.title,
  planned.description,
  'COMING_SOON',
  planned.position,
  'MATERIAL',
  null,
  null
from planned_topic planned
join track on track.key = 'system-design'
join topic parent on parent.track_id = track.id and parent.key = planned.parent_key;
