alter table cases add column if not exists impact varchar(255);
alter table cases add column if not exists urgency varchar(255);
alter table cases add column if not exists priority varchar(255);

update cases
set impact = 'MEDIUM'
where impact is null;

update cases
set urgency = 'MEDIUM'
where urgency is null;

update cases
set priority = 'P3'
where priority is null;

alter table cases alter column impact set not null;
alter table cases alter column urgency set not null;
alter table cases alter column priority set not null;
