import { MarkerType, Position, type Edge, type Node } from "@xyflow/react";

export type StatusTone = "neutral" | "success" | "warning" | "failure" | "async" | "platform";
export type DiagramLens = "all" | "sync" | "async" | "platform";
export type ExplorerPageId = "high-level" | "low-level";
export type LowLevelViewId = "incident-command" | "reporting-query" | "sla-eventing";

export type InspectorSection = {
  label: string;
  items: string[];
};

export type InspectorItem = {
  id: string;
  title: string;
  category: string;
  summary: string;
  tone?: StatusTone;
  sections: InspectorSection[];
};

export type ContextCard = {
  title: string;
  body: string;
  tone?: StatusTone;
};

export type ContextSection = {
  title: string;
  cards: ContextCard[];
};

export type ExplorerPage = {
  id: ExplorerPageId;
  label: string;
  short: string;
};

type HandleDirection = "left" | "right" | "top" | "bottom";

type ArchitectureNodePayload = {
  title: string;
  subtitle: string;
  category: string;
  inspectorId?: string;
  tone?: StatusTone;
  channels?: DiagramLens[];
  dimmed?: boolean;
};

type LayerBandPayload = {
  title: string;
  subtitle: string;
};

export type DiagramModel = {
  title: string;
  subtitle: string;
  nodes: Node[];
  edges: Edge[];
  defaultInspectorId: string;
  context: ContextSection[];
};

type EdgeRouteOptions = {
  sourceHandle?: HandleDirection;
  targetHandle?: HandleDirection;
  offset?: number;
};

export type LowLevelView = {
  id: LowLevelViewId;
  title: string;
  caption: string;
  diagram: DiagramModel;
};

export const explorerPages: ExplorerPage[] = [
  {
    id: "high-level",
    label: "HLD",
    short: "Distributed topology, ownership boundaries, and runtime dependencies."
  },
  {
    id: "low-level",
    label: "LLD",
    short: "Controller, service, repository, security, and event-driven internals."
  }
];

export const lensOptions: Array<{ id: DiagramLens; label: string }> = [
  { id: "all", label: "Full system" },
  { id: "sync", label: "Sync flow" },
  { id: "async", label: "Async flow" },
  { id: "platform", label: "Platform" }
];

