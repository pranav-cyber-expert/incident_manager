create table if not exists inbound_incident_events (
    id bigserial primary key,
    case_id bigint not null,
    schema_version varchar(255) not null,
    producer varchar(255) not null,
    event_type varchar(255) not null,
    event_key varchar(300) not null unique,
    payload varchar(4000) not null,
    occurred_at timestamp not null,
    received_at timestamp not null
);

create table if not exists notification_records (
    id bigserial primary key,
    case_id bigint not null,
    schema_version varchar(255) not null,
    producer varchar(255) not null,
    event_type varchar(255) not null,
    channel varchar(255) not null,
    delivery_status varchar(255) not null,
    recipient varchar(255) not null,
    message varchar(2000) not null,
    created_at timestamp not null,
    next_attempt_at timestamp,
    last_attempt_at timestamp,
    delivered_at timestamp,
    retry_count integer,
    last_error varchar(2000)
);

create index if not exists idx_notification_records_status_next_attempt
    on notification_records(delivery_status, next_attempt_at);
create index if not exists idx_notification_records_case_id
    on notification_records(case_id);
