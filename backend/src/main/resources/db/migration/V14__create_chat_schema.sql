-- Phase 4 persisted chat messages, tied to community channel membership.
create table chat_messages (
 id uuid primary key default gen_random_uuid(), channel_id uuid not null references community_channels(id) on delete cascade,
 author_id uuid not null references users(id) on delete cascade, body text not null, created_at timestamptz not null, updated_at timestamptz);
create index idx_chat_messages_channel_created on chat_messages(channel_id,created_at);
