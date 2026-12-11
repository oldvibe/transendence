-- Friendships between two users. A row is directed (requester → addressee) so
-- incoming friend requests can be queried per recipient, while an accepted
-- friendship applies to both users.
create table friends (
    id uuid primary key default gen_random_uuid(),
    requester_id uuid not null references users (id) on delete cascade,
    addressee_id uuid not null references users (id) on delete cascade,
    status text not null default 'PENDING',
    created_at timestamptz not null,
    updated_at timestamptz,
    constraint ck_friends_status check (status in ('PENDING', 'ACCEPTED')),
    constraint ck_friends_distinct_users check (requester_id <> addressee_id)
);

-- A pair of users has at most one friendship row, whichever user sent the
-- request first.
create unique index uq_friends_pair
    on friends (least(requester_id, addressee_id), greatest(requester_id, addressee_id));

create index idx_friends_requester on friends (requester_id);
create index idx_friends_addressee on friends (addressee_id);
