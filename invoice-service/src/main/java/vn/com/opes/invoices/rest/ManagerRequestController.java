package vn.com.opes.invoices.rest;



import com.fasterxml.jackson.core.JsonProcessingException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import vn.com.opes.integration.policies.dto.kafka.KafkaPolicyInvoiceDto;
import vn.com.opes.invoices.costs.InvoiceRequestType;
import vn.com.opes.invoices.dao.repos.InvoiceRequestRepo;
import vn.com.opes.invoices.service.ManagerReportService;
import vn.com.opes.invoices.service.ManagerService;
import vn.com.opes.invoices.service.vendors.impl.VNPTInvoiceService;
import vn.com.opes.microbase.OpesStatusCode;
import vn.com.opes.microbase.payload.OpesResponseBoolean;
import vn.com.opes.microbase.payload.OpesResponseDto;

import javax.persistence.EntityNotFoundException;
import java.io.IOException;


@RestController
@RequestMapping(ApiPaths.managerRequestApi)
public class ManagerRequestController {
    @Autowired
    private ManagerService managerService;

    @Autowired
    private ManagerReportService managerReportService;
    @Autowired
    private VNPTInvoiceService vnptInvoiceService;
    @Autowired
    private InvoiceRequestRepo invoiceRequestRepo;


    @GetMapping("/gov-inform-invoice")
    @Operation(summary = "Return current invoice detail")
    public OpesResponseDto<Boolean> govInformInvoice(
            @RequestParam Long requestId,
            @RequestParam Boolean force
    ) {
        return managerService.sendGovInformInvoice(requestId,force);
    }

//    @GetMapping("/rerun-dbwaiting/{requestId}")
//    @Operation(summary = "Return current invoice detail")
//    public OpesResponseBoolean executeRequestId(
//            @PathVariable Long requestId
//    ) {
//        return managerService.rerunDbWaiting(requestId);
//    }
    @PostMapping("/invoke-kafka-receive-message")
    public OpesResponseDto<?> invokeReceiveKafkaMessage(
            @RequestParam String passwords,
            @RequestBody String message
    ) throws JsonProcessingException {
        if ("abc@123".equals(passwords)){
            return managerService.invokeReceiveKafkaIMessage(message);
        }
        return OpesResponseDto.of(false);
    }

    @PostMapping("/invoke-kafka-receive-invoice")
    public OpesResponseDto<?> invokeReceiveKafkaInvoice(
            @RequestParam String passwords,
            @RequestBody KafkaPolicyInvoiceDto body
    ){
        if ("abc@123".equals(passwords)){
            return managerService.invokeReceiveKafkaInvoice(body);
        }
        return OpesResponseDto.of(false);
    }

    @GetMapping("/set-invoice-status")
    @Operation(summary = "Return current invoice detail")
    public OpesResponseDto<Boolean> setInvoiceStatus(
            @RequestParam Long requestId,
            @RequestParam String status,
            @RequestParam Boolean andLastUpdate,
            @RequestParam String passwords
    ) {
        if ("abc@123".equals(passwords)){
            return managerService.setInvoiceStatus(requestId,status, andLastUpdate);
        }
        return OpesResponseDto.of(false);
    }

    @GetMapping("/set-revoke-invoice")
    @Operation(summary = "Return current invoice detail")
    public OpesResponseDto<Boolean> setRevokeInvoice(
            @RequestParam Long requestId,
            @RequestParam String passwords
    ) {
        if ("abc@123".equals(passwords)){
            return managerService.setRevokeInvoice(requestId);
        }
        return OpesResponseDto.of(false);
    }

    @GetMapping("/set-direct-cancel-trans")
    @Operation(summary = "Return current invoice detail")
    public OpesResponseDto<Boolean> setDirectCancelTrans(
            @RequestParam Long requestId,
            @RequestParam String message,
            @RequestParam String passwords
    ) {
        if ("abc@123".equals(passwords)){
            return managerService.setDirectCancelTrans(requestId, message);
        }
        return OpesResponseDto.of(false);
    }

    @GetMapping("/set-direct-export-trans")
    @Operation(summary = "Return current invoice detail")
    public OpesResponseDto<Boolean> setDirecExportTrans(
            @RequestParam Long requestId,
            @RequestParam String passwords
    ) {
        if ("abc@123".equals(passwords)){
            return managerService.setDirectExportTrans(requestId);
        }
        return OpesResponseDto.of(false);
    }


    @GetMapping("/set-direct-adjust-trans-01")
    @Operation(summary = "Return current invoice detail")
    public OpesResponseDto<Boolean> setDirectAdjustTrans01(
            @RequestParam Long requestId,
            @RequestParam String suffixGoodCode,
            InvoiceRequestType adjType,
            @RequestParam String passwords
    ) {
        if ("abc@123".equals(passwords)){
            return managerService.setDirectAdjustTransSpecial01(requestId,suffixGoodCode, adjType);
        }
        return OpesResponseDto.of(false);
    }