export const inspectorCatalog: Record<string, InspectorItem> = {
  "hld-overview": detail(
    "hld-overview",
    "IMS distributed topology",
    "High-level architecture",
    "The platform is centered around one public edge, one command-side owner for incident truth, and separate downstream services for identity, SLA, reporting, and notifications.",
    [
      [
        "Architecture shape",
        "Client traffic enters through API Gateway. Gateway routes synchronous commands and queries to service owners. Incident-service owns write-side incident truth, while reporting-service, sla-service, and notification-service react asynchronously to Kafka events."
      ],
      [
        "Why this shape exists",
        "The design keeps the command path durable and short while letting read models and side effects evolve independently."
      ],
      [
        "Primary tradeoff",
        "You get cleaner ownership and lower synchronous coupling, but downstream views become eventually consistent and need stronger observability."
      ],
      [
        "Interview angle",
        "Describe this system as write-owner plus projection and side-effect services, not as 'many microservices because microservices are trendy'."
      ]
    ]
  ),
  "hld-client": boundary(
    "hld-client",
    "Client / operator",
    "High-level architecture",
    "Operators and external callers should only understand the public API surface, not the internal service graph.",
    [
      "Inputs are HTTP calls with JWTs and business payloads.",
      "Outputs are command acknowledgements, query responses, and indirectly observed side effects such as notifications."
    ],
    [
      "Keeping the client blind to internal topology protects internal refactors and service decomposition work.",
      "This also means the gateway becomes the contract boundary for authentication, routing, and request shaping."
    ],
    [
      "Clients may retry aggressively, so server-side idempotency and optimistic locking still matter.",
      "A front-end should not hardcode assumptions about which service stores which data."
    ]
  ),
  "hld-gateway": boundary(
    "hld-gateway",
    "API Gateway",
    "High-level architecture",
    "Gateway is the single public edge for route policy, authentication, correlation propagation, and service proxying.",
    [
      "Receives HTTP requests, validates JWTs, enforces route access, and proxies to domain services.",
      "Emits edge metrics for downstream latency, success/failure, and request volume."
    ],
    [
      "The gateway hides service topology and keeps public contracts stable as internal boundaries evolve.",
      "It is also the right place for common edge policy such as rate limiting and circuit breaking."
    ],
    [
      "If too much business logic accumulates here, the gateway becomes an overloaded pseudo-monolith.",
      "Gateway outage is edge outage, so health, rollout safety, and observability matter."
    ]
  ),
  "hld-identity": boundary(
    "hld-identity",
    "Identity service",
    "High-level architecture",
    "Identity-service owns users, teams, roles, and token issuance so access logic changes independently from incident workflow logic.",
    [
      "Serves login and reference lookup use cases.",
      "Provides assignment and authorization metadata to the rest of the platform."
    ],
    [
      "Authentication and organizational metadata evolve for different reasons than incident workflow rules.",
      "Keeping identity separate prevents auth churn from destabilizing the incident domain."
    ],
    [
      "Incident writes may depend on identity lookups, so timeout and availability behavior must be explicit.",
      "A shared user table in every service would be simpler at first and more painful later."
    ]
  ),
  "hld-incident": boundary(
    "hld-incident",
    "Incident service",
    "High-level architecture",
    "Incident-service is the command-side owner for incident truth and the source of durable event intent through the outbox pattern.",
    [
      "Owns incident create/update/assign/RCA workflow commands.",
      "Commits write-side truth and durable outbox intent in one transaction."
    ],
    [
      "The command-side owner is where business rules must live, because this is the point of correctness and mutation.",
      "Read models and notifications should not dictate the latency of incident writes."
    ],
    [
      "This service is the highest-value correctness hotspot, so modularization, tests, and transactional discipline matter most here.",
      "If the DB commits and Kafka is unavailable, the outbox is the recovery boundary."
    ]
  ),
  "hld-reporting": boundary(
    "hld-reporting",
    "Reporting service",
    "High-level architecture",
    "Reporting-service turns incident events into query-friendly projections so dashboard and summary reads stay off the write-side model.",
    [
      "Consumes incident-events and serves summary/reporting reads.",
      "Stores its own denormalized reporting view."
    ],
    [
      "Read-heavy query needs should not distort the write-side schema.",
      "Projection-based reporting keeps query concerns independent from command correctness."
    ],
    [
      "Projection freshness lags the write path slightly by design.",
      "Bad events need dead-letter visibility rather than silent consumer failure."
    ]
  ),
  "hld-sla": boundary(
    "hld-sla",
    "SLA service",
    "High-level architecture",
    "SLA-service owns severity-based policy application, deadline tracking, pause windows, breach status, and SLA-specific downstream events.",
    [
      "Consumes incident lifecycle events and policy updates.",
      "Serves incident-level SLA projections and summary views."
    ],
    [
      "Time-based business rules deserve their own subsystem because they evolve separately from CRUD behavior.",
      "This keeps deadline evaluation logic from leaking across every write path."
    ],
    [
      "Clock-sensitive logic creates pause/resume, drift, and lag complexity.",
      "Operators may temporarily see incident truth and SLA truth diverge while projections catch up."
    ]
  ),
  "hld-notification": boundary(
    "hld-notification",
    "Notification service",
    "High-level architecture",
    "Notification-service owns communication side effects and delivery records instead of letting email or webhook dependencies slow down business commits.",
    [
      "Consumes incident-events and sla-events.",
      "Creates notification records and tracks delivery success/failure."
    ],
    [
      "Communication is a side effect, not business truth.",
      "Separating delivery logic keeps unreliable integrations from corrupting the command path."
    ],
    [
      "Notification delivery often fails after business truth is already correct.",
      "That means retry strategy and delivery observability matter as much as the template itself."
    ]
  ),
  "hld-kafka": boundary(
    "hld-kafka",
    "Kafka event backbone",
    "High-level architecture",
    "Kafka is the async backbone that decouples durable command completion from projection updates and side effects.",
    [
      "Carries incident-events and sla-events across service boundaries.",
      "Allows independent consumer scaling and replay."
    ],
    [
      "It removes the need for synchronous fan-out from the command path.",
      "This enables lower coupling and operational isolation between service owners."
    ],
    [
      "Delivery is at-least-once, so duplicates and replay are normal design assumptions.",
      "Broker lag stretches eventual consistency windows and must be visible operationally."
    ]
  ),
  "hld-db": boundary(
    "hld-db",
    "Service-owned PostgreSQL stores",
    "High-level architecture",
    "Each service owns its own persistence boundary, even if all are locally backed by PostgreSQL in development.",
    [
      "Identity, incident, reporting, SLA, and notification data are stored behind service boundaries.",
      "The command side and read side do not share a single all-knowing schema."
    ],
    [
      "Database ownership is part of service ownership. Otherwise the DB becomes the real monolith.",
      "Separate storage surfaces support schema evolution aligned with each service's responsibility."
    ],
    [
      "Cross-service joins become an anti-pattern once services are truly independent.",
      "Read pressure and caching should be solved intentionally, not by leaking direct DB access."
    ]
  ),
  "hld-observability": boundary(
    "hld-observability",
    "Prometheus + Grafana",
    "High-level architecture",
    "Prometheus collects runtime signals and Grafana turns them into operational visibility for edge, command, and async health.",
    [
      "Prometheus scrapes service metrics. Grafana queries Prometheus and renders dashboards.",
      "Together they expose latency, error rate, outbox activity, and business risk signals."
    ],
    [
      "Distributed systems need evidence of lag, retries, and failure, not just logs after the fact.",
      "This stack lets the team see where asynchronous convergence is healthy or drifting."
    ],
    [
      "Dashboards without clear business signals become vanity views.",
      "Metric design quality matters as much as the monitoring tool."
    ]
  ),
  "lld-incident-overview": detail(
    "lld-incident-overview",
    "Incident command path",
    "Low-level architecture",
    "This LLD shows the synchronous write path from gateway security through controller, DTO validation, service-layer business rules, repository write, and outbox publication.",
    [
      [
        "Why this diagram matters",
        "It answers the interview question: where exactly do auth, validation, business logic, transaction boundaries, and event publication live?"
      ],
      [
        "Correct boundary",
        "Controller owns transport contract, service owns business rules, repository owns persistence, and outbox handles async publication safety."
      ],
      [
        "Failure hotspot",
        "The biggest correctness boundary is the service transaction that persists incident truth and outbox intent together."
      ]
    ]
  ),
  "lld-gateway-filter": detail(
    "lld-gateway-filter",
    "Gateway JWT filter",
    "Low-level architecture",
    "GatewayJwtAuthenticationFilter is the earliest security checkpoint. It parses tokens and determines whether the request should reach protected proxy routes.",
    [
      ["Responsibility", "Authenticate and attach caller identity before controller handling."],
      ["Why here", "Rejecting invalid callers early avoids wasting downstream capacity and keeps authorization policy centralized."],
      ["Failure behavior", "A failure here is a good failure: explicit, cheap, and non-corrupting."]
    ]
  ),
  "lld-gateway-controller": detail(
    "lld-gateway-controller",
    "Gateway incident controller",
    "Low-level architecture",
    "GatewayIncidentController exposes the public route shape and delegates downstream orchestration to GatewayProxyService rather than embedding domain rules.",
    [
      ["Responsibility", "Translate public incident endpoints into internal service proxy calls."],
      ["Why here", "Keeps edge contracts stable even if downstream service boundaries change."],
      ["Tradeoff", "Too much logic here would make the gateway a second business monolith."]
    ]
  ),
  "lld-incident-controller": detail(
    "lld-incident-controller",
    "Incident controller + DTO boundary",
    "Low-level architecture",
    "IncidentController and request DTOs are the transport boundary. They validate command shape before any business mutation runs.",
    [
      ["Responsibility", "Accept validated request contracts and map them into service calls."],
      ["Why here", "Malformed input should fail before touching business state."],
      ["Interview angle", "This is where you explain controller vs service responsibilities clearly."]
    ]
  ),
  "lld-case-service": detail(
    "lld-case-service",
    "CaseService",
    "Low-level architecture",
    "CaseService is the command-side business engine for incident creation and lifecycle mutation.",
    [
      ["Responsibility", "Apply workflow defaults, validate domain rules, coordinate assignment lookups, and drive the transaction."],
      ["Why here", "Business decisions belong close to the source-of-truth write, not in controllers or repositories."],
      ["Scaling note", "This service is the domain hotspot and the first place where internal modularization matters most."]
    ]
  ),
  "lld-identity-ref": detail(
    "lld-identity-ref",
    "IdentityReferenceService",
    "Low-level architecture",
    "Incident writes call IdentityReferenceService to resolve team and assignee references without owning identity tables locally.",
    [
      ["Responsibility", "Fetch assignment metadata from identity-service."],
      ["Tradeoff", "This preserves identity ownership but adds a synchronous dependency into the write path."],
      ["Failure behavior", "Timeout and retry policy must be explicit because assignment validation now crosses a service boundary."]
    ]
  ),
  "lld-case-repository": detail(
    "lld-case-repository",
    "CaseRepository + persistence",
    "Low-level architecture",
    "Repositories isolate ORM and query details so the service layer can remain business-focused.",
    [
      ["Responsibility", "Persist incident aggregates and query write-side records."],
      ["Why here", "Persistence details should not leak into business rule code."],
      ["Interview angle", "A good repository abstraction is a persistence boundary, not a generic pass-through."]
    ]
  ),
  "lld-outbox": detail(
    "lld-outbox",
    "OutboxEventService + publisher",
    "Low-level architecture",
    "The outbox closes the dual-write gap by storing event intent in the same transaction as the incident mutation and publishing later.",
    [
      ["Responsibility", "Persist publish intent transactionally, then emit to Kafka asynchronously."],
      ["Why here", "This prevents the DB commit and message publish from drifting apart."],
      ["Failure behavior", "If Kafka is down, the event remains retryable instead of being lost."]
    ]
  ),
  "lld-reporting-overview": detail(
    "lld-reporting-overview",
    "Reporting query and projection flow",
    "Low-level architecture",
    "Reporting-service has two equally important internals: a query path for read APIs and an async consumer path for projection maintenance.",
    [
      ["Query path", "Gateway proxies reads to ReportingController, which serves from reporting-owned projections."],
      ["Async path", "IncidentEventConsumer updates projections and uses dead-letter storage for poison messages."],
      ["Why it matters", "This is how you explain CQRS-lite separation in a concrete way."]
    ]
  ),
  "lld-reporting-controller": detail(
    "lld-reporting-controller",
    "Reporting controller",
    "Low-level architecture",
    "ReportingController exposes query endpoints over projection tables rather than hitting incident-service synchronously for every dashboard question.",
    [
      ["Responsibility", "Serve denormalized, query-friendly payloads."],
      ["Tradeoff", "Read freshness can lag the write-side owner."],
      ["Interview angle", "This is where you justify separate read models with performance and coupling arguments."]
    ]
  ),
  "lld-reporting-consumer": detail(
    "lld-reporting-consumer",
    "IncidentEventConsumer",
    "Low-level architecture",
    "The consumer is the async boundary where incident events become reporting projection work.",
    [
      ["Responsibility", "Receive Kafka events and invoke projection updates."],
      ["Failure behavior", "Malformed payloads must be captured rather than endlessly retried without visibility."],
      ["Tradeoff", "At-least-once delivery means duplicate handling is part of normal design."]
    ]
  ),
  "lld-reporting-projection": detail(
    "lld-reporting-projection",
    "ReportingProjectionService",
    "Low-level architecture",
    "ReportingProjectionService translates incident events into denormalized read models and guards against reprocessing mistakes.",
    [
      ["Responsibility", "Apply event state transitions into reporting-friendly tables."],
      ["Why here", "Projection logic changes for different reasons than command-side mutation logic."],
      ["Interview angle", "This is a clean example of eventual consistency with a deterministic consumer."]
    ]
  ),
  "lld-reporting-dlq": detail(
    "lld-reporting-dlq",
    "Reporting dead-letter repository",
    "Low-level architecture",
    "Dead-letter rows preserve failed async payloads so the team can inspect and replay rather than losing them in logs.",
    [
      ["Responsibility", "Store raw payload, error reason, and retry state."],
      ["Why here", "Logs are not an operational recovery strategy."],
      ["Interview angle", "This is production-minded event handling, not just happy-path consumption."]
    ]
  ),
  "lld-sla-overview": detail(
    "lld-sla-overview",
    "SLA evaluation and eventing",
    "Low-level architecture",
    "SLA-service converts incident events and policy definitions into time-based projections and publishes SLA-specific state changes when needed.",
    [
      ["Core value", "Deadline math, pause windows, and breach transitions are separated from generic incident mutation."],
      ["Why it matters", "Temporal business logic grows complex quickly and deserves its own boundary."],
      ["Interview angle", "This is a strong way to show how domain complexity, not just traffic, can justify service boundaries."]
    ]
  ),
  "lld-sla-consumer": detail(
    "lld-sla-consumer",
    "SLA incident event consumer",
    "Low-level architecture",
    "IncidentEventConsumer receives incident lifecycle events and invokes deterministic SLA projection logic.",
    [
      ["Responsibility", "Translate incident event stream into time-sensitive SLA work."],
      ["Failure behavior", "Consumer failure must be visible and replayable."],
      ["Tradeoff", "This service accepts eventual consistency in exchange for cleaner write-side boundaries."]
    ]
  ),
  "lld-sla-policy": detail(
    "lld-sla-policy",
    "SlaPolicyProjectionService",
    "Low-level architecture",
    "Policy projection provides the severity-based rules that drive deadline calculation and transition evaluation.",
    [
      ["Responsibility", "Supply the active SLA policy inputs used by projection logic."],
      ["Tradeoff", "Central policy improves consistency but increases configuration dependency."],
      ["Interview angle", "This is where you explain configuration-driven behavior rather than hardcoded deadline logic."]
    ]
  ),
  "lld-sla-projection": detail(
    "lld-sla-projection",
    "IncidentSlaProjectionService",
    "Low-level architecture",
    "This service computes due dates, pause windows, breach status, and status transitions for each incident projection.",
    [
      ["Responsibility", "Own deterministic SLA calculations and state transition rules."],
      ["Why here", "Time-based rules deserve one coherent home instead of scattering conditional logic across command handlers."],
      ["Scaling note", "This logic is horizontally scalable as long as ordering and idempotency are preserved."]
    ]
  ),
  "lld-sla-outbox": detail(
    "lld-sla-outbox",
    "SLA outbox and sla-events",
    "Low-level architecture",
    "SLA status changes can themselves be published safely through an outbox-backed event path.",
    [
      ["Responsibility", "Emit downstream SLA state changes without introducing direct synchronous coupling."],
      ["Tradeoff", "More moving parts, but stronger recovery guarantees."],
      ["Interview angle", "This shows that outbox is a reusable pattern, not a one-off hack in incident-service."]
    ]
  )
};

