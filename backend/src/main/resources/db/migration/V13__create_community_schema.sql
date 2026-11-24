-- Phase 4 fan channels and persistent discussions.
create table community_channels (
 id uuid primary key default gen_random_uuid(), name varchar(80) not null, description varchar(500), city_id uuid references cities(id) on delete cascade,
 created_by uuid not null references users(id), created_at timestamptz not null, updated_at timestamptz,
 constraint uq_community_channel_name_city unique(name,city_id));
create table community_members (
 channel_id uuid not null references community_channels(id) on delete cascade, user_id uuid not null references users(id) on delete cascade,
 created_at timestamptz not null, primary key(channel_id,user_id));
create table discussions (
 id uuid primary key default gen_random_uuid(), channel_id uuid not null references community_channels(id) on delete cascade,
 author_id uuid not null references users(id) on delete cascade, title varchar(160) not null, body text not null,
 created_at timestamptz not null, updated_at timestamptz);
create index idx_discussions_channel_created on discussions(channel_id,created_at desc);
create table discussion_replies (
 id uuid primary key default gen_random_uuid(), discussion_id uuid not null references discussions(id) on delete cascade,
 author_id uuid not null references users(id) on delete cascade, body text not null, created_at timestamptz not null, updated_at timestamptz);
create index idx_discussion_replies_discussion_created on discussion_replies(discussion_id,created_at);
