package vn.com.opes.invoices.events;


import com.google.common.eventbus.EventBus;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class PublisherService {

    @Autowired
    private EventBus eventBusInvoiceIssue;

    /**
     * Broadcast an event, and other services will use it to synchronize the status of requests.
     */
    public void publishEvent(InvoiceRequestEvent requestEventDto){
        eventBusInvoiceIssue.post(requestEventDto);
    }


}
