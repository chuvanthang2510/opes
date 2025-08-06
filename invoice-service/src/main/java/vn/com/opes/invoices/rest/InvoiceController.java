package vn.com.opes.invoices.rest;


import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import lombok.AllArgsConstructor;
import org.springframework.web.bind.annotation.*;
import vn.com.opes.invoices.dto.PaymentBuyerDto;
import vn.com.opes.invoices.service.InvoiceQueryService;
import vn.com.opes.invoices.service.InvoiceReceiverService;
import vn.com.opes.microbase.payload.OpesResponseDto;

@RestController
@RequestMapping(ApiPaths.invoiceApi)
@AllArgsConstructor
public class InvoiceController {

    private final InvoiceReceiverService invoiceReceiverService;
    private final InvoiceQueryService invoiceQueryService;

    @PostMapping("/request")
    @Operation(summary = "request an invoice detail")
    public OpesResponseDto<?> customerRequestExport(
            @Parameter(name = "polNo") @RequestParam(required = false) String polNo,
            @Parameter(name = "goodCode") @RequestParam(required = false) String goodCode,
            @RequestBody(required = false) PaymentBuyerDto paymentInvoice
    ) {
        return invoiceReceiverService.customerRequestExport(polNo, goodCode,paymentInvoice);
    }


    @GetMapping("/checking")
    @Operation(summary = "Return current invoice detail")
    public OpesResponseDto<?> checkInvoiceAndGetPolData(
            @Parameter(name = "polNo") @RequestParam(required = true) String polNo,
            @Parameter(name = "idNo") @RequestParam(required = false) String idNo,
            @Parameter(name = "phone") @RequestParam(required = false) String phone,
            @Parameter(name = "taxCode") @RequestParam(required = false) String taxCode
    ) {
        return invoiceQueryService.getInvoiceDataToExport(polNo, idNo, phone, taxCode);
    }

    @GetMapping("/exported")
    public OpesResponseDto<?> checkExportingStatus(@Parameter(name = "polNo") String polNo,
                                               @Parameter(name = "goodCode", required = false) String goodCode) {
        return invoiceQueryService.checkExportingStatus(polNo, goodCode);
    }

//    @GetMapping("/logError")
//    public OpesResponseDto<?> logError(@Parameter(name = "polNo") String polNo,
//                                   @Parameter(name = "goodCode", required = false) String goodCode) {
//        return invoiceQueryService.logError(polNo, goodCode);
//    }

//    @PostMapping("/exportInvoiceFull")
//    public OpesResponseDto<?> exportInvoiceFull(@Parameter(name = "requestId") Long requestId) {
//        return invoiceTaskSubmitService.submitInvoiceToExport(requestId, true);
//    }
//
//    @PostMapping("/exportInvoice")
//    public OpesResponseDto<?> exportInvoice(@Parameter(name = "requestId") Long requestId) {
//        return invoiceTaskSubmitService.submitInvoiceToExport(requestId, false);
//    }


    @GetMapping("/all-invoices-good-code")
    public OpesResponseDto<?> getAllInvoiceByGoodCode(@RequestParam(name = "goodCode") String goodCode) {
        return invoiceQueryService.getAllExportInvoiceByGoodCode(goodCode);
    }

    @GetMapping("/all-invoices-pol-no")
    public OpesResponseDto<?> getAllInvoice(@RequestParam(name = "polNo") String polNo) {
        return invoiceQueryService.getAllExportInvoice(polNo, false);
    }

    @GetMapping("/latest-invoice-pol-no")
    public OpesResponseDto<?> getLastOrgInvoice(@RequestParam(name = "polNo") String polNo) {
        return invoiceQueryService.getLastOrgInvoice(polNo);
    }

    @GetMapping("/original-invoice")
    public OpesResponseDto<?> getOriginalInvoice(@RequestParam(name = "polNo") String polNo) {
        return invoiceQueryService.getOriginExportInvoice(polNo);
    }

    @GetMapping("/original-invoice-tax-code")
    public OpesResponseDto<?> getOriginalInvoiceTaxCode(@RequestParam(name = "taxCode") String taxCode) {
        return invoiceQueryService.getOriginExportInvoiceByTaxCode(taxCode);
    }


}
