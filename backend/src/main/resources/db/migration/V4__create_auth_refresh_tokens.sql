create table auth_refresh_tokens (
    token_id uuid primary key,
    user_id uuid not null references users (id) on delete cascade,
    expires_at timestamptz not null,
    revoked_at timestamptz
);

create index idx_auth_refresh_tokens_user_id on auth_refresh_tokens (user_id);
create index idx_auth_refresh_tokens_expires_at on auth_refresh_tokens (expires_at);