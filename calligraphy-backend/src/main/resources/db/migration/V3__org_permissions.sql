-- Add missing org module permissions
INSERT INTO sys_permission (id, perm_code, perm_name, module, action, type, sort_order, created_at) VALUES
(10002, 'supervisor:view', '查看主管成员关系', 'supervisor', 'view', 'api', 40, '2026-05-19 00:00:00'),
(10003, 'supervisor:change', '变更主管', 'supervisor', 'change', 'api', 41, '2026-05-19 00:00:00'),
(10004, 'supervisor:close', '关闭主管关系', 'supervisor', 'close', 'api', 42, '2026-05-19 00:00:00'),
(11003, 'grant:view', '查看数据授权', 'grant', 'view', 'api', 43, '2026-05-19 00:00:00');

-- Bind new permissions to admin role
INSERT INTO sys_role_permission (id, role_id, permission_id) VALUES
(200, 1, 10002),
(201, 1, 10003),
(202, 1, 10004),
(203, 1, 11003);

-- Bind supervisor:view and supervisor:change to supervisor roles
INSERT INTO sys_role_permission (id, role_id, permission_id) VALUES
(204, 2, 10002),
(205, 2, 10003),
(206, 4, 10002),
(207, 4, 10003),
(208, 6, 10002),
(209, 6, 10003);

-- Bind supervisor:view to teacher roles
INSERT INTO sys_role_permission (id, role_id, permission_id) VALUES
(210, 3, 10002),
(211, 5, 10002),
(212, 7, 10002);

-- Seed employees for org module (supervisors and teachers)
-- Password for all: 123456 (BCrypt hash)
-- $2a$10$rXcOvpaoEvD7KvObY7.rtuMnedtvCsxNSUNHkQQIH40RrPRdQtOvK
INSERT INTO sys_employee (id, username, password, real_name, status, team_id, primary_role_id, created_at) VALUES
(4, 'sup_tc', '$2a$10$rXcOvpaoEvD7KvObY7.rtuMnedtvCsxNSUNHkQQIH40RrPRdQtOvK', '王主管', 1, 1, 2, '2026-02-10 09:00:00'),
(5, 'teacher_a', '$2a$10$rXcOvpaoEvD7KvObY7.rtuMnedtvCsxNSUNHkQQIH40RrPRdQtOvK', '陈老师', 1, 1, 3, '2026-02-10 09:00:00'),
(6, 'teacher_c', '$2a$10$rXcOvpaoEvD7KvObY7.rtuMnedtvCsxNSUNHkQQIH40RrPRdQtOvK', '张老师', 1, 1, 3, '2026-02-10 09:00:00'),
(7, 'teacher_d', '$2a$10$rXcOvpaoEvD7KvObY7.rtuMnedtvCsxNSUNHkQQIH40RrPRdQtOvK', '李老师', 1, 1, 3, '2026-02-10 09:00:00'),
(8, 'sup_cc', '$2a$10$rXcOvpaoEvD7KvObY7.rtuMnedtvCsxNSUNHkQQIH40RrPRdQtOvK', '刘主管', 1, 2, 4, '2026-02-10 09:00:00'),
(9, 'teacher_b', '$2a$10$rXcOvpaoEvD7KvObY7.rtuMnedtvCsxNSUNHkQQIH40RrPRdQtOvK', '王老师', 1, 2, 5, '2026-03-20 10:00:00'),
(10, 'teacher_e', '$2a$10$rXcOvpaoEvD7KvObY7.rtuMnedtvCsxNSUNHkQQIH40RrPRdQtOvK', '周老师', 1, 2, 5, '2026-02-10 09:00:00'),
(11, 'sup_ms', '$2a$10$rXcOvpaoEvD7KvObY7.rtuMnedtvCsxNSUNHkQQIH40RrPRdQtOvK', '赵主管', 1, 3, 6, '2026-02-10 09:00:00'),
(12, 'teacher_f', '$2a$10$rXcOvpaoEvD7KvObY7.rtuMnedtvCsxNSUNHkQQIH40RrPRdQtOvK', '钱老师', 1, 3, 7, '2026-02-10 09:00:00'),
(13, 'teacher_g', '$2a$10$rXcOvpaoEvD7KvObY7.rtuMnedtvCsxNSUNHkQQIH40RrPRdQtOvK', '孙老师', 1, 3, 7, '2026-02-10 09:00:00');

-- Employee-role bindings for new employees
INSERT INTO sys_employee_role (id, employee_id, role_id, is_primary) VALUES
(4, 4, 2, 1),
(5, 5, 3, 1),
(6, 6, 3, 1),
(7, 7, 3, 1),
(8, 8, 4, 1),
(9, 9, 5, 1),
(10, 10, 5, 1),
(11, 11, 6, 1),
(12, 12, 7, 1),
(13, 13, 7, 1);

-- Seed org_supervisor_member data
INSERT INTO org_supervisor_member (id, supervisor_id, member_id, team_id, started_at, status, created_at) VALUES
(1, 4, 5, 1, '2026-02-10 09:00:00', 'active', '2026-02-10 09:00:00'),
(2, 4, 6, 1, '2026-02-10 09:00:00', 'active', '2026-02-10 09:00:00'),
(3, 4, 7, 1, '2026-04-15 14:32:00', 'active', '2026-04-15 14:32:00'),
(4, 8, 9, 2, '2026-03-20 10:15:00', 'active', '2026-03-20 10:15:00'),
(5, 8, 10, 2, '2026-02-10 09:00:00', 'active', '2026-02-10 09:00:00'),
(6, 11, 12, 3, '2026-02-10 09:00:00', 'active', '2026-02-10 09:00:00'),
(7, 11, 13, 3, '2026-02-10 09:00:00', 'active', '2026-02-10 09:00:00');

-- Seed org_supervisor_member_history
INSERT INTO org_supervisor_member_history (id, supervisor_id, member_id, team_id, started_at, ended_at, change_reason, operator_id, created_at) VALUES
(1, 3, 5, 1, '2026-02-10 09:00:00', '2026-04-15 14:32:00', '张主管调岗会员服务团队', 1, '2026-04-15 14:32:00'),
(2, 4, 9, 1, '2026-02-10 09:00:00', '2026-03-20 10:15:00', '王老师转入陪伴营', 1, '2026-03-20 10:15:00');
