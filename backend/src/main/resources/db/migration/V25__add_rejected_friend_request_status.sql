-- Friend requests can now be declined. A rejected request keeps its row (so
-- both users can still see it in their sent/received history) and is no longer
-- a friendship, which only an ACCEPTED row represents. Flyway migrations are
-- append-only, so V21 is left untouched and its constraint is replaced here.
alter table friends
    drop constraint ck_friends_status;

alter table friends
    add constraint ck_friends_status
    check (status in ('PENDING', 'ACCEPTED', 'REJECTED'));
