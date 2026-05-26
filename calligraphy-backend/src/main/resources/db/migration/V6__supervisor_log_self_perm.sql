-- Add log:view_self to supervisor roles (they already have log:view_team, but also need self)
INSERT INTO sys_role_permission (id, role_id, permission_id) VALUES
(20032, 2, 12003),
(40032, 4, 12003),
(60032, 6, 12003);
