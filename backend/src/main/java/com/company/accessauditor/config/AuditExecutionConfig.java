package com.company.accessauditor.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

@Configuration
@EnableAsync
@EnableConfigurationProperties(AuditProperties.class)
public class AuditExecutionConfig {

    public static final String AUDIT_TASK_EXECUTOR = "auditTaskExecutor";
    /** The database allows one running audit, so one thread is enough. */
    private static final int AUDIT_THREADS = 1;
    private static final int QUEUE_CAPACITY = 10;

    @Bean(name = AUDIT_TASK_EXECUTOR)
    public ThreadPoolTaskExecutor auditTaskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(AUDIT_THREADS);
        executor.setMaxPoolSize(AUDIT_THREADS);
        executor.setQueueCapacity(QUEUE_CAPACITY);
        executor.setThreadNamePrefix("audit-");
        executor.setWaitForTasksToCompleteOnShutdown(false);
        return executor;
    }
}
