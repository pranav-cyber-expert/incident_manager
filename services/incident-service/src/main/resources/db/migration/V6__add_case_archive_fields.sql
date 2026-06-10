alter table cases add column if not exists deleted_at timestamp;
alter table cases add column if not exists deleted_by varchar(255);
alter table cases add column if not exists deletion_reason varchar(2000);

create index if not exists idx_cases_deleted_at on cases(deleted_at);