export const highLevelContext: ContextSection[] = [
  {
    title: "Primary runtime paths",
    cards: [
      {
        title: "Synchronous command path",
        body: "Client -> API Gateway -> incident-service -> incident database. This is the shortest correctness path and should stay focused on durable business mutation.",
        tone: "success"
      },
      {
        title: "Asynchronous propagation path",
        body: "incident-service outbox -> Kafka -> reporting-service / sla-service / notification-service. This keeps side effects and read models off the write latency budget.",
        tone: "async"
      },
      {
        title: "Query path",
        body: "Client -> API Gateway -> reporting-service or sla-service. Reads come from projections rather than querying the write owner directly.",
        tone: "neutral"
      }
    ]
  },
  {
    title: "Architectural consequences",
    cards: [
      {
        title: "Strong point",
        body: "Ownership is explicit: identity owns access metadata, incident owns write truth, reporting owns query projections, SLA owns deadline logic, notification owns side effects.",
        tone: "success"
      },
      {
        title: "Tradeoff",
        body: "The platform intentionally accepts eventual consistency in downstream views and pays for that with Kafka, retry handling, idempotency, and observability work.",
        tone: "warning"
      },
      {
        title: "Where to probe in interviews",
        body: "Explain why async is not used everywhere. Commands stay synchronous up to durable commit; only follow-on concerns are asynchronous.",
        tone: "neutral"
      }
    ]
  }
];

