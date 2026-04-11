alter table incident_projections
    add column if not exists acknowledged_at timestamp;

alter table incident_projections
    add column if not exists resolved_at timestamp;
