-- Быстрая проверка единого seed-скрипта после запуска приложения/Flyway.
SELECT 'roles' AS entity, COUNT(*) AS rows FROM t_roles
UNION ALL SELECT 'users', COUNT(*) FROM t_users
UNION ALL SELECT 'statuses', COUNT(*) FROM t_order_statuses
UNION ALL SELECT 'workflow_steps', COUNT(*) FROM t_workflow_steps
UNION ALL SELECT 'clinics', COUNT(*) FROM t_clinics
UNION ALL SELECT 'clinic_cards', COUNT(*) FROM t_clinic_user_cards
UNION ALL SELECT 'work_types', COUNT(*) FROM t_work_types
UNION ALL SELECT 'colors', COUNT(*) FROM t_colors
UNION ALL SELECT 'materials', COUNT(*) FROM t_materials
UNION ALL SELECT 'nomenclature', COUNT(*) FROM t_nomenclature
UNION ALL SELECT 'stock_balances', COUNT(*) FROM t_stock_balance
UNION ALL SELECT 'orders', COUNT(*) FROM t_orders
UNION ALL SELECT 'order_tasks', COUNT(*) FROM t_order_tasks
UNION ALL SELECT 'salary_configs', COUNT(*) FROM t_salary_configs
UNION ALL SELECT 'inventory_checks', COUNT(*) FROM t_inventory_check
ORDER BY entity;

-- Тестовые логины. Пароль у всех: Test1234!
SELECT u.email, u.name, u.status, string_agg(r.code, ', ' ORDER BY r.code) AS roles
FROM t_users u
JOIN t_user_roles ur ON ur.user_id = u.id
JOIN t_roles r ON r.id = ur.role_id
GROUP BY u.id, u.email, u.name, u.status
ORDER BY u.email;
