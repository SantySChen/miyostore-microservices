package com.miyostore.productservice.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Logs execution time for every inbound HTTP request.
 * Output example:
 *   [TIMING] GET /api/products/summary?page=0&size=20 → 200  47ms
 *   [TIMING] GET /api/products/abc123                → 200  12ms
 */
@Slf4j
@Component
public class TimingInterceptor implements HandlerInterceptor {

    private static final String START_TIME_ATTR = "requestStartTime";

    @Override
    public boolean preHandle(HttpServletRequest request,
                             HttpServletResponse response,
                             Object handler) {
        request.setAttribute(START_TIME_ATTR, System.currentTimeMillis());
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request,
                                HttpServletResponse response,
                                Object handler,
                                Exception ex) {
        Long startTime = (Long) request.getAttribute(START_TIME_ATTR);
        if (startTime == null) return;

        long elapsed = System.currentTimeMillis() - startTime;
        String query = request.getQueryString();
        String uri = request.getRequestURI() + (query != null ? "?" + query : "");

        if (ex != null) {
            log.warn("[TIMING] {} {} → {} {}ms | error: {}",
                    request.getMethod(), uri, response.getStatus(), elapsed, ex.getMessage());
        } else {
            log.info("[TIMING] {} {} → {} {}ms",
                    request.getMethod(), uri, response.getStatus(), elapsed);
        }
    }
}

