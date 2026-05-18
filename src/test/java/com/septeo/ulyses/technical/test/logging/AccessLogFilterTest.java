package com.septeo.ulyses.technical.test.logging;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;

/**
 * Unit tests for {@link AccessLogFilter}.
 *
 * <p>Captures the SLF4J output through a Logback {@link ListAppender} so we
 * can assert that every field required by the README (request date and
 * time, HTTP method, request URL, response status code, processing time in
 * milliseconds) is present in the formatted message.
 */
class AccessLogFilterTest {

    private Logger underlying;
    private ListAppender<ILoggingEvent> appender;
    private AccessLogFilter filter;

    @BeforeEach
    void setUp() {
        underlying = (Logger) LoggerFactory.getLogger(AccessLogFilter.class);
        appender = new ListAppender<>();
        appender.start();
        underlying.addAppender(appender);
        filter = new AccessLogFilter();
    }

    @AfterEach
    void tearDown() {
        underlying.detachAppender(appender);
    }

    @Test
    void logsMethodUrlStatusAndDuration() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/sales");
        request.setScheme("http");
        request.setServerName("localhost");
        request.setServerPort(8080);
        request.setRequestURI("/api/sales");
        request.setQueryString("page=2");

        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);
        doAnswer(invocation -> {
            response.setStatus(200);
            Thread.sleep(5);
            return null;
        }).when(chain).doFilter(any(), any());

        filter.doFilter(request, response, chain);

        assertThat(appender.list).hasSize(1);
        ILoggingEvent event = appender.list.getFirst();
        assertThat(event.getLevel()).isEqualTo(Level.INFO);
        String message = event.getFormattedMessage();
        assertThat(message)
                .contains("GET")
                .startsWith("[")
                .contains("status=200")
                .contains("?page=2");
        assertThat(message).matches(".*duration_ms=\\d+.*");
    }

    @Test
    void logsStatusFromResponseEvenWhenError() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/brands");
        request.setRequestURI("/api/brands");
        request.setScheme("http");
        request.setServerName("localhost");
        request.setServerPort(8080);

        MockHttpServletResponse response = new MockHttpServletResponse();
        response.setStatus(401);

        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        assertThat(appender.list).hasSize(1);
        assertThat(appender.list.getFirst().getFormattedMessage())
                .contains("POST")
                .contains("status=401");
    }

    @Test
    void stillLogsWhenChainThrows() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/sales");
        request.setRequestURI("/api/sales");
        request.setScheme("http");
        request.setServerName("localhost");
        request.setServerPort(8080);

        MockHttpServletResponse response = new MockHttpServletResponse();
        response.setStatus(500);

        FilterChain chain = mock(FilterChain.class);
        doThrow(new RuntimeException("boom")).when(chain).doFilter(any(), any());

        try {
            filter.doFilter(request, response, chain);
        } catch (RuntimeException ignored) {
        }

        assertThat(appender.list).hasSize(1);
        assertThat(appender.list.getFirst().getFormattedMessage()).contains("status=500");
    }

    @Test
    void includesQueryStringInLoggedUrl() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/sales/vehicles/bestSelling");
        request.setRequestURI("/api/sales/vehicles/bestSelling");
        request.setQueryString("startDate=2025-01-01&endDate=2025-01-31");
        request.setScheme("http");
        request.setServerName("localhost");
        request.setServerPort(8080);

        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        assertThat(appender.list).hasSize(1);
        assertThat(appender.list.getFirst().getFormattedMessage())
                .contains("startDate=2025-01-01")
                .contains("endDate=2025-01-31");
    }

    @Test
    void omitsQuestionMarkWhenNoQueryString() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/sales");
        request.setRequestURI("/api/sales");
        request.setScheme("http");
        request.setServerName("localhost");
        request.setServerPort(8080);

        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        assertThat(appender.list).hasSize(1);
        assertThat(appender.list.getFirst().getFormattedMessage()).doesNotContain("?");
    }
}
