package com.septeo.ulyses.technical.test.logging;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.lang.NonNull;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Custom Spring filter that logs every incoming API request and outgoing
 * response, as required by the README: request date and time, HTTP method,
 * request URL, response status code, and processing time in milliseconds.
 *
 * <p>The destination file is configured through Logback (see
 * {@code src/main/resources/logback-spring.xml}).
 */
public class AccessLogFilter extends OncePerRequestFilter {

    private static final Logger LOG = LoggerFactory.getLogger(AccessLogFilter.class);
    private static final DateTimeFormatter TIMESTAMP = DateTimeFormatter.ISO_OFFSET_DATE_TIME;

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        OffsetDateTime startedAt = OffsetDateTime.now();
        long startMs = System.currentTimeMillis();
        try {
            filterChain.doFilter(request, response);
        } finally {
            LOG.info("[{}] {} {} status={} duration_ms={}",
                    TIMESTAMP.format(startedAt),
                    request.getMethod(),
                    buildFullUrl(request),
                    response.getStatus(),
                    System.currentTimeMillis() - startMs);
        }
    }

    private static String buildFullUrl(HttpServletRequest request) {
        StringBuffer url = request.getRequestURL();
        String query = request.getQueryString();
        return query == null ? url.toString() : url.append('?').append(query).toString();
    }
}
