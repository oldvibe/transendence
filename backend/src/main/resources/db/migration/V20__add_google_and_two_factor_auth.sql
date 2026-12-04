alter table users
    add column google_id varchar(255),
    add column two_factor_enabled boolean not null default false,
    add column two_factor_secret text,
    add column two_factor_failed_attempts integer not null default 0,
    add column two_factor_locked_until timestamptz;

create unique index uq_users_google_id on users (google_id) where google_id is not null;

create table user_2fa_recovery_codes (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references users (id) on delete cascade,
    code_hash varchar(64) not null,
    constraint uq_user_2fa_recovery_code unique (user_id, code_hash)
);

create index idx_user_2fa_recovery_codes_user_id on user_2fa_recovery_codes (user_id);
