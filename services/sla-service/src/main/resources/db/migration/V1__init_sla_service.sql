create table if not exists incident_sla_projections (
    case_id bigint primary key,
    title varchar(255),
    severity varchar(255) not null,
    status varchar(255) not null,
    computed_status varchar(255) not null,
    sla_target_minutes integer,
    sla_due_at timestamp,
    sla_paused_at timestamp,
    total_paused_minutes bigint,
    sla_pause_reason varchar(255),
    assignment_group_name varchar(255),
    assignee_id bigint,
    assignee_email varchar(255),
    created_at timestamp,
    closed_at timestamp,
    last_event_at timestamp,
    last_event_type varchar(255)
);

create table if not exists processed_incident_events (
    id bigserial primary key,
    case_id bigint not null,
    event_type varchar(255) not null,
    event_key varchar(300) not null unique,
    occurred_at timestamp not null,
    processed_at timestamp not null
);

create table if not exists sla_policy_projections (
    id bigserial primary key,
    severity varchar(255) not null unique,
    target_minutes integer not null,
    warning_threshold_percent integer not null,
    active boolean not null,
    description varchar(255)
);

create table if not exists sla_outbox_events (
    id bigserial primary key,
    case_id bigint not null,
    event_type varchar(255) not null,
    payload text not null,
    status varchar(255) not null,
    retry_count integer not null,
    created_at timestamp not null,
    next_attempt_at timestamp not null,
    published_at timestamp,
    last_error text,
    version bigint
);

create index if not exists idx_incident_sla_computed_status on incident_sla_projections(computed_status);
create index if not exists idx_incident_sla_severity on incident_sla_projections(severity);
create index if not exists idx_processed_sla_case_id on processed_incident_events(case_id);
create index if not exists idx_sla_outbox_status_next_attempt on sla_outbox_events(status, next_attempt_at);