export const highLevelBaseNodes: Node[] = [
  bandNode("band-client", "Client layer", "Caller / operator", 40, 40, 180, 610),
  bandNode("band-edge", "Edge layer", "Public API surface", 245, 40, 230, 610),
  bandNode("band-services", "Domain services", "Service ownership boundaries", 500, 40, 560, 610),
  bandNode("band-data", "Data stores", "Service-owned persistence", 1090, 40, 300, 610),
  bandNode("band-events", "Event backbone", "Asynchronous propagation", 1415, 40, 235, 610),
  bandNode("band-ops", "Observability", "Metrics and dashboards", 1675, 40, 210, 610),
  architectureNode("client", "Client / Operator", "Web or API caller", "Caller", 62, 260, "hld-client", "neutral", ["sync"]),
  architectureNode("gateway", "API Gateway", "Auth, routing, proxying", "Edge", 270, 260, "hld-gateway", "success", ["sync", "platform"]),
  architectureNode("identity", "Identity Service", "Users, teams, roles, JWT", "Service", 540, 120, "hld-identity", "neutral", ["sync", "platform"]),
  architectureNode("sla", "SLA Service", "Deadline and breach logic", "Service", 800, 120, "hld-sla", "warning", ["sync", "async"]),
  architectureNode("incident", "Incident Service", "Write-side owner", "Service", 800, 270, "hld-incident", "success", ["sync", "async"]),
  architectureNode("reporting", "Reporting Service", "Projection reads", "Service", 540, 430, "hld-reporting", "neutral", ["sync", "async"]),
  architectureNode("notification", "Notification Service", "Delivery side effects", "Service", 800, 430, "hld-notification", "neutral", ["async"]),
  architectureNode("db-identity", "Identity DB", "Auth + org metadata", "Data", 1125, 120, "hld-db", "neutral", ["sync"]),
  architectureNode("db-incident", "Incident DB", "Cases + outbox", "Data", 1125, 280, "hld-db", "success", ["sync", "async"]),
  architectureNode("db-reporting", "Reporting DB", "Query projections", "Data", 1125, 440, "hld-db", "neutral", ["sync", "async"]),
  architectureNode("db-sla", "SLA DB", "Policy + SLA projections", "Data", 1125, 600, "hld-db", "warning", ["sync", "async"]),
  architectureNode("kafka", "Kafka", "incident-events / sla-events", "Event", 1455, 305, "hld-kafka", "async", ["async"]),
  architectureNode("db-notification", "Notification DB", "Delivery records", "Data", 1455, 470, "hld-db", "neutral", ["async"]),
  architectureNode("prometheus", "Prometheus", "Metrics scrape + store", "Platform", 1708, 210, "hld-observability", "platform", ["platform"]),
  architectureNode("grafana", "Grafana", "Dashboards + correlation", "Platform", 1708, 420, "hld-observability", "platform", ["platform"])
];

