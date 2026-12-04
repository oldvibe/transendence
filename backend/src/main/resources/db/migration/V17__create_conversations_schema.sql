-- Chat conversations and their membership. A conversation owns a set of
-- participants; only those users may read from or post to the thread.
create table conversations (
    id uuid primary key default gen_random_uuid(),
    type text not null default 'GROUP',
    title varchar(120),
    created_by uuid not null references users (id) on delete cascade,
    created_at timestamptz not null,
    updated_at timestamptz,
    constraint ck_conversations_type check (type in ('DIRECT', 'GROUP'))
);

create index idx_conversations_created_by on conversations (created_by);

create table conversation_participants (
    id uuid primary key default gen_random_uuid(),
    conversation_id uuid not null references conversations (id) on delete cascade,
    user_id uuid not null references users (id) on delete cascade,
    created_at timestamptz not null,
    updated_at timestamptz,
    constraint uq_conversation_participants_conversation_user unique (conversation_id, user_id)
);

-- The unique constraint above already serves conversation_id lookups.
create index idx_conversation_participants_user on conversation_participants (user_id);
