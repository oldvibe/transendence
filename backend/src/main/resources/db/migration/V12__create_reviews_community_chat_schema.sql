-- Phase 4 reviews. Polymorphic targets are validated in the service layer.
create table reviews (
 id uuid primary key default gen_random_uuid(), owner_id uuid not null references users(id) on delete cascade,
 target_type text not null check (target_type in ('CITY','MATCH','HOTEL','RESTAURANT','TRANSPORT','PLACE')),
 target_id uuid not null, overall_rating numeric(2,1) not null check (overall_rating between 1 and 5),
 location_rating numeric(2,1) check (location_rating between 1 and 5), value_rating numeric(2,1) check (value_rating between 1 and 5),
 transport_rating numeric(2,1) check (transport_rating between 1 and 5), comment text, created_at timestamptz not null, updated_at timestamptz,
 constraint uq_reviews_owner_target unique(owner_id,target_type,target_id));
create index idx_reviews_target on reviews(target_type,target_id);

