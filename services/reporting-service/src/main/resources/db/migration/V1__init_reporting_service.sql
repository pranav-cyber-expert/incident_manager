create table if not exists incident_projections (
    case_id bigint primary key,
    title varchar(255),
    severity varchar(255),
    status varchar(255),
    sla_status varchar(255),
    major_incident boolean not null,
    assignment_group_id bigint,
    assignment_group_name varchar(255),
    assignee_id bigint,
    assignee_email varchar(255),
    created_at timestamp,
    acknowledged_at timestamp,
    resolved_at timestamp,
    closed_at timestamp,
    last_schema_version varchar(255),
    last_producer varchar(255),
    last_event_type varchar(255),
    last_event_at timestamp
);

create table if not exists processed_incident_events (
    id bigserial primary key,
    case_id bigint not null,
    event_type varchar(255) not null,
    event_key varchar(300) not null unique,
    occurred_at timestamp not null,
    processed_at timestamp not null
);

create index if not exists idx_incident_projection_status on incident_projections(status);
create index if not exists idx_incident_projection_severity on incident_projections(severity);
create index if not exists idx_incident_projection_sla_status on incident_projections(sla_status);
create index if not exists idx_processed_reporting_case_id on processed_incident_events(case_id);
