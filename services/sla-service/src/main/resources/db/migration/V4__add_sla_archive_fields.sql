alter table incident_sla_projections add column if not exists deleted_at timestamp;
alter table incident_sla_projections add column if not exists deleted_by varchar(255);
alter table incident_sla_projections add column if not exists deletion_reason varchar(2000);

create index if not exists idx_incident_sla_projections_deleted_at on incident_sla_projections(deleted_at);
