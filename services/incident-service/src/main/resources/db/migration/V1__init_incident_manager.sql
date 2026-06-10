create table if not exists roles (
    id bigserial primary key,
    name varchar(255) not null unique,
    description varchar(255)
);

create table if not exists users (
    id bigserial primary key,
    username varchar(255) not null,
    email varchar(255) not null unique,
    password varchar(255) not null,
    role_id bigint not null references roles(id)
);

create table if not exists teams (
    id bigserial primary key,
    name varchar(255)
);

create table if not exists cases (
    id bigserial primary key,
    version bigint,
    title varchar(255),
    description varchar(255),
    status varchar(255),
    severity varchar(255),
    created_at timestamp,
    acknowledged_at timestamp,
    resolved_at timestamp,
    closed_at timestamp,
    sla_paused_at timestamp,
    total_paused_minutes bigint,
    sla_pause_reason varchar(255),
    major_incident boolean,
    major_incident_declared_at timestamp,
    sla_target_minutes integer,
    sla_due_at timestamp,
    sla_status varchar(255),
    assignment_group_id bigint references teams(id),
    assignee_id bigint references users(id)
);

create table if not exists sla_policies (
    id bigserial primary key,
    version bigint,
    severity varchar(255) not null unique,
    target_minutes integer not null,
    warning_threshold_percent integer not null,
    active boolean not null,
    description varchar(255)
);

create table if not exists case_audit_logs (
    id bigserial primary key,
    case_id bigint not null references cases(id),
    action varchar(255) not null,
    changed_by varchar(255) not null,
    changed_at timestamp not null,
    details varchar(2000)
);

create table if not exists case_comments (
    id bigserial primary key,
    case_id bigint not null references cases(id),
    type varchar(255) not null,
    message varchar(4000) not null,
    created_by varchar(255) not null,
    created_at timestamp not null
);

create table if not exists case_rca (
    id bigserial primary key,
    version bigint,
    case_id bigint not null unique references cases(id),
    status varchar(255) not null,
    interim_summary varchar(4000),
    final_summary varchar(4000),
    owner varchar(255),
    interim_updated_at timestamp,
    final_updated_at timestamp
);

create table if not exists notification_events (
    id bigserial primary key,
    case_id bigint not null references cases(id),
    event_type varchar(255) not null,
    channel varchar(255) not null,
    status varchar(255) not null,
    recipient varchar(255) not null,
    message varchar(2000) not null,
    created_at timestamp not null,
    processed_at timestamp
);

create table if not exists escalation_rules (
    id bigserial primary key,
    version bigint,
    severity varchar(255) not null,
    trigger_type varchar(255) not null,
    recipient varchar(255) not null,
    active boolean not null,
    description varchar(255)
);

create table if not exists escalation_executions (
    id bigserial primary key,
    case_id bigint not null references cases(id),
    rule_id bigint not null references escalation_rules(id),
    executed_at timestamp not null
);

create table if not exists approval_requests (
    id bigserial primary key,
    version bigint,
    case_id bigint not null references cases(id),
    approval_type varchar(255) not null,
    status varchar(255) not null,
    requested_by varchar(255) not null,
    reviewed_by varchar(255),
    reason varchar(2000) not null,
    decision_note varchar(2000),
    created_at timestamp not null,
    reviewed_at timestamp
);

create table if not exists outbox_events (
    id bigserial primary key,
    version bigint,
    aggregate_type varchar(255) not null,
    aggregate_id bigint not null,
    event_type varchar(255) not null,
    payload varchar(4000) not null,
    status varchar(255) not null,
    created_at timestamp not null,
    published_at timestamp,
    next_attempt_at timestamp,
    retry_count integer,
    last_error varchar(2000)
);

create index if not exists idx_cases_status on cases(status);
create index if not exists idx_cases_sla_status on cases(sla_status);
create index if not exists idx_outbox_status_next_attempt on outbox_events(status, next_attempt_at);
