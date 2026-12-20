package com.vinu.devices.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/** Checks which request ID is used, without starting Spring. */
class RequestLoggingFilterTests {

    private final RequestLoggingFilter filter = new RequestLoggingFilter();
    private final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/devices");
    private final MockHttpServletResponse response = new MockHttpServletResponse();

    /** Clients can then find their own request in the logs. The next request must not inherit the ID. */
    @Test
    void usesTheRequestIdOfTheClient() throws Exception {
        request.addHeader("X-Request-Id", "order-42");
        AtomicReference<String> idInLogs = new AtomicReference<>();

        filter.doFilter(request, response, (req, res) -> idInLogs.set(MDC.get("requestId")));

        assertThat(response.getHeader("X-Request-Id")).isEqualTo("order-42");
        assertThat(idInLogs).hasValue("order-42");
        assertThat(MDC.get("requestId")).isNull();
    }

    /** A line break could fake a log line, and a very long ID could fill the logs. */
    @ParameterizedTest
    @ValueSource(strings = {"x\nfake log line", "12345678901234567890123456789012345678901234567890123456789012345"})
    void replacesAnUnsafeRequestId(String unsafe) throws Exception {
        request.addHeader("X-Request-Id", unsafe);

        filter.doFilter(request, response, (req, res) -> { });

        String id = response.getHeader("X-Request-Id");
        assertThat(UUID.fromString(id)).hasToString(id);
    }
}
