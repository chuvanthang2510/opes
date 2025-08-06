package vn.com.opes.invoices.service;


import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import vn.com.opes.invoices.dao.domain.PaymentDetail;
import vn.com.opes.invoices.dao.domain.ViewRequestPaymentBuyer;
import vn.com.opes.invoices.dao.repos.PaymentDetailRepo;
import vn.com.opes.invoices.dao.repos.ViewRequestPaymentBuyerRepo;
import vn.com.opes.invoices.dto.InvoiceDetailDto;
import vn.com.opes.invoices.dto.SearchRequestDto;
import vn.com.opes.invoices.dto.SearchResultDto;
import vn.com.opes.invoices.dto.ViewRequestPaymentBuyerDto;
import vn.com.opes.microbase.payload.OpesResponseDto;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Slf4j
@Service
public class SearchService {

    //    @Autowired
//    private PaymentRepo paymentRepo;
//
    @Autowired
    private PaymentDetailRepo paymentDetailRepo;

    @Autowired
    private InvoiceV1ClientService invoiceV1ClientService;
//
//    @Autowired
//    private PaymentBuyerRepo paymentBuyerRepo;
//
//    @Autowired
//    private InvoiceRequestRepo invoiceRequestRepo;

    @Autowired
    private ViewRequestPaymentBuyerRepo viewRequestPaymentBuyerRepo;

    private Specification<ViewRequestPaymentBuyer> appendCondition(Specification<ViewRequestPaymentBuyer> condition, Specification<ViewRequestPaymentBuyer> newCondition) {
        if (condition != null) {
            return condition.and(newCondition);
        }

        return newCondition;
    }

    private SearchResultDto<List<ViewRequestPaymentBuyerDto>> getData(Specification<ViewRequestPaymentBuyer> searchConditions, Pageable paging) {
        var searchResult = new SearchResultDto<List<ViewRequestPaymentBuyerDto>>();

        var viewInvoiceRequests = viewRequestPaymentBuyerRepo.findAll(searchConditions, paging);

        var listInvoiceRequest = viewInvoiceRequests.stream().map(ViewRequestPaymentBuyerDto::new).collect(Collectors.toList());

        searchResult.setData(listInvoiceRequest);
        searchResult.setPageSize(paging.getPageSize());
        searchResult.setPageIdx(paging.getPageNumber());
        searchResult.setTotalCount(viewInvoiceRequests.getTotalElements());

        return searchResult;

    }


    public OpesResponseDto<SearchResultDto> find(Integer pageIdx, Integer pageSize, SearchRequestDto request) {
        var response = new OpesResponseDto<SearchResultDto>();
        var searchResult = new SearchResultDto<List<InvoiceDetailDto>>();
        Specification<ViewRequestPaymentBuyer> conditions = null;

//        check paging
        if (pageIdx < 0) {
            pageIdx = 0;
        }
        if (pageSize > 200) {
            pageSize = 200;
        }
        var paging = PageRequest.of(pageIdx, pageSize, Sort.by("id").descending());
        searchResult.setPageIdx(pageIdx);
        searchResult.setPageSize(pageSize);

        // polNo
        if (StringUtils.hasText(request.getPolNo())) {


            var paymentDetails = paymentDetailRepo.findAllByPolNo(request.getPolNo());

            var goodCodes = paymentDetails.stream().map(PaymentDetail::getInvoiceGoodCode).collect(Collectors.toList());

            if (goodCodes.isEmpty()) {
                conditions = appendCondition(null, (root, query, criteriaBuilder) ->
                        criteriaBuilder.equal(root.get("polNo"), request.getPolNo()));
            } else {
                conditions = (root, query, criteriaBuilder) -> {
                    var inClause = criteriaBuilder.in(root.get("invoiceGoodCode"));
                    for (String goodCode : goodCodes) {
                        inClause.value(goodCode);
                    }
                    return inClause;
                };
            }
        }
//        // goodCode
        if (StringUtils.hasText(request.getGoodCode())) {
            conditions = appendCondition(conditions, (root, query, criteriaBuilder) ->
                    criteriaBuilder.equal(root.get("invoiceGoodCode"), request.getGoodCode()));
        }

        if (StringUtils.hasText(request.getAccessCode())) {
            conditions = appendCondition(conditions, (root, query, criteriaBuilder) ->
                    criteriaBuilder.equal(root.get("accessCode"), request.getAccessCode()));
        }

        if (StringUtils.hasText(request.getStatus())) {
            conditions = appendCondition(conditions, (root, query, criteriaBuilder) ->
                    criteriaBuilder.equal(root.get("status"), request.getStatus()));
        }

        if (StringUtils.hasText(request.getBuyerEmail())) {
            conditions = appendCondition(conditions, (root, query, criteriaBuilder) ->
                    criteriaBuilder.like(root.get("invoiceEmail"), "%" + request.getBuyerEmail() + "%"));
        }

        if (StringUtils.hasText(request.getComName())) {
            conditions = appendCondition(conditions, (root, query, criteriaBuilder) ->
                    criteriaBuilder.like(root.get("buyerInvoiceCompanyName"), "%" + request.getComName() + "%"));
        }

        if (StringUtils.hasText(request.getTaxCode())) {
            conditions = appendCondition(conditions, (root, query, criteriaBuilder) ->
                    criteriaBuilder.equal(root.get("buyerInvoiceTaxCode"), request.getTaxCode()));
        }

        if (StringUtils.hasText(request.getChannel())) {
            conditions = appendCondition(conditions, (root, query, criteriaBuilder) ->
                    criteriaBuilder.equal(root.get("channel"), request.getChannel()));
        }

        if (StringUtils.hasText(request.getInvoiceNo())) {
            conditions = appendCondition(conditions, (root, query, criteriaBuilder) ->
                    criteriaBuilder.equal(root.get("invoiceNo"), request.getInvoiceNo()));
        }

        var fromDate = request.fromDateInstance();
        var toDate = request.toDateInstance();

        if (fromDate != null) {
            conditions = appendCondition(conditions, (root, query, criteriaBuilder) ->
                    criteriaBuilder.greaterThanOrEqualTo(root.get("insertTime"), fromDate));
        }

        if (toDate != null) {
            conditions = appendCondition(conditions, (root, query, criteriaBuilder) ->
                    criteriaBuilder.lessThanOrEqualTo(root.get("insertTime"), toDate));
        }


        var searchData = getData(conditions, paging);

        try {
            var v1Result = invoiceV1ClientService.find(pageIdx,pageSize,request);
            if (v1Result.getContent() != null){
                searchData.getData().addAll(v1Result.getContent().getData());
            }
        }
        catch (Exception ex){
            log.error(ex.getMessage(),ex);
        }


        response.setContent(searchData);
        return response;
    }
}
