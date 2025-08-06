package vn.com.opes.invoices.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import vn.com.opes.instance.monitoring.MonitoringServices;
import vn.com.opes.invoices.cache.CacheInvoices;
import vn.com.opes.invoices.costs.InvoiceRequestType;
import vn.com.opes.invoices.dao.domain.InvoiceRequest;
import vn.com.opes.invoices.dao.repos.InvoiceRequestRepo;
import vn.com.opes.invoices.dao.repos.VnptInvInvoiceRepo;
import vn.com.opes.invoices.dto.InvoiceExportDto;
import vn.com.opes.invoices.dto.PaymentBuyerDto;
import vn.com.opes.invoices.costs.InvoiceRequestStatus;

import java.time.Instant;
import java.time.Year;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
public class InvoiceSupporterService {

    @Value("${vatinv.vnptv2.serialPrefix}")
    private String invSerialPrefix;

    @Value("${vatinv.vnptv2.serialSuffix}")
    private String invSerialSuffix;

    @Value("${jobs.config.start-time-disable-all-job}")
    private String startTimeDisableJob;

    @Value("${jobs.config.end-time-disable-all-job}")
    private String endTimeDisableJob;

    @Autowired
    private CacheInvoices cacheInvoices;

    @Autowired
    private MonitoringServices monitoringServices;

    @Autowired
    private InvoiceRequestRepo invoiceRequestRepo;
    @Autowired
    private  VnptInvInvoiceRepo vnptInvInvoiceRepo;

    public String makeInvoiceSerial() {
        String thisYear = Year.now().toString();
        var lastTwoChars = thisYear.substring(thisYear.length() - 2);

        var serial = invSerialPrefix + lastTwoChars + invSerialSuffix;

        return serial;
    }

    public String makeInvoiceSerialFromYear(Instant date) {
        var year = date.atZone(ZoneId.systemDefault()).getYear();
        String thisYear = String.valueOf(year);
        var lastTwoChars = thisYear.substring(thisYear.length() - 2);

        var serial = invSerialPrefix + lastTwoChars + invSerialSuffix;

        return serial;
    }

    public Boolean isDisableAllJob() {
        return false;

//        try {
//            var startTime = new SimpleDateFormat("yyyy-MM-dd hh:mm:ss").parse(startTimeDisableJob);
//            var endTime = new SimpleDateFormat("yyyy-MM-dd hh:mm:ss").parse(endTimeDisableJob);
//
//            var currentDate = new Date();
//            var before = currentDate.before(endTime);
//            var after = currentDate.after(startTime);
//
//            return before && after;
//        } catch (ParseException e) {
//            throw new RuntimeException(e);
//        }
    }


    Boolean checkPaymentsCanBeExportInvoice(List<InvoiceExportDto> payments, String invoiceRequestType) {
        if (payments == null) {
            return false;
        }
        var canExportPayments = payments.stream().filter(paymentItem -> checkPaymentCanBeExportInvoice(paymentItem, invoiceRequestType));

        return canExportPayments.findAny().isPresent();
    }

