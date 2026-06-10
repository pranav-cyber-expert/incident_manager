create table if not exists roles (
    id bigserial primary key,
    name varchar(255) not null unique,
    description varchar(255)
);

create table if not exists users (
    id bigserial primary key,
    username varchar(255) not null,
    email varchar(255) not null unique,
    password varchar(255) not null,
    role_id bigint not null references roles(id)
);

create table if not exists teams (
    id bigserial primary key,
    name varchar(255)
);