    @GetMapping("/set-direct-adjust-trans-02")
    @Operation(summary = "Return current invoice detail")
    public OpesResponseDto<Boolean> setDirectAdjustTrans02(
            @RequestParam Long requestId,
            @RequestParam String suffixGoodCode,
            InvoiceRequestType adjType,
            @RequestParam String passwords
    ) {
        if ("abc@123".equals(passwords)){
            return managerService.setDirectAdjustTransSpecial02(requestId,suffixGoodCode, adjType);
        }
        return OpesResponseDto.of(false);
    }


    @GetMapping("/set-direct-adjust-trans-03-vat-rate")
    @Operation(summary = "Return current invoice detail")
    public OpesResponseDto<Boolean> setDirectAdjustTransSpecial03VatRate(
            @RequestParam Long requestId,
            @RequestParam String suffixGoodCode,
            @RequestParam(required = false) Integer vatRate,
            @RequestParam(required = false) String reasonMessage,
            @RequestParam(required = false) String taxCode,
            InvoiceRequestType adjType,
            @RequestParam String passwords
    ) {
        if ("abc@123".equals(passwords)){
            if (vatRate == null && !StringUtils.hasText(taxCode)){
                return OpesResponseDto.of(OpesStatusCode.BIND_ERROR, "will need vatRate or taxCode");
            }
            return managerService.setDirectAdjustTransSpecial03VatRate(requestId,suffixGoodCode, reasonMessage, taxCode, vatRate, adjType);
        }
        return OpesResponseDto.of(OpesStatusCode.PERMISSION_DENIED);
    }


    @GetMapping("/set-revoke-invoice-good-code")
    @Operation(summary = "Return current invoice detail")
    public OpesResponseDto<Boolean> setRevokeInvoiceGoodCode(
            @RequestParam String goodCode,
            @RequestParam String passwords
    ) {
        if ("abc@123".equals(passwords)){
            return managerService.setRevokeInvoiceGoodCode(goodCode);
        }
        return OpesResponseDto.of(false);
    }



    @GetMapping("/export-invoice")
    @Operation(summary = "Return current invoice detail")
    public OpesResponseDto<Boolean> executeRequestId(
            @RequestParam Long requestId,
            @RequestParam Boolean force
    ) {
        return managerService.submitInvoiceToExport(requestId,force);
    }


    @GetMapping("/send-email-customer")
    public OpesResponseDto<Boolean> sendMailInvoiceToCustomer(
            @RequestParam Long requestId,
            @RequestParam Boolean force
    ){
        return managerService.sendMailInvoiceToCustomer(requestId, force);
    }

    @GetMapping("/check-cqt-status")
    public OpesResponseDto<Boolean> checkCQTStatus(
            @RequestParam Long requestId,
            @RequestParam Boolean force
    ){
        return managerService.checkCQTStatus(requestId, force);
    }

    @GetMapping("/download-invoice-pdf-file")
    public OpesResponseDto<Boolean> checkDownloadInvoicePdfFile(
            @RequestParam Long requestId,
            @RequestParam Boolean force
    ){
        return managerService.checkDownloadInvoicePdfFile(requestId, force);
    }

    @PostMapping("/exportInvoiceMinutes")
    public OpesResponseDto<?> exportInvoiceMinutes(
            @RequestParam(name = "requestId") Long requestId,
            @RequestParam Boolean willRemakeFile) {
        return managerService.exportInvoiceMinutes(requestId, willRemakeFile);
    }


    @PostMapping("/report/daily")
    @Operation(summary = "yyyy-mm-dd")
    public OpesResponseDto<?> reportDaily(@RequestParam(required = false) String date, Boolean viaEmail) throws IOException {
        if (viaEmail){
            return managerReportService.exportReport(date);
        }
        return managerService.reportDaily(date, false);
    }

//    @GetMapping("/test")
//    @Operation(summary = "Return current invoice detail")
//    public ResponseEntity<OpesResponseDto<Object>> getTestInvoice(
//    ) {
//        return ResponseEntity.ok(invoiceService.test());
//    }

    @GetMapping("/reExecuteRequestId")
    @Operation(summary = "Return current invoice detail")
    public OpesResponseDto<Boolean> reExecuteRequestId(@RequestParam Long requestId) {
        var invRequest = invoiceRequestRepo.findById(requestId).orElseThrow(() -> new EntityNotFoundException());
        return vnptInvoiceService.implExportInvoice(invRequest);
    }

}
