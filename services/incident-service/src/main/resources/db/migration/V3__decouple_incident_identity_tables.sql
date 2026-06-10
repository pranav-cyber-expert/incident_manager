alter table cases add column if not exists assignment_group_name varchar(255);
alter table cases add column if not exists assignee_email varchar(255);

update cases c
set assignment_group_name = t.name
from teams t
where c.assignment_group_id = t.id
  and c.assignment_group_name is null;

update cases c
set assignee_email = u.email
from users u
where c.assignee_id = u.id
  and c.assignee_email is null;

alter table cases drop constraint if exists cases_assignment_group_id_fkey;
alter table cases drop constraint if exists cases_assignee_id_fkey;

drop table if exists users cascade;
drop table if exists teams cascade;
drop table if exists roles cascade;
