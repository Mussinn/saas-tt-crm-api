CREATE TABLE t_organizations (
    id UUID PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    status VARCHAR(32) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_organization_status CHECK (status IN ('ACTIVE', 'SUSPENDED', 'DISABLED'))
);

INSERT INTO t_organizations (id, name, status)
VALUES ('00000000-0000-0000-0000-000000000001', 'Legacy organization', 'ACTIVE');

DO $$
DECLARE
    tenant_table TEXT;
BEGIN
    FOREACH tenant_table IN ARRAY ARRAY[
        'attachments', 't_chat_conversations', 't_chat_messages', 't_clinic_user_cards',
        't_clinics', 't_colors', 't_materials', 't_work_types', 't_salary_accruals',
        't_salary_configs', 't_salary_plans', 't_salary_stage_rules', 't_salary_statements',
        't_users', 't_incoming_requests', 't_personal_notes', 't_orders', 't_order_tasks',
        't_order_task_history', 't_inventory_check', 't_inventory_check_item', 't_nomenclature',
        't_nomenclature_consumption_norms', 't_stock_balance', 't_stock_movement',
        't_stock_reserves', 't_task_material_plan', 't_task_stage_material_usage',
        't_order_statuses', 't_workflow_steps'
    ] LOOP
        EXECUTE format('ALTER TABLE %I ADD COLUMN organization_id UUID', tenant_table);
        EXECUTE format(
            'UPDATE %I SET organization_id = %L WHERE organization_id IS NULL',
            tenant_table, '00000000-0000-0000-0000-000000000001');
        EXECUTE format('ALTER TABLE %I ALTER COLUMN organization_id SET NOT NULL', tenant_table);
        EXECUTE format(
            'ALTER TABLE %I ADD CONSTRAINT %I FOREIGN KEY (organization_id) REFERENCES t_organizations(id)',
            tenant_table, 'fk_' || tenant_table || '_organization');
        EXECUTE format('CREATE INDEX %I ON %I (organization_id)',
            'idx_' || tenant_table || '_organization', tenant_table);
    END LOOP;
END $$;