export const highLevelBaseEdges: Edge[] = [
  pathEdge("client", "gateway", "HTTPS", "sync", { sourceHandle: "right", targetHandle: "left" }),
  pathEdge("gateway", "identity", "login / lookup", "sync", { sourceHandle: "top", targetHandle: "left", offset: 28 }),
  pathEdge("gateway", "incident", "command API", "sync", { sourceHandle: "right", targetHandle: "left", offset: 24 }),
  pathEdge("gateway", "reporting", "reporting queries", "sync", { sourceHandle: "bottom", targetHandle: "left", offset: 26 }),
  pathEdge("gateway", "sla", "SLA queries", "sync", { sourceHandle: "top", targetHandle: "left", offset: 52 }),
  pathEdge("identity", "db-identity", "", "sync", { sourceHandle: "right", targetHandle: "left" }),
  pathEdge("incident", "db-incident", "transaction", "sync", { sourceHandle: "right", targetHandle: "left" }),
  pathEdge("reporting", "db-reporting", "", "sync", { sourceHandle: "right", targetHandle: "left" }),
  pathEdge("sla", "db-sla", "", "sync", { sourceHandle: "bottom", targetHandle: "left", offset: 30 }),
  pathEdge("incident", "kafka", "incident-events", "async", { sourceHandle: "right", targetHandle: "left", offset: 34 }),
  pathEdge("kafka", "reporting", "consume", "async", { sourceHandle: "left", targetHandle: "right", offset: 28 }),
  pathEdge("kafka", "sla", "consume", "async", { sourceHandle: "left", targetHandle: "right", offset: 48 }),
  pathEdge("kafka", "notification", "incident-events", "async", { sourceHandle: "left", targetHandle: "right", offset: 24 }),
  pathEdge("sla", "kafka", "sla-events", "async", { sourceHandle: "right", targetHandle: "left", offset: 62 }),
  pathEdge("notification", "db-notification", "", "async", { sourceHandle: "right", targetHandle: "left" }),
  pathEdge("reporting", "prometheus", "", "platform", { sourceHandle: "top", targetHandle: "left", offset: 38 }),
  pathEdge("incident", "prometheus", "", "platform", { sourceHandle: "top", targetHandle: "left", offset: 58 }),
  pathEdge("identity", "prometheus", "", "platform", { sourceHandle: "top", targetHandle: "left", offset: 78 }),
  pathEdge("sla", "prometheus", "", "platform", { sourceHandle: "top", targetHandle: "left", offset: 98 }),
  pathEdge("notification", "prometheus", "", "platform", { sourceHandle: "top", targetHandle: "left", offset: 118 }),
  pathEdge("gateway", "prometheus", "", "platform", { sourceHandle: "top", targetHandle: "left", offset: 138 }),
  pathEdge("prometheus", "grafana", "query dashboards", "platform", { sourceHandle: "bottom", targetHandle: "top", offset: 18 })
];

