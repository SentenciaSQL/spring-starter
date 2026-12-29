INSERT INTO permissions (code, name, description, module) VALUES
    ('USER_READ',         'Read users',          'View and list user accounts',                 'USER'),
    ('USER_CREATE',       'Create users',        'Create new user accounts',                    'USER'),
    ('USER_UPDATE',       'Update users',        'Update user accounts and their status',       'USER'),
    ('USER_DELETE',       'Delete users',        'Delete user accounts',                        'USER'),
    ('USER_ASSIGN_ROLES', 'Assign roles',        'Assign or remove roles on user accounts',     'USER'),
    ('ROLE_READ',         'Read roles',          'View and list roles and their permissions',   'ROLE'),
    ('ROLE_CREATE',       'Create roles',        'Create new roles',                            'ROLE'),
    ('ROLE_UPDATE',       'Update roles',        'Update roles and their permissions',          'ROLE'),
    ('ROLE_DELETE',       'Delete roles',        'Delete roles',                                'ROLE'),
    ('PERMISSION_READ',   'Read permissions',    'View the permission catalog',                 'PERMISSION'),
    ('AUDIT_READ',        'Read audit logs',     'View security audit logs',                    'AUDIT'),
    ('REPORT_READ',       'Read reports',        'View reports',                                'REPORT'),
    ('REPORT_EXPORT',     'Export reports',      'Export reports',                              'REPORT');

-- Default permissions for these roles are applied once at startup from
-- app.bootstrap.default-role-permissions.
INSERT INTO roles (code, name, description, system_role, defaults_applied) VALUES
    ('SUPER_ADMIN', 'Super Administrator', 'Unrestricted system-level access',   TRUE, FALSE),
    ('ADMIN',       'Administrator',       'Administrative access',              TRUE, FALSE),
    ('USER',        'User',                'Standard user access',               TRUE, FALSE);
