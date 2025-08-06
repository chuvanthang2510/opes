package vn.com.opes.invoices.rest;


import io.swagger.v3.oas.annotations.Operation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.com.opes.invoices.dto.SearchRequestErrorDto;
import vn.com.opes.invoices.service.LogCheckerService;
import vn.com.opes.microbase.OpesStatusCode;
import vn.com.opes.microbase.payload.OpesResponseDto;

import javax.validation.Valid;

@RestController
@RequestMapping(ApiPaths.logs)
public class LogController {

    @Autowired
    LogCheckerService logCheckerService;

    @Autowired
    Environment environment;

    @GetMapping("invoice-request/detail")
    @Operation(summary = "Return request log called to VNPT")
    public OpesResponseDto getById(Long id) {
        var result = logCheckerService.getRequestLogById(id);
        return OpesResponseDto.of(result != null ? result : OpesStatusCode.NOT_FOUND);
    }

    @GetMapping("request-error/detail")
    @Operation(summary = "Return request log called to VNPT")
    public OpesResponseDto getByPolNoOrGoodCode(@Valid SearchRequestErrorDto requestErrorDto) {
        var result = logCheckerService.getInvoiceRequestErrorLog(requestErrorDto.getPolNo(), requestErrorDto.getGoodCode());
        return OpesResponseDto.of(result);
    }


    @GetMapping("service/file")
    @Operation(summary = "Return service log")
    public ResponseEntity getServiceLog(
            @RequestParam(required = false, defaultValue = "app-instance.log") String fileName
    ) {
        ByteArrayResource res = null;
        try {
            res = logCheckerService.getServiceLogFile(fileName);
        } catch (Exception e) {
            return ResponseEntity.unprocessableEntity().body(OpesStatusCode.BIND_ERROR);
        }

        HttpHeaders responseHeaders = new HttpHeaders();
        responseHeaders.set("Content-Disposition", String.format("attachment; filename=%s", fileName));

        return ResponseEntity.ok().headers(responseHeaders).contentType(MediaType.APPLICATION_OCTET_STREAM).body(res);
    }
}