export const lowLevelViews: Record<LowLevelViewId, LowLevelView> = {
  "incident-command": {
    id: "incident-command",
    title: "Incident command path",
    caption: "Gateway security, controller layer, service layer, repository write, and outbox publication.",
    diagram: {
      title: "Incident write path",
      subtitle: "Exact low-level command flow from gateway authentication to outbox-backed event publication.",
      nodes: [
        bandNode("ic-band-client", "Edge caller", "Public entry point", 20, 80, 190, 520),
        bandNode("ic-band-gateway", "Gateway layer", "Security + proxy", 230, 80, 280, 520),
        bandNode("ic-band-api", "Incident API layer", "Transport boundary", 530, 80, 230, 520),
        bandNode("ic-band-domain", "Domain layer", "Business rules + orchestration", 780, 80, 280, 520),
        bandNode("ic-band-data", "Persistence + messaging", "Repositories and async intent", 1080, 80, 320, 520),
        architectureNode("ic-client", "Client / Operator", "POST /gateway/incidents", "Caller", 50, 290, "hld-client", "neutral", ["sync"]),
        architectureNode("ic-jwt", "GatewayJwtAuthenticationFilter", "Parse token + auth context", "Gateway security", 260, 140, "lld-gateway-filter", "success", ["sync"]),
        architectureNode("ic-gw-controller", "GatewayIncidentController", "Public incident routes", "Gateway controller", 260, 290, "lld-gateway-controller", "neutral", ["sync"]),
        architectureNode("ic-gw-proxy", "GatewayProxyService", "Forward to incident-service", "Gateway service", 260, 440, "lld-gateway-controller", "neutral", ["sync"]),
        architectureNode("ic-controller", "IncidentController", "Request DTO boundary", "Controller", 560, 220, "lld-incident-controller", "neutral", ["sync"]),
        architectureNode("ic-dto", "CaseRequestDTO + validation", "Transport contract", "Validation", 560, 380, "lld-incident-controller", "warning", ["sync"]),
        architectureNode("ic-service", "CaseService", "Business workflow rules", "Service", 810, 220, "lld-case-service", "success", ["sync"]),
        architectureNode("ic-identity-ref", "IdentityReferenceService", "Team / assignee lookup", "Dependency", 810, 380, "lld-identity-ref", "warning", ["sync"]),
        architectureNode("ic-repo", "CaseRepository", "Persist incident truth", "Repository", 1110, 180, "lld-case-repository", "success", ["sync"]),
        architectureNode("ic-db", "Incident DB", "Case tables", "Database", 1110, 340, "lld-case-repository", "success", ["sync"]),
        architectureNode("ic-outbox", "OutboxEventService", "Persist event intent", "Outbox", 1110, 500, "lld-outbox", "async", ["sync", "async"]),
        architectureNode("ic-publisher", "KafkaOutboxPublisher", "Publish later", "Async publisher", 1340, 250, "lld-outbox", "async", ["async"]),
        architectureNode("ic-kafka", "Kafka incident-events", "Downstream fan-out", "Event backbone", 1340, 430, "lld-outbox", "async", ["async"])
      ],
      edges: [
        pathEdge("ic-client", "ic-jwt", "JWT", "sync", { sourceHandle: "right", targetHandle: "left", offset: 36 }),
        pathEdge("ic-jwt", "ic-gw-controller", "", "sync", { sourceHandle: "bottom", targetHandle: "top", offset: 18 }),
        pathEdge("ic-gw-controller", "ic-gw-proxy", "", "sync", { sourceHandle: "bottom", targetHandle: "top", offset: 18 }),
        pathEdge("ic-gw-proxy", "ic-controller", "internal HTTP", "sync", { sourceHandle: "right", targetHandle: "left", offset: 30 }),
        pathEdge("ic-controller", "ic-dto", "validate", "sync", { sourceHandle: "bottom", targetHandle: "top", offset: 18 }),
        pathEdge("ic-dto", "ic-service", "command object", "sync", { sourceHandle: "right", targetHandle: "left", offset: 26 }),
        pathEdge("ic-service", "ic-identity-ref", "", "sync", { sourceHandle: "bottom", targetHandle: "top", offset: 18 }),
        pathEdge("ic-service", "ic-repo", "save aggregate", "sync", { sourceHandle: "right", targetHandle: "left", offset: 22 }),
        pathEdge("ic-repo", "ic-db", "transaction", "sync", { sourceHandle: "bottom", targetHandle: "top", offset: 18 }),
        pathEdge("ic-service", "ic-outbox", "store event intent", "async", { sourceHandle: "bottom", targetHandle: "left", offset: 26 }),
        pathEdge("ic-outbox", "ic-db", "", "sync", { sourceHandle: "top", targetHandle: "bottom", offset: 18 }),
        pathEdge("ic-outbox", "ic-publisher", "poll pending rows", "async", { sourceHandle: "right", targetHandle: "left", offset: 24 }),
        pathEdge("ic-publisher", "ic-kafka", "publish incident-event", "async", { sourceHandle: "bottom", targetHandle: "top", offset: 18 })
      ],
      defaultInspectorId: "lld-incident-overview",
      context: [
        {
          title: "Why this boundary works",
          cards: [
            {
              title: "Controller layer stays thin",
              body: "The controller and DTO boundary own request shape, not business mutation. That keeps transport concerns from leaking into domain logic.",
              tone: "neutral"
            },
            {
              title: "Service layer owns correctness",
              body: "CaseService is where workflow rules, defaults, and cross-boundary checks should happen because it sits closest to the transaction that matters.",
              tone: "success"
            },
            {
              title: "Outbox protects async publication",
              body: "The event is not published in the main request thread. It becomes durable first, then publishable, which avoids the dual-write trap.",
              tone: "async"
            }
          ]
        },
        {
          title: "Failure hotspots",
          cards: [
            {
              title: "Identity lookup latency",
              body: "Assignment validation is now a synchronous dependency. That means timeouts, circuit thinking, and clear fallback behavior matter.",
              tone: "warning"
            },
            {
              title: "DB commit vs Kafka availability",
              body: "This is exactly why outbox exists. The write can stay correct even when event transport is temporarily unhealthy.",
              tone: "warning"
            }
          ]
        }
      ]
    }
  },
  "reporting-query": {
    id: "reporting-query",
    title: "Reporting query + projection",
    caption: "How the reporting read path and projection maintenance path meet inside one service boundary.",
    diagram: {
      title: "Reporting read model internals",
      subtitle: "Read API path on one side, Kafka consumer and dead-letter handling on the other.",
      nodes: [
        bandNode("rq-band-edge", "Gateway edge", "Public read surface", 20, 80, 230, 560),
        bandNode("rq-band-api", "Reporting API", "Query boundary", 270, 80, 250, 560),
        bandNode("rq-band-domain", "Projection logic", "Consumer + mapping", 540, 80, 320, 560),
        bandNode("rq-band-data", "Reporting data", "Projection state + dead-letter", 880, 80, 360, 560),
        bandNode("rq-band-events", "Kafka ingress", "Async event source", 1260, 80, 220, 560),
        architectureNode("rq-gw-controller", "GatewayReportingController", "Public reporting routes", "Gateway controller", 50, 190, "lld-gateway-controller", "neutral", ["sync"]),
        architectureNode("rq-gw-proxy", "GatewayProxyService", "Forward to reporting-service", "Gateway service", 50, 360, "lld-gateway-controller", "neutral", ["sync"]),
        architectureNode("rq-controller", "ReportingController", "Summary / search endpoints", "Controller", 300, 190, "lld-reporting-controller", "neutral", ["sync"]),
        architectureNode("rq-query-service", "ReportingProjectionService", "Serve query payloads", "Application service", 570, 190, "lld-reporting-projection", "success", ["sync", "async"]),
        architectureNode("rq-consumer", "IncidentEventConsumer", "Consume incident-events", "Kafka consumer", 1285, 190, "lld-reporting-consumer", "async", ["async"]),
        architectureNode("rq-processed", "ProcessedIncidentEventRepository", "Idempotency guard", "Repository", 915, 150, "lld-reporting-projection", "warning", ["async"]),
        architectureNode("rq-projection", "IncidentProjectionRepository", "Reporting read model", "Repository", 915, 335, "lld-reporting-projection", "success", ["sync", "async"]),
        architectureNode("rq-dlq", "ReportingDeadLetterEventRepository", "Poison event storage", "Repository", 915, 520, "lld-reporting-dlq", "failure", ["async"]),
        architectureNode("rq-db", "Reporting DB", "Projection + dead-letter tables", "Database", 1165, 335, "lld-reporting-controller", "neutral", ["sync", "async"]),
        architectureNode("rq-kafka", "Kafka incident-events", "Source stream", "Event backbone", 1285, 430, "hld-kafka", "async", ["async"])
      ],
      edges: [
        pathEdge("rq-gw-controller", "rq-gw-proxy", "", "sync", { sourceHandle: "bottom", targetHandle: "top", offset: 18 }),
        pathEdge("rq-gw-proxy", "rq-controller", "internal HTTP", "sync", { sourceHandle: "right", targetHandle: "left", offset: 26 }),
        pathEdge("rq-controller", "rq-query-service", "query request", "sync", { sourceHandle: "right", targetHandle: "left", offset: 20 }),
        pathEdge("rq-query-service", "rq-projection", "", "sync", { sourceHandle: "right", targetHandle: "left", offset: 18 }),
        pathEdge("rq-projection", "rq-db", "", "sync", { sourceHandle: "right", targetHandle: "left", offset: 18 }),
        pathEdge("rq-kafka", "rq-consumer", "incident-events", "async", { sourceHandle: "top", targetHandle: "bottom", offset: 18 }),
        pathEdge("rq-consumer", "rq-query-service", "apply projection update", "async", { sourceHandle: "left", targetHandle: "right", offset: 24 }),
        pathEdge("rq-query-service", "rq-processed", "", "async", { sourceHandle: "top", targetHandle: "left", offset: 18 }),
        pathEdge("rq-query-service", "rq-projection", "upsert view", "async", { sourceHandle: "right", targetHandle: "left", offset: 46 }),
        pathEdge("rq-query-service", "rq-dlq", "persist failure", "async", { sourceHandle: "bottom", targetHandle: "left", offset: 32 }),
        pathEdge("rq-processed", "rq-db", "processed events", "async", { sourceHandle: "right", targetHandle: "top", offset: 20 }),
        pathEdge("rq-dlq", "rq-db", "dead-letter rows", "async", { sourceHandle: "right", targetHandle: "bottom", offset: 20 })
      ],
      defaultInspectorId: "lld-reporting-overview",
      context: [
        {
          title: "What this explains well",
          cards: [
            {
              title: "Read path stays query-friendly",
              body: "ReportingController serves denormalized views optimized for dashboard questions. It does not ask incident-service to join command-side tables on every read.",
              tone: "success"
            },
            {
              title: "Consumer path stays recoverable",
              body: "Projection failure is not just a log event. Bad payloads become explicit dead-letter records that can be inspected and retried.",
              tone: "warning"
            }
          ]
        },
        {
          title: "Interview-ready tradeoffs",
          cards: [
            {
              title: "Projection freshness",
              body: "The read model is intentionally a little stale after writes. That is the price paid for cleaner query performance and lower command-path coupling.",
              tone: "warning"
            },
            {
              title: "Idempotent consumer design",
              body: "Processed-event tracking keeps at-least-once delivery from corrupting the read model during replay or duplicate delivery.",
              tone: "async"
            }
          ]
        }
      ]
    }
  },
  "sla-eventing": {
    id: "sla-eventing",
    title: "SLA evaluation + eventing",
    caption: "How incident events become SLA projections and, when needed, SLA status-change events.",
    diagram: {
      title: "SLA service internals",
      subtitle: "Time-based business logic, policy projections, incident-level SLA projections, and downstream sla-events.",
      nodes: [
        bandNode("se-band-api", "SLA API", "Read and policy surface", 20, 80, 240, 540),
        bandNode("se-band-consumer", "Consumer layer", "Async ingress", 280, 80, 240, 540),
        bandNode("se-band-domain", "SLA domain layer", "Time-based rules", 540, 80, 360, 540),
        bandNode("se-band-data", "Persistence", "Projection + outbox state", 920, 80, 300, 540),
        bandNode("se-band-event", "Event backbone", "Upstream and downstream topics", 1240, 80, 230, 540),
        architectureNode("se-controller", "SlaController", "Summary + policy endpoints", "Controller", 50, 220, "lld-sla-overview", "neutral", ["sync"]),
        architectureNode("se-consumer", "IncidentEventConsumer", "Consume incident-events", "Kafka consumer", 310, 220, "lld-sla-consumer", "async", ["async"]),
        architectureNode("se-policy", "SlaPolicyProjectionService", "Resolve severity policy", "Policy service", 570, 140, "lld-sla-policy", "warning", ["sync", "async"]),
        architectureNode("se-projection", "IncidentSlaProjectionService", "Compute dueAt + status", "Projection service", 570, 320, "lld-sla-projection", "success", ["sync", "async"]),
        architectureNode("se-outbox", "SlaOutboxEventService", "Persist SLA event intent", "Outbox service", 570, 500, "lld-sla-outbox", "async", ["async"]),
        architectureNode("se-policy-repo", "SlaPolicyProjectionRepository", "Active policy data", "Repository", 950, 140, "lld-sla-policy", "warning", ["sync", "async"]),
        architectureNode("se-incident-repo", "IncidentSlaProjectionRepository", "Incident SLA state", "Repository", 950, 320, "lld-sla-projection", "success", ["sync", "async"]),
        architectureNode("se-outbox-repo", "SlaOutboxEventRepository", "Pending sla-events", "Repository", 950, 500, "lld-sla-outbox", "async", ["async"]),
        architectureNode("se-db", "SLA DB", "Policy, projections, outbox", "Database", 1100, 320, "hld-db", "neutral", ["sync", "async"]),
        architectureNode("se-incident-kafka", "Kafka incident-events", "Upstream stream", "Event backbone", 1270, 210, "hld-kafka", "async", ["async"]),
        architectureNode("se-sla-kafka", "Kafka sla-events", "Downstream stream", "Event backbone", 1270, 430, "hld-kafka", "async", ["async"])
      ],
      edges: [
        pathEdge("se-controller", "se-policy", "policy queries", "sync", { sourceHandle: "right", targetHandle: "left", offset: 18 }),
        pathEdge("se-controller", "se-projection", "", "sync", { sourceHandle: "right", targetHandle: "left", offset: 40 }),
        pathEdge("se-incident-kafka", "se-consumer", "incident-events", "async", { sourceHandle: "left", targetHandle: "right", offset: 24 }),
        pathEdge("se-consumer", "se-policy", "policy inputs", "async", { sourceHandle: "right", targetHandle: "left", offset: 24 }),
        pathEdge("se-consumer", "se-projection", "project SLA state", "async", { sourceHandle: "right", targetHandle: "left", offset: 48 }),
        pathEdge("se-policy", "se-policy-repo", "", "sync", { sourceHandle: "right", targetHandle: "left", offset: 18 }),
        pathEdge("se-projection", "se-incident-repo", "upsert projection", "async", { sourceHandle: "right", targetHandle: "left", offset: 18 }),
        pathEdge("se-policy-repo", "se-db", "", "sync", { sourceHandle: "bottom", targetHandle: "top", offset: 18 }),
        pathEdge("se-incident-repo", "se-db", "", "async", { sourceHandle: "right", targetHandle: "left", offset: 18 }),
        pathEdge("se-projection", "se-outbox", "status changed", "async", { sourceHandle: "bottom", targetHandle: "top", offset: 18 }),
        pathEdge("se-outbox", "se-outbox-repo", "persist event intent", "async", { sourceHandle: "right", targetHandle: "left", offset: 18 }),
        pathEdge("se-outbox-repo", "se-db", "", "async", { sourceHandle: "right", targetHandle: "bottom", offset: 18 }),
        pathEdge("se-outbox", "se-sla-kafka", "publish sla-events", "async", { sourceHandle: "right", targetHandle: "left", offset: 28 })
      ],
      defaultInspectorId: "lld-sla-overview",
      context: [
        {
          title: "Why SLA deserves its own boundary",
          cards: [
            {
              title: "Temporal logic is real domain logic",
              body: "Due dates, pause windows, breach transitions, and severity policy are not UI decoration. They are independent business rules with their own failure modes.",
              tone: "success"
            },
            {
              title: "Policy and projection are separated intentionally",
              body: "Policy data changes less frequently than incident events. Keeping that input boundary clear makes SLA behavior easier to reason about and test.",
              tone: "neutral"
            }
          ]
        },
        {
          title: "What to call out in reviews or interviews",
          cards: [
            {
              title: "Event-driven but deterministic",
              body: "SLA-service should be explainable as a deterministic projection service over incident events plus policy input, not as a black box of timers.",
              tone: "async"
            },
            {
              title: "Operational risk",
              body: "If this service lags, incident truth remains correct while SLA truth drifts. That is exactly why lag and breach metrics matter.",
              tone: "warning"
            }
          ]
        }
      ]
    }
  }
};

