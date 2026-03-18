package com.saas.aiagent.shared.tenant;

import java.util.Optional;

public interface TenantResolverPort {

    Optional<String> resolveByPhoneNumberId(String phoneNumberId);
}
