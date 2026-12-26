package com.carbon.quiz.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import io.github.bucket4j.ConsumptionProbe;

class FilterTest {
    @Test
    void respondsWith429AndRetryAfterWhenIpHasExceededItsLimit()
            throws Exception {

        String ip = "198.51.100.20";
        RateLimit rateLimit = mock(RateLimit.class);
        ConsumptionProbe probe = mock(ConsumptionProbe.class);
        when(rateLimit.tryConsume(ip)).thenReturn(probe);
        when(probe.isConsumed()).thenReturn(false);
        when(probe.getNanosToWaitForRefill()).thenReturn(500_000_000L);

        TokenVerifier verifier = mock(TokenVerifier.class);
        Filter filter = new Filter(verifier, rateLimit);

        MockHttpServletRequest request =
                new MockHttpServletRequest("GET", "/api/quiz/history");

        request.setServletPath("/api/quiz/history");
        request.setRemoteAddr(ip);
        request.addHeader("Authorization", "Bearer valid-token");

        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        assertEquals(429, response.getStatus());
        assertEquals("1", response.getHeader("Retry-After"));

        verify(rateLimit).tryConsume(ip);
        verifyNoInteractions(verifier);
    }
}