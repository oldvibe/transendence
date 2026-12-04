-- One shared global conversation every authenticated user can read from and
-- post to. It has no owner and no participant rows: access is granted by
-- authentication alone (see ChatService), unlike DIRECT/GROUP threads which
-- are scoped to conversation_participants. created_by therefore becomes
-- nullable for this singleton row only.
alter table conversations
    drop constraint ck_conversations_type;

alter table conversations
    add constraint ck_conversations_type
    check (type in ('DIRECT', 'GROUP', 'GLOBAL'));

alter table conversations
    alter column created_by drop not null;

-- Guarantees at most one GLOBAL conversation, so every client resolves the
-- same thread regardless of which user started the conversation.
create unique index uq_conversations_global
    on conversations (type)
    where type = 'GLOBAL';

-- Seed the singleton so a fresh deployment has its global chat ready before
-- the first request. Fixed id keeps clients and operators able to reference it.
insert into conversations (id, type, title, created_by, created_at, updated_at)
values (
    '00000000-0000-4000-8000-000000000001',
    'GLOBAL',
    'Global chat',
    null,
    now(),
    now()
)
on conflict do nothing;
