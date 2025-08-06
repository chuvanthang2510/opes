package vn.com.opes.invoices.rest;


import io.swagger.v3.oas.annotations.Operation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import vn.com.opes.invoices.cache.CacheConfig;
import vn.com.opes.invoices.cache.CacheInvoices;
import vn.com.opes.invoices.dto.ProgramDetailDto;
import vn.com.opes.invoices.service.InvoiceTask04EmailSender;
import vn.com.opes.invoices.service.ManagerService;
import vn.com.opes.microbase.payload.OpesResponseDto;

import java.util.List;

@RestController
@RequestMapping(ApiPaths.managerCacheApi)
public class ManagerCacheController {

    @Autowired
    private CacheConfig cacheConfig;

    @Autowired
    private CacheInvoices cacheInvoices;

    @Autowired
    private InvoiceTask04EmailSender invoiceTask04EmailSender;

    @Autowired
    private ManagerService managerService;


    @PostMapping("/config/enablePilotMode")
    public ResponseEntity<Object> updateJobDbWaiting(
            @RequestParam Boolean enabled
    ) {
        cacheConfig.setEnablePilotMode(enabled);
        return new ResponseEntity<>(cacheConfig.enablePilotMode(), HttpStatus.OK);
    }

    @PostMapping("/config/enableRunJobInUrgentMode")
    @Operation(summary = "[true] allow run job invoice in urgent mode, [false] run normally")
    public ResponseEntity<Object> setEnableRunJobInUrgentMode(
            @RequestParam Boolean enabled,
            @RequestParam(required = false) Long timeToLiveInHours
    ) {
        if (enabled && timeToLiveInHours == null){
            return ResponseEntity.ok("need setup timeToLiveInHours");
        }

        if (enabled){
            cacheConfig.setEnableRunJobInUrgentMode(timeToLiveInHours);
            invoiceTask04EmailSender.sendHookInfoInvoiceTeamsChannel(
                    "[invoice] setEnableRunJobInUrgentMode",
                    "OK: timeToLiveInHours: "+timeToLiveInHours+"(hours)");
        }
        else{
            cacheConfig.setDisableRunJobInUrgentMode();
            invoiceTask04EmailSender.sendHookInfoInvoiceTeamsChannel(
                    "[invoice] setDisableRunJobInUrgentMode",
                    "OK");
        }
        return ResponseEntity.ok("OK");

    }

    @PostMapping("/config/enableRunJobInvoice")
    @Operation(summary = "[true] allow run job invoice, [false] stop job invoice")
    public ResponseEntity<Object> updateJobInvoice(
            @RequestParam Boolean enabled
    ) {
        cacheConfig.setEnableRunJobInvoice(enabled);
        return new ResponseEntity<>(cacheConfig.enableRunJobInvoice(), HttpStatus.OK);
    }


    @PostMapping("/config/enableAllowedExportInvoice")
    @Operation(summary = "[true] allow export invoice function, [false] stop export function, but request is saved")
    public ResponseEntity<Object> enableAllowedExportInvoice(
            @RequestParam Boolean enabled
    ) {
        cacheConfig.setEnableAllowedExportInvoice(enabled);
        return new ResponseEntity<>(cacheConfig.enableAllowedExportInvoice(), HttpStatus.OK);
    }

    @PostMapping("/config/enableRunJobInvoiceSendEmail")
    @Operation(summary = "[true] allow run job invoice send email to customer, [false] stop job invoice send email")
    public ResponseEntity<Object> enableRunJobInvoiceSendEmail(
            @RequestParam Boolean enabled
    ) {
        cacheConfig.setEnableRunJobInvoiceSendEmail(enabled);
        return new ResponseEntity<>(cacheConfig.enableRunJobInvoiceSendEmail(), HttpStatus.OK);
    }

    @PostMapping("/config/enableRunJobCheckCQTAndDownFile")
    @Operation(summary = "[true] allow run job check with CQT & download file, [false] stop job check")
    public ResponseEntity<Object> enableRunJobCheckCQTAndDownFile(
            @RequestParam Boolean enabled
    ) {
        cacheConfig.setEnableRunJobCheckCQTAndDownFile(enabled);
        return new ResponseEntity<>(cacheConfig.enableRunJobCheckCQTAndDownFile(), HttpStatus.OK);
    }

    @GetMapping("/config/reload-prog-config")
    @Operation(summary = "all config defined inside: INVOICE_POL_CONFIG")
    public ResponseEntity<Object> reloadProgConfigInvoice() {
        cacheInvoices.reloadProgramConfig();
        return new ResponseEntity<>(cacheInvoices.getAllProgConfigs(), HttpStatus.OK);
    }

    @GetMapping("/config/all-check-config")
    public ResponseEntity<?> getAllCheckConfig() {
        return new ResponseEntity<>(cacheConfig.getAllCheckConfig(), HttpStatus.OK);
    }

//
//    @PostMapping("/config/enableRunJobDbProdSummary")
//    @Operation(summary = "[true] allow run job to check DbProdSummary table to export invoice, [false] stop job")
//    public ResponseEntity<Object> updateJobDbProdSummary(
//            @RequestParam Boolean enabled
//    ) {
//        cacheConfig.setEnableRunJobDbProdSummary(enabled);
//        return new ResponseEntity<>(cacheConfig.enableRunJobTotalProductDoesNotRequireInvoice(), HttpStatus.OK);
//    }
}
