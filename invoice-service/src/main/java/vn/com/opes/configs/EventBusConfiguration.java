package vn.com.opes.configs;


import com.google.common.eventbus.EventBus;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class EventBusConfiguration {

    @Bean
    public EventBus eventBusInvoiceIssue(){
        return new EventBus("eventBusInvoiceIssue");
    }
}
