package com.saas.aiagent.tenantmgmt.infrastructure;

import com.saas.aiagent.shared.tenant.TenantResolverPort;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "tenant.phone-number-map")
public class DefaultTenantResolverAdapter implements TenantResolverPort {

    private final JdbcTemplate jdbcTemplate;
    private Map<String, String> mappings = Map.of();

    public DefaultTenantResolverAdapter(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Optional<String> resolveByPhoneNumberId(String phoneNumberId) {
        List<String> tenantIds = jdbcTemplate.query(
                "SELECT tenant_id FROM tenant_phone_numbers WHERE phone_number_id = ? LIMIT 1",
                (rs, rowNum) -> rs.getObject("tenant_id").toString(),
                phoneNumberId
        );
        if (!tenantIds.isEmpty()) {
            return Optional.of(tenantIds.get(0));
        }
        return Optional.ofNullable(mappings.get(phoneNumberId));
    }

    public Map<String, String> getMappings() {
        return mappings;
    }

    public void setMappings(Map<String, String> mappings) {
        this.mappings = mappings == null ? Map.of() : mappings;
    }
}
