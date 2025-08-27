create table if not exists users (
    id bigserial primary key,
    username varchar(100) not null unique,
    password varchar(200) not null,
    roles varchar(200) not null default 'ROLE_USER',
    created_at timestamp not null default now()
    ALTER TABLE user_profiles ADD COLUMN IF NOT EXISTS email varchar(255);
);