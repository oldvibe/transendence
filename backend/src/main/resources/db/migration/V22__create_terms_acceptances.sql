create table terms_acceptances (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references users (id) on delete cascade,
    terms_version varchar(50) not null,
    accepted_at timestamptz not null,
    ip_address varchar(45),
    constraint uq_terms_acceptances_user_version unique (user_id, terms_version)
);

create index idx_terms_acceptances_user_id on terms_acceptances (user_id);
