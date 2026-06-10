alter table sla_policies add column if not exists acknowledgement_target_minutes integer;

update sla_policies
set acknowledgement_target_minutes = case severity
    when 'CRITICAL' then 15
    when 'HIGH' then 30
    when 'MEDIUM' then 120
    when 'LOW' then 480
    else 120
end
where acknowledgement_target_minutes is null;

alter table sla_policies alter column acknowledgement_target_minutes set not null;

alter table cases add column if not exists ack_sla_due_at timestamp;
alter table cases add column if not exists ack_sla_status varchar(255);

update cases
set ack_sla_due_at = created_at + (
    case severity
        when 'CRITICAL' then interval '15 minutes'
        when 'HIGH' then interval '30 minutes'
        when 'MEDIUM' then interval '120 minutes'
        when 'LOW' then interval '480 minutes'
        else interval '120 minutes'
    end
)
where ack_sla_due_at is null
  and created_at is not null;

update cases
set ack_sla_due_at = current_timestamp + interval '120 minutes'
where ack_sla_due_at is null;

update cases
set ack_sla_status = case
    when acknowledged_at is not null and acknowledged_at <= ack_sla_due_at then 'MET'
    when acknowledged_at is not null and acknowledged_at > ack_sla_due_at then 'BREACHED'
    when acknowledged_at is null and current_timestamp > ack_sla_due_at then 'BREACHED'
    else 'ON_TRACK'
end
where ack_sla_status is null;

alter table cases alter column ack_sla_due_at set not null;
alter table cases alter column ack_sla_status set not null;

create index if not exists idx_cases_ack_sla_status on cases(ack_sla_status);
