package com.abhikitchen.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class AuthRateLimitFilterTest {

    private final AuthRateLimitFilter filter = new AuthRateLimitFilter(2);

    @Test
    void limitsEachAddressSeparately() throws Exception {
        assertThat(call("10.0.0.1")).isEqualTo(200);
        assertThat(call("10.0.0.1")).isEqualTo(200);
        assertThat(call("10.0.0.1")).isEqualTo(429);
        assertThat(call("10.0.0.2")).isEqualTo(200);
    }

    private int call(String address) throws Exception {
        var request = new MockHttpServletRequest("POST", "/api/v1/auth/send-otp");
        request.setRemoteAddr(address);
        var response = new MockHttpServletResponse();
        filter.doFilter(request, response, new MockFilterChain());
        return response.getStatus();
    }
}
