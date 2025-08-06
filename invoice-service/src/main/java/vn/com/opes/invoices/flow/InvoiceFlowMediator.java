package vn.com.opes.invoices.flow;

import vn.com.opes.integration.policies.dto.kafka.KafkaPolicyInvoiceDto;
import vn.com.opes.microbase.payload.OpesResponseDto;

public interface InvoiceFlowMediator {

    /**
     * Step 1: Save the invoice data and defer the request for later processing.
     *
     * @param kafkaInvoiceReq
     * @return
     */
    OpesResponseDto saveDataAndDeferRequest(KafkaPolicyInvoiceDto kafkaInvoiceReq);


    /**
     * Step 2: Delegate an invoice to the partner to create a new invoice for the tax authority.
     *
     * @return
     */
    OpesResponseDto delegateToPartner(Long requestId);


    /**
     * Step 3: Periodically, check whether the partner successfully generated the invoice.
     *
     * @return
     */
    OpesResponseDto checkInvoiceStatusOnPartner(Long requestId);


    /**
     * Step 4: Download pdf invoice file
     *
     * @param requestId
     * @return
     */
    OpesResponseDto downloadInvoiceFile(Long requestId);


    /**
     * Step 5: Send email to the customer
     *
     * @param requestId
     * @return
     */
    OpesResponseDto sendEmailToCustomer(Long requestId);


    /**
     * Step 6: Confirm the status of an invoice with the tax authority.
     *
     * @param requestId
     * @return
     */
    OpesResponseDto confirmGovInvoice(Long requestId);
}
