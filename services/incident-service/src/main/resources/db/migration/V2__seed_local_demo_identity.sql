insert into roles (name, description)
values
    ('ADMIN', 'System administrator'),
    ('MANAGER', 'Incident manager'),
    ('ENGINEER', 'Incident resolver'),
    ('SERVICE_DESK', 'Service desk analyst')
on conflict (name) do nothing;

insert into teams (name)
select 'Service Desk'
where not exists (select 1 from teams where name = 'Service Desk');

insert into teams (name)
select 'Platform Engineering'
where not exists (select 1 from teams where name = 'Platform Engineering');

insert into teams (name)
select 'Major Incident Management'
where not exists (select 1 from teams where name = 'Major Incident Management');

insert into users (username, email, password, role_id)
select 'Admin User', 'admin@ims.local', '$2a$10$5yOelhbCZkAcd34VlKo4j.4ipqwpBntGLDxqCs582fPS2g0MivLlq', r.id
from roles r
where r.name = 'ADMIN'
on conflict (email) do nothing;

insert into users (username, email, password, role_id)
select 'Incident Manager', 'manager@ims.local', '$2a$10$92Hv98e1MPJP1Mm8O7i9muay5Q5L.ECKvhSWO/waIJM7i6gVHZmSq', r.id
from roles r
where r.name = 'MANAGER'
on conflict (email) do nothing;

insert into users (username, email, password, role_id)
select 'Platform Engineer', 'engineer@ims.local', '$2a$10$92Hv98e1MPJP1Mm8O7i9muay5Q5L.ECKvhSWO/waIJM7i6gVHZmSq', r.id
from roles r
where r.name = 'ENGINEER'
on conflict (email) do nothing;

insert into users (username, email, password, role_id)
select 'Service Desk Analyst', 'service.desk@ims.local', '$2a$10$92Hv98e1MPJP1Mm8O7i9muay5Q5L.ECKvhSWO/waIJM7i6gVHZmSq', r.id
from roles r
where r.name = 'SERVICE_DESK'
on conflict (email) do nothing;
