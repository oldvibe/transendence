-- Phase 4: personal, owner-scoped itinerary planning.
create table trips (
    id uuid primary key default gen_random_uuid(),
    owner_id uuid not null references users(id) on delete cascade,
    city_id uuid not null references cities(id),
    title varchar(120) not null,
    start_date date not null,
    end_date date not null,
    created_at timestamptz not null,
    updated_at timestamptz,
    constraint ck_trips_dates check (end_date >= start_date)
);
create index idx_trips_owner on trips(owner_id);
create index idx_trips_owner_city on trips(owner_id, city_id);

create table trip_items (
    id uuid primary key default gen_random_uuid(),
    trip_id uuid not null references trips(id) on delete cascade,
    item_type text not null check (item_type in ('MATCH', 'HOTEL', 'RESTAURANT', 'PLACE', 'NOTE')),
    ref_id uuid,
    item_date date not null,
    item_time time,
    position integer not null,
    note text,
    created_at timestamptz not null,
    updated_at timestamptz,
    constraint ck_trip_items_reference check ((item_type = 'NOTE' and ref_id is null) or (item_type <> 'NOTE' and ref_id is not null)),
    constraint ck_trip_items_position check (position >= 0)
);
create index idx_trip_items_trip_date_position on trip_items(trip_id, item_date, position);
