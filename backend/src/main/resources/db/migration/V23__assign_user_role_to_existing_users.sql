insert into roles (name)
values ('USER')
on conflict (name) do nothing;

insert into user_roles (user_id, role_id)
select users.id, roles.id
from users
cross join roles
where roles.name = 'USER'
on conflict (user_id, role_id) do nothing;
