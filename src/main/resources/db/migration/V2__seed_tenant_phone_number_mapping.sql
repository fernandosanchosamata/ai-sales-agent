CREATE TABLE IF NOT EXISTS tenant_phone_numbers (
    tenant_id UUID NOT NULL,
    phone_number_id VARCHAR(50) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT pk_tenant_phone_numbers PRIMARY KEY (tenant_id, phone_number_id),
    CONSTRAINT uq_tenant_phone_numbers_phone UNIQUE (phone_number_id),
    CONSTRAINT fk_tenant_phone_numbers_tenant
        FOREIGN KEY (tenant_id) REFERENCES tenants (id)
);

INSERT INTO tenants (id, name, status)
SELECT '11111111-1111-1111-1111-111111111111', 'Tenant Demo 123', 'ACTIVE'
WHERE NOT EXISTS (
    SELECT 1
    FROM tenants
    WHERE id = '11111111-1111-1111-1111-111111111111'
);

INSERT INTO tenant_phone_numbers (tenant_id, phone_number_id)
SELECT '11111111-1111-1111-1111-111111111111', '123'
WHERE NOT EXISTS (
    SELECT 1
    FROM tenant_phone_numbers
    WHERE phone_number_id = '123'
);
