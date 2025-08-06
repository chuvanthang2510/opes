/*
 * Copyright (c) 2021 OPES Corporation. All rights reserved.
 * OPES Corporation PROPRIETARY/CONFIDENTIAL. Use is subject to license terms.
 */

package vn.com.opes.configs;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

@Configuration
public class ExecutorConfig {
    public static final String EXECUTOR_NAME = "policies-service";
    @Value("${async-executor.max-thread:20}")
    private int maxThread;
    @Value("${async-executor.core-thread:8}")
    private int coreThread;

    @Bean(name = EXECUTOR_NAME)
    public ThreadPoolTaskExecutor taskExecutor() {
        var executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(coreThread);
        executor.setMaxPoolSize(maxThread);
        executor.initialize();
        return executor;
    }
}
