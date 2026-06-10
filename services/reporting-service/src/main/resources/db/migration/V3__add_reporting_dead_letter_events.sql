create table if not exists reporting_dead_letter_events (
    id bigserial primary key,
    payload text not null,
    error_message varchar(1000) not null,
    retry_count integer not null,
    resolved boolean not null,
    failed_at timestamp not null,
    last_retried_at timestamp
);

create index if not exists idx_reporting_dead_letter_failed_at on reporting_dead_letter_events(failed_at desc);
