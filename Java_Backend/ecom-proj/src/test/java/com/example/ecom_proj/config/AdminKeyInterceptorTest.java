package com.example.ecom_proj.config;

import com.example.ecom_proj.exception.ApiException;
import com.example.ecom_proj.exception.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AdminKeyInterceptorTest {

    @Test
    void acceptsOnlyTheRightKey() {
        AdminKeyInterceptor interceptor = interceptor("top-secret");
        assertTrue(interceptor.preHandle(request("top-secret"), null, null));
        assertRefused(ErrorCode.ADMIN_KEY_REQUIRED, interceptor, "wrong");
        assertRefused(ErrorCode.ADMIN_KEY_REQUIRED, interceptor, "");
        assertRefused(ErrorCode.ADMIN_KEY_REQUIRED, interceptor, null);
    }

    @Test
    void withoutAConfiguredKeyNobodyGetsIn() {
        for (String configured : new String[]{null, "", "  "}) {
            assertRefused(ErrorCode.ADMIN_DISABLED, interceptor(configured), "");
            assertRefused(ErrorCode.ADMIN_DISABLED, interceptor(configured), null);
        }
    }

    private static AdminKeyInterceptor interceptor(String key) {
        return new AdminKeyInterceptor(new AppProperties(key, "USD", 20));
    }

    private static HttpServletRequest request(String key) {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getMethod()).thenReturn("GET");
        when(request.getHeader(AdminKeyInterceptor.HEADER)).thenReturn(key);
        return request;
    }

    private static void assertRefused(ErrorCode code, AdminKeyInterceptor interceptor, String key) {
        HttpServletRequest request = request(key);
        assertEquals(code, assertThrows(ApiException.class, () -> interceptor.preHandle(request, null, null)).code());
    }
}
