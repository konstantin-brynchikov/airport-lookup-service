package com.airportlookup.observability;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

/**
 * Fallback trace ID filter using UUIDs when OpenTelemetry is disabled.
 */
@Component
@Order(1)
@ConditionalOnProperty(name = "app.otel.enabled", havingValue = "false", matchIfMissing = true)
public class SimpleTraceIdFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(SimpleTraceIdFilter.class);
    private static final String TRACE_ID_HEADER = "X-Trace-Id";
    private static final String MDC_TRACE_ID = "traceId";

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String traceId = UUID.randomUUID().toString().replace("-", "");

        MDC.put(MDC_TRACE_ID, traceId);
        response.setHeader(TRACE_ID_HEADER, traceId);

        long start = System.currentTimeMillis();
        log.info(">> {} {} (traceId={})", request.getMethod(), request.getRequestURI(), traceId);

        try {
            filterChain.doFilter(request, response);
        } finally {
            long duration = System.currentTimeMillis() - start;
            log.info("<< {} {} status={} duration={}ms", request.getMethod(),
                    request.getRequestURI(), response.getStatus(), duration);
            MDC.remove(MDC_TRACE_ID);
        }
    }
}