export function buildHighLevelDiagram(lens: DiagramLens): DiagramModel {
  const activeChannels = lens === "all" ? ["sync", "async", "platform"] : [lens];

  const nodes = highLevelBaseNodes.map((node) => {
    if (node.type !== "architecture") {
      return node;
    }

    const channels = ((node.data as ArchitectureNodePayload).channels ?? ["sync"]) as DiagramLens[];
    const dimmed = lens !== "all" && !channels.some((channel) => activeChannels.includes(channel));

    return {
      ...node,
      data: {
        ...(node.data as ArchitectureNodePayload),
        dimmed
      }
    };
  });

  const edges = highLevelBaseEdges.map((edge) => {
    const channel = String(edge.data?.channel ?? "sync") as DiagramLens;
    const dimmed = lens !== "all" && !activeChannels.includes(channel);
    const color = palette(channel);

    return {
      ...edge,
      animated: !dimmed && channel === "async",
      style: {
        ...(edge.style ?? {}),
        stroke: color,
        strokeOpacity: dimmed ? 0.22 : 1,
        strokeWidth: dimmed ? 1.5 : channel === "async" ? 3 : 2.6
      },
      labelStyle: {
        ...(edge.labelStyle ?? {}),
        fill: dimmed ? "#3f3f46" : "#09090b"
      },
      labelBgStyle: {
        ...(edge.labelBgStyle ?? {}),
        fill: dimmed ? "rgba(244, 244, 245, 0.92)" : "rgba(255, 255, 255, 0.98)",
        stroke: dimmed ? "#374151" : color,
        strokeWidth: 1
      }
    };
  });

  return {
    title: "High-level architecture",
    subtitle: "Service ownership, persistence boundaries, event transport, and monitoring across the distributed platform.",
    nodes,
    edges,
    defaultInspectorId: "hld-overview",
    context: highLevelContext
  };
}

