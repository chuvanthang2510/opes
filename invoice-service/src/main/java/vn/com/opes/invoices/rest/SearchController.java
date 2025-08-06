package vn.com.opes.invoices.rest;


import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import vn.com.opes.invoices.dto.InvoiceDetailDto;
import vn.com.opes.invoices.dto.SearchRequestDto;
import vn.com.opes.invoices.dto.SearchResultDto;
import vn.com.opes.invoices.service.SearchService;
import vn.com.opes.microbase.payload.OpesResponseDto;

@RestController
@RequestMapping(ApiPaths.managerSearch)
public class SearchController {

    @Autowired
    private SearchService searchService;


    @GetMapping("/detail")
    @Operation(summary = "Return current version of Opes Api service")
    public ResponseEntity<OpesResponseDto<InvoiceDetailDto>> getById(Long id) {
        return new ResponseEntity<>(null, HttpStatus.OK);
    }

    @GetMapping("/find/{pageIdx}/{pageSize}")
    @Operation(summary = "Return current invoice detail")
    public ResponseEntity<OpesResponseDto<SearchResultDto>> getInvoice(
            @Parameter(description = "1") @PathVariable Integer pageIdx,
            @Parameter(description = "20") @PathVariable Integer pageSize,
            @Parameter(name = "polNo") @RequestParam(required = false) String polNo,
            @Parameter(name = "goodCode") @RequestParam(required = false) String goodCode,
            @Parameter(name = "buyerEmail") @RequestParam(required = false) String buyerEmail,
            @Parameter(name = "buyerName") @RequestParam(required = false) String buyerName,
            @Parameter(name = "comName") @RequestParam(required = false) String comName,
            @Parameter(name = "taxCode") @RequestParam(required = false) String taxCode,
            @Parameter(name = "channel") @RequestParam(required = false) String channel,
            @Parameter(name = "invoiceNo") @RequestParam(required = false) String invoiceNo,
            @Parameter(name = "accessCode") @RequestParam(required = false) String accessCode,
            @Parameter(name = "status") @RequestParam(required = false) String status,
            @Parameter(name = "fromDate", example = "dd-MM-yyyy") @RequestParam(required = false) String fromDate,
            @Parameter(name = "toDate", example = "dd-MM-yyyy") @RequestParam(required = false) String toDate
    ) {
        var requestDot = new SearchRequestDto(polNo, goodCode, buyerEmail, buyerName, comName, taxCode, fromDate, toDate, channel, invoiceNo, accessCode, status);
        return ResponseEntity.ok(searchService.find(pageIdx, pageSize, requestDot));
    }
}