    Boolean checkPaymentCanBeExportInvoice(InvoiceExportDto paymentItem, String invoiceRequestType) {
        if (InvoiceRequestType.isByPassCheckPaymentDate(invoiceRequestType)) return true;

        var isD2C = Objects.equals(paymentItem.getChannel(), "OPESD2C");

        //những payment từ kênh b2b sẽ ko có trạng thái thanh toán
        var isSuccessPayment = Objects.equals(paymentItem.getStatus(), "SUCCESS") || paymentItem.getStatus() == null;

        if (!isSuccessPayment) {
            return false;
        }


        boolean hasPaymentDetailDisabledExportInCache = paymentItem.getDetails().stream().anyMatch(item -> {
            var progCode = item.getProgCode();
            if (progCode == null) {
                return true;
            }

            var progConfig = cacheInvoices.getProgByProgCode(progCode);

            return progConfig == null || !progConfig.isAllowExport();
        });

        if (hasPaymentDetailDisabledExportInCache) {
            monitoringServices.sendAlert("ProgCode disabled export", String.format("ProgCode disabled export:: %s </br></br> %s", paymentItem.getDetails().get(0).getProgCode(), paymentItem.getDetails() != null ? paymentItem.getDetails().get(0).toString() : ""));
            return false;
        }

        boolean polNoInvalid = paymentItem.getDetails().stream().anyMatch(item -> {
            var polNo = item.getPolNo();
            return polNo == null || polNo.equals("NA");
        });

        if (polNoInvalid) {
            monitoringServices.sendAlert("PolNo is NA or Null", "GoodCode::: " + paymentItem.getGoodCode());
            return false;
        }


        var receiptDateInstant = paymentItem.getReceiptDate();
        if (receiptDateInstant == null) {
            receiptDateInstant = paymentItem.getDetails().get(0).getPolEffectiveDate();

        }

        if (receiptDateInstant == null) {
            log.info("Can't find receiptDate of payment");
            return false;
        }

        return isByPassCheckPaymentDate(invoiceRequestType, paymentItem.getGoodCode());

//        if (isByPassCheckPaymentDate(invoiceRequestType, paymentItem.getGoodCode())) return true;

//        Date currentDateObject = new Date();
//        Calendar currentDateCalendar = Calendar.getInstance();
//        currentDateCalendar.setTime(currentDateObject);
//        var currentMonth = currentDateCalendar.get(Calendar.MONTH);
//        var currentDate = currentDateCalendar.get(Calendar.DATE);
//        var currentYear = currentDateCalendar.get(Calendar.YEAR);
//
//
//        var receiptDateObject = Date.from(receiptDateInstant);
//        var receiptDateCalendarInstance = Calendar.getInstance();
//        receiptDateCalendarInstance.setTime(receiptDateObject);
//
//        var receiptMonth = receiptDateCalendarInstance.get(Calendar.MONTH);
////            var receiptDate = currentDateCalendar.get(Calendar.DATE);
//        var receiptYear = receiptDateCalendarInstance.get(Calendar.YEAR);
//
//        if (isD2C) {
//            return currentMonth == receiptMonth && currentYear == receiptYear;
//        }
//
////      xử lý b2b2c cho xuất trước ngày 10 của tháng sau
//
//        if (currentYear == receiptYear) {
//            return receiptMonth == currentMonth || (receiptMonth + 1 == currentMonth && currentDate < 10);
//        }
//
//        if (currentYear == (receiptYear + 1)) {
//            return currentMonth == 0 && receiptMonth == 11 && currentDate < 10;
//        }
//
//        return false;

    }

    private boolean isByPassCheckPaymentDate(String invoiceRequestType, String goodCode) {
        return StringUtils.hasText(goodCode)
                ? goodCode.startsWith("POL@") && InvoiceRequestType.isByPassCheckPaymentDate(invoiceRequestType)
                : InvoiceRequestType.isByPassCheckPaymentDate(invoiceRequestType);
    }

    public boolean stringContainStringIgnoreCase(String sourceString, String searchStr) {
        return sourceString.toUpperCase().contains(searchStr.toUpperCase());
    }
//
//    public LinkedHashMap convertObjectToLinkedHashMap(Object object) {
//        LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
//
//        // Get all fields in the object
//        var fields = object.getClass().getDeclaredFields();
//
//        // Iterate through each field
//        for (Field field : fields) {
//            field.setAccessible(true);
//
//            try {
//                // Get the value of the field
//                Object value = field.get(object);
//
//                // Add the field name and value to the LinkedHashMap
//                linkedHashMap.put(field.getName(), value);
//            } catch (IllegalAccessException e) {
//                e.printStackTrace();
//            }
//        }
//
//        return linkedHashMap;
//    }
//
//    boolean checkExportable(PaymentBuyerDto paymentInvoice) {
//        if (StringUtils.hasText(paymentInvoice.getInvReqType())
//                && StringUtils.hasText(paymentInvoice.getAdjustedInvKey())
//                && InvoiceRequestType.ADJ_UNCHANGED_FEE.getValue().equals(paymentInvoice.getInvReqType())
//        ) {
//            var orgInvRequest = invoiceRequestRepo.findFirstByAccessCode(paymentInvoice.getAdjustedInvKey()).orElse(null);
//            if (orgInvRequest == null) return false;
//
//            var orgVnptInvInvoice = vnptInvInvoiceRepo.findAllByRequestIdIn(invoiceRequestRepo.findAllByPolNo(orgInvRequest.getPolNo())
//                            .stream()
//                            .filter(ir -> InvoiceRequestStatus.successExportedInvoice(ir.getStatus()))
//                            .map(InvoiceRequest::getId)
//                            .collect(Collectors.toList()))
//                    .stream()
//                    .sorted(Comparator.comparing(inv -> inv.getArisingDate().getEpochSecond(), Comparator.reverseOrder()))
//                    .findFirst()
//                    .orElse(null);
//            if (orgVnptInvInvoice == null) return false;
//
//            if (!orgVnptInvInvoice.getBuyer().equals(paymentInvoice.getInvoiceBuyerName())) {
//                return true;
//            }
//
//            if (!orgVnptInvInvoice.getCustAddress().equals(paymentInvoice.getInvoiceAddress())) {
//                return true;
//            }
//
//            return false;
//        }
//        return true;
//    }
}