export function buildLowLevelDiagram(viewId: LowLevelViewId): LowLevelView {
  return lowLevelViews[viewId];
}

function detail(
  id: string,
  title: string,
  category: string,
  summary: string,
  rows: [string, string][]
): InspectorItem {
  return {
    id,
    title,
    category,
    summary,
    sections: rows.map(([label, body]) => ({ label, items: [body] }))
  };
}

function boundary(
  id: string,
  title: string,
  category: string,
  summary: string,
  responsibility: string[],
  why: string[],
  risks: string[]
): InspectorItem {
  return {
    id,
    title,
    category,
    summary,
    sections: [
      { label: "Responsibility and I/O", items: responsibility },
      { label: "Why this boundary exists", items: why },
      { label: "Failure, scaling, and tradeoffs", items: risks }
    ]
  };
}

function bandNode(id: string, title: string, subtitle: string, x: number, y: number, width: number, height: number): Node {
  return {
    id,
    type: "layerBand",
    position: { x, y },
    selectable: false,
    draggable: false,
    data: { title, subtitle } satisfies LayerBandPayload,
    style: { width, height }
  };
}

function architectureNode(
  id: string,
  title: string,
  subtitle: string,
  category: string,
  x: number,
  y: number,
  inspectorId: string,
  tone: StatusTone,
  channels: DiagramLens[]
): Node {
  return {
    id,
    type: "architecture",
    position: { x, y },
    sourcePosition: Position.Right,
    targetPosition: Position.Left,
    data: {
      title,
      subtitle,
      category,
      inspectorId,
      tone,
      channels,
      dimmed: false
    } satisfies ArchitectureNodePayload
  };
}

function pathEdge(
  source: string,
  target: string,
  label: string,
  channel: Exclude<DiagramLens, "all">,
  options: EdgeRouteOptions = {}
): Edge {
  const color = palette(channel);
  const sourceHandle = options.sourceHandle ? `${options.sourceHandle}-source` : undefined;
  const targetHandle = options.targetHandle ? `${options.targetHandle}-target` : undefined;
  const trimmedLabel = label.trim();

  return {
    id: `${source}-${target}-${label}`,
    source,
    target,
    sourceHandle,
    targetHandle,
    label: trimmedLabel || undefined,
    type: "smoothstep",
    animated: channel === "async",
    markerEnd: {
      type: MarkerType.ArrowClosed,
      width: 18,
      height: 18,
      color
    },
    pathOptions: {
      offset: options.offset ?? 24,
      borderRadius: 18
    },
    style: {
      stroke: color,
      strokeWidth: channel === "async" ? 3 : 2.6
    },
    labelStyle: trimmedLabel
      ? {
          fill: "#09090b",
          fontSize: 10,
          fontWeight: 600
        }
      : undefined,
    labelBgStyle: trimmedLabel
      ? {
          fill: "rgba(255, 255, 255, 0.94)",
          stroke: "rgba(24, 24, 27, 0.28)",
          strokeWidth: 0.8
        }
      : undefined,
    data: {
      channel
    }
  };
}

function palette(channel: Exclude<DiagramLens, "all">): string {
  switch (channel) {
    case "sync":
      return "#09090b";
    case "async":
      return "#09090b";
    case "platform":
      return "#09090b";
    default:
      return "#09090b";
  }
}
