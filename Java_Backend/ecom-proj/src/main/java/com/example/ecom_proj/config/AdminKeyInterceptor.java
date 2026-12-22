package com.example.ecom_proj.config;

import com.example.ecom_proj.exception.ApiException;
import com.example.ecom_proj.exception.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.cors.CorsUtils;
import org.springframework.web.servlet.HandlerInterceptor;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * There are no logins, so one shared key protects the admin endpoints. Without it anybody on the internet could change
 * prices or read customers' addresses. An empty app.admin-key switches those endpoints off.
 */
@Component
public class AdminKeyInterceptor implements HandlerInterceptor {

    public static final String HEADER = "X-Admin-Key";

    private final String adminKey;

    public AdminKeyInterceptor(AppProperties properties) {
        this.adminKey = properties.adminKey() == null ? "" : properties.adminKey().trim();
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (CorsUtils.isPreFlightRequest(request)) {
            return true; // the browser asks first, without the key; the real request is checked
        }
        if (adminKey.isEmpty()) {
            throw new ApiException(ErrorCode.ADMIN_DISABLED, "Set app.admin-key on the server to use this");
        }
        String sent = request.getHeader(HEADER);
        if (sent == null || !MessageDigest.isEqual(bytes(sent), bytes(adminKey))) { // constant time
            throw new ApiException(ErrorCode.ADMIN_KEY_REQUIRED, "Send the admin key in the " + HEADER + " header");
        }
        return true;
    }

    private static byte[] bytes(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }
}
