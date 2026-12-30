package com.bank;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;
import java.util.TreeSet;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

/**
 * Guards the API surface so the backend always exposes at least 50 REST endpoints.
 */
@SpringBootTest
class EndpointCatalogTests {

    private static final Set<String> API_PREFIXES = Set.of(
            "/auth", "/account", "/bank", "/address", "/transactions",
            "/beneficiaries", "/dashboard", "/admin"
    );

    @Autowired
    @Qualifier("requestMappingHandlerMapping")
    private RequestMappingHandlerMapping handlerMapping;

    @Test
    void exposesAtLeastFiftyRestEndpoints() {
        Set<String> endpoints = new TreeSet<>();
        handlerMapping.getHandlerMethods().forEach((info, handlerMethod) -> {
            String method = info.getMethodsCondition().getMethods().stream()
                    .map(Enum::name)
                    .findFirst()
                    .orElse("ANY");
            for (String pattern : info.getPatternValues()) {
                boolean isApi = API_PREFIXES.stream()
                        .anyMatch(prefix -> pattern.equals(prefix) || pattern.startsWith(prefix + "/"));
                if (isApi) {
                    endpoints.add(method + " " + pattern);
                }
            }
        });

        assertThat(endpoints)
                .as("Unique REST endpoints exposed by the API controllers")
                .hasSizeGreaterThanOrEqualTo(50);
    }
}
