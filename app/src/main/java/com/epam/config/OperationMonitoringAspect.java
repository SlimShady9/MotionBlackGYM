package com.epam.config;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;

import io.micrometer.core.instrument.MeterRegistry;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Aspect
@Order(Ordered.HIGHEST_PRECEDENCE)
public class OperationMonitoringAspect {

    private final MeterRegistry registry;

    public OperationMonitoringAspect(MeterRegistry registry) {
        this.registry = registry;
    }

    @Around("(execution(public * com.epam.service.*Service.*(..))"
        + " && !execution(* com.epam.service.*Service.set*(..)))"
        + " || (execution(public * com.epam.dao..*(..)) && !execution(* com.epam.dao..*.set*(..)))"
        + " || execution(public * com.epam.web.*Controller.*(..))")
    public Object monitor(ProceedingJoinPoint invocation) throws Throwable {
        var type = invocation.getTarget().getClass();
        var layer = type.getPackageName().startsWith("com.epam.dao.") ? "dao"
            : type.getPackageName().equals("com.epam.service") ? "service" : "controller";
        var component = type.getSimpleName();
        var operation = invocation.getSignature().getName();
        Object result;
        try {
            result = invocation.proceed();
        } catch (Throwable exception) {
            record(layer, component, operation, "failure");
            log.warn("Operation failed: {}.{}", component, operation);
            throw exception;
        }
        record(layer, component, operation, "success");
        log.debug("Operation completed: {}.{}", component, operation);
        return result;
    }

    private void record(String layer, String component, String operation, String result) {
        registry.counter("gym.operations", "layer", layer, "component", component,
            "operation", operation, "result", result).increment();
    }
}
