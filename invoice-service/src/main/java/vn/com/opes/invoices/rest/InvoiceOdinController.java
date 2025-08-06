package vn.com.opes.invoices.rest;

import io.swagger.v3.oas.annotations.Operation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import vn.com.opes.invoices.dto.InvoiceCoreExportDto;
import vn.com.opes.invoices.service.InvoiceOdinService;
import vn.com.opes.invoices.service.InvoiceReceiverService;
import vn.com.opes.microbase.payload.OpesResponseDto;

@Slf4j
@RestController
public class InvoiceOdinController {

    @Autowired
    private InvoiceReceiverService invoiceReceiverService;

    @PostMapping("/api/v1/invoice/core/exe/IDIT")
    @Operation(summary = "request an invoice detail from idit")
    public OpesResponseDto<?> requestInvoiceFromIdit(
            @RequestBody InvoiceCoreExportDto invoiceCoreExportDto
    ) {
        log.info("[requestInvoiceFromIdit] here");
        return invoiceReceiverService.requestExportInvoiceCore(invoiceCoreExportDto);
    }
}
