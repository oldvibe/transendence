-- V3 seeds the canonical database roles as USER and ADMIN. Early registration
-- code accidentally persisted ROLE_USER instead, creating a third role and
-- causing `make verify` to fail after a user registered. Merge any existing
-- legacy assignments into their canonical role before deleting the duplicate.

INSERT INTO user_roles (user_id, role_id)
SELECT legacy_assignment.user_id, canonical_role.id
FROM user_roles legacy_assignment
JOIN roles legacy_role ON legacy_role.id = legacy_assignment.role_id
JOIN roles canonical_role ON canonical_role.name = substring(legacy_role.name FROM 6)
WHERE legacy_role.name IN ('ROLE_USER', 'ROLE_ADMIN')
ON CONFLICT (user_id, role_id) DO NOTHING;

DELETE FROM user_roles legacy_assignment
USING roles legacy_role, roles canonical_role
WHERE legacy_assignment.role_id = legacy_role.id
  AND legacy_role.name IN ('ROLE_USER', 'ROLE_ADMIN')
  AND canonical_role.name = substring(legacy_role.name FROM 6);

DELETE FROM roles legacy_role
USING roles canonical_role
WHERE legacy_role.name IN ('ROLE_USER', 'ROLE_ADMIN')
  AND canonical_role.name = substring(legacy_role.name FROM 6);
