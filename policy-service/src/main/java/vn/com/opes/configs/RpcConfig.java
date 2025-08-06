package vn.com.opes.configs;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import vn.com.opes.integration.amqp.AmqpPublisher;
import vn.com.opes.mq.SearchServiceRpcProxy;

@Configuration
@Slf4j
public class RpcConfig {

    @Autowired
    public RpcConfig(AmqpPublisher amqpPublisher) {
        amqpPublisher.register("opes.direct", "search-service", SearchServiceRpcProxy.class);
    }
}
