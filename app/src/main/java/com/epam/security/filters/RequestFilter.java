package com.epam.security.filters;

import java.io.IOException;
import java.util.Set;
import java.util.UUID;

import org.slf4j.MDC;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Deprecated(forRemoval = true)
public final class RequestFilter implements Filter {
    private static final Logger log = LoggerFactory.getLogger(RequestFilter.class);
    private static final Set<String> FILTER_NAMES = Set.of("from", "to", "trainerName", "traineeName", "trainingType");

    @Override
    @Deprecated
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
        throws IOException, ServletException {
        var http = (HttpServletRequest) request;
        var out = (HttpServletResponse) response;
        var id = UUID.randomUUID().toString();
        MDC.put("transactionId", id);
        out.setHeader("X-Transaction-Id", id);
        out.setHeader("Cache-Control", "no-store");
        try {
            log.debug("HTTP request content type={}, content length={}, query parameter names={}",
                http.getContentType(), http.getContentLengthLong(), http.getParameterMap().keySet().stream()
                    .filter(FILTER_NAMES::contains).toList());
            chain.doFilter(request, response);
        } finally {
            log.info("HTTP {} {} returned {}", http.getMethod(), http.getRequestURI(), out.getStatus());
            MDC.remove("transactionId");
        }
    }

}
