package com.anantakala.backend.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.aop.interceptor.AsyncUncaughtExceptionHandler;
import org.springframework.core.NestedExceptionUtils;

import java.lang.reflect.Method;

@Slf4j
public class CustomAsyncExceptionHandler implements AsyncUncaughtExceptionHandler {

    @Override
    public void handleUncaughtException(
            Throwable ex,
            Method method,
            Object... params) {

        Throwable rootCause = NestedExceptionUtils.getMostSpecificCause(ex);

        log.error("========== ASYNC TASK FAILED ==========");

        log.error("Class: {}", method.getDeclaringClass().getSimpleName());

        log.error("Method: {}", method.getName());

        log.error("Thread: {}", Thread.currentThread().getName());

        log.error("Argument count: {}", params.length);

        log.error("Exception type: {}", ex.getClass().getSimpleName());

        log.error("Root cause type: {}", rootCause.getClass().getSimpleName());

        log.error("Root cause message: {}", rootCause.getMessage());

        log.error("Complete exception details", ex);

        log.error("=======================================");
    }
}