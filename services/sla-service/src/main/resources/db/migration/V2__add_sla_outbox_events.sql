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

create index if not exists idx_sla_outbox_status_next_attempt on sla_outbox_events(status, next_attempt_at);
