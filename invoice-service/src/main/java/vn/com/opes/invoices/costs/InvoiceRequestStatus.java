package vn.com.opes.invoices.costs;

import lombok.Getter;
import org.springframework.util.StringUtils;

import java.util.Set;

public final class InvoiceRequestStatus {
    public static final String topic_invoice_internal_gov_inform = "invoice_internal_gov_inform";
    public static final String topic_invoice_internal_submission = "invoice_internal_submission";
    public static final String topic_invoice_internal_export = "invoice_internal_export";
    public static final String topic_invoice_internal_export_gov = "invoice_internal_export_gov";
    public static final String topic_invoice_internal_download_pdf = "invoice_internal_download_pdf";
    public static final String topic_invoice_internal_send_email = "invoice_internal_send_email";
    public static final String topic_invoice_internal_download_pdf_recover = "invoice_internal_download_pdf_recover";

    @Getter
    public static final class StatusExeConfig{
        private final String kafkaTopic;
        private final Set<String> checkingStatus;
        private final String workingStatus;
        private final String failKafkaStatus;

        public Set<String> allWorkingStatus(){
            return Set.of(workingStatus,failKafkaStatus);
        }

        public boolean isWorkingStatus(String status){
            return workingStatus.equals(status) || failKafkaStatus.equals(status);
        }

        public StatusExeConfig(String kafkaTopic, Set<String> checkingStatus, String workingStatus, String failKafkaStatus) {
            this.kafkaTopic = kafkaTopic;
            this.checkingStatus = checkingStatus;
            this.workingStatus = workingStatus;
            this.failKafkaStatus = failKafkaStatus;
        }
    }

    // receive request to export invoice STATUS
    // ------------------------------------------------------------------------------------
    public static final String PENDING = "PENDING";
    public static final String PENDING_ERROR = "PENDING-ERROR"; // input data error
    // recover and checking status
    public static final String SUBMISSION_WAITING = "SUBMISSION-WAITING";  // there are some reason that will be rerun submission
    public static final String SUBMISSION_PROCESSING = "SUBMISSION-PROCESSING";  // there are some reason that will be rerun submission
    public static final String SUBMISSION_FAIL_KK = "SUBMISSION-FAIL-KK";  // there are some reason that will be rerun submission
    public static final String ON_HOLD_TO_CHECK = "ON-HOLD-TO-CHECK";
    public static final String SUBMISSION_ERROR = "SUBMISSION-ERROR";

    // main status
    public static final String READY_TO_SUBMIT = "READY-TO-SUBMIT"; // submit success -> ready to export
    public static final String EXPORT_WAITING = "EXPORT-WAITING"; // re-run to export

    // export invoice to vnpt STATUS
    // ------------------------------------------------------------------------------------
    public static final String EXPORT_PROCESSING = "EXPORT-PROCESSING";
    public static final String EXPORT_FAIL_KK = "EXPORT-FAIL-KK"; // could not send message to kafka
    public static final String EXPORT_DISALLOWED = "EXPORT-DISALLOWED";
    public static final String PROG_CODE_DISALLOWED = "PROG-CODE-DISALLOWED";
    public static final String EXPORT_DONE = "EXPORT-DONE";
    public static final String EXPORT_ERROR = "EXPORT-ERROR";
    public static final String EXPORT_ERROR_DOUBLE_KEY = "EXPORT-ERROR-DOUBLE-KEY"; // there are more than one invoice hashKey - stop export

    // check invoice status with government
    // ------------------------------------------------------------------------------------
    public static final String EXPORT_GOV_PROCESSING = "EXPORT-GOV-PROCESSING";
    public static final String EXPORT_GOV_FAIL_KK = "EXPORT-GOV-FAIL-KK"; // could not send message to kafka
    public static final String EXPORT_GOV_DONE = "EXPORT-GOV-DONE";
    public static final String EXPORT_GOV_ERROR = "EXPORT-GOV-ERROR";

    // send invoice to vnpt buyer
    // ------------------------------------------------------------------------------------
    public static final String EMAIL_PROCESSING = "EMAIL-PROCESSING";
    public static final String EMAIL_FAIL_KK = "EMAIL-FAIL-KK"; // could not send message to kafka
    public static final String EMAIL_DONE = "EMAIL-DONE";
    public static final String EMAIL_ERROR = "EMAIL-ERROR";

    // gov inform invoices.
    // ------------------------------------------------------------------------------------
    public static final String GOV_INFORM_PROCESSING = "GOV-INFORM-PROCESSING";  // there are some reason that will be rerun submission
    public static final String GOV_INFORM_FAIL_KK = "GOV-INFORM-FAIL-KK";  // there are some reason that will be rerun submission


    // cancel or delete invoice
    // ------------------------------------------------------------------------------------
    public static final String CANCEL_PROCESSING = "CANCEL-PROCESSING"; // input data error
    public static final String CANCEL_DONE = "CANCEL-DONE"; // input data error
    public static final String CANCEL_GOV_DONE = "CANCEL-GOV-DONE"; // input data error
    public static final String DELETE = "DELETE"; // input data error

    @Getter
    private static final StatusExeConfig statusGovInforms = new StatusExeConfig(
            topic_invoice_internal_gov_inform,
            Set.of(READY_TO_SUBMIT),
            GOV_INFORM_PROCESSING,
            GOV_INFORM_FAIL_KK
    );

    @Getter
    private static final StatusExeConfig statusSubmission = new StatusExeConfig(
            topic_invoice_internal_submission,
            Set.of(SUBMISSION_WAITING),
            SUBMISSION_PROCESSING,
            SUBMISSION_FAIL_KK
    );

    @Getter
    private static final StatusExeConfig statusExport = new StatusExeConfig(
            topic_invoice_internal_export,
            Set.of(READY_TO_SUBMIT,EXPORT_WAITING),
            EXPORT_PROCESSING,
            EXPORT_FAIL_KK
    );

    @Getter
    private static final StatusExeConfig statusGov = new StatusExeConfig(
            topic_invoice_internal_export_gov,
            Set.of(EXPORT_DONE),
            EXPORT_GOV_PROCESSING,
            EXPORT_GOV_FAIL_KK
    );


    @Getter
    private static final StatusExeConfig statusAlert = new StatusExeConfig(
            topic_invoice_internal_send_email,
            Set.of(EXPORT_GOV_DONE),
            EMAIL_PROCESSING,
            EMAIL_FAIL_KK
    );

    @Getter
    private static final StatusExeConfig statusDownloadFile = new StatusExeConfig(
            topic_invoice_internal_download_pdf,
            Set.of(EXPORT_GOV_DONE, EMAIL_DONE),
            null,
            null
    );

    
    public static StatusExeConfig getExeChecking(String status){
        if (statusSubmission.checkingStatus.contains(status)){
            return statusSubmission;
        }
        else if (statusExport.checkingStatus.contains(status)){
            return statusExport;
        }
        else if (statusGov.checkingStatus.contains(status)){
            return statusGov;
        }
        else if (statusAlert.checkingStatus.contains(status)){
            return statusAlert;
        }
        return null;
    }

    public static StatusExeConfig getExeWorking(String status){
        if (statusSubmission.allWorkingStatus().contains(status)){
            return statusSubmission;
        }
        else if (statusExport.allWorkingStatus().contains(status)){
            return statusExport;
        }
        else if (statusGov.allWorkingStatus().contains(status)){
            return statusGov;
        }
        else if (statusAlert.allWorkingStatus().contains(status)){
            return statusAlert;
        }
        return null;
    }

    public static boolean successExportedInvoice(String invStatus) {
        return EXPORT_DONE.equals(invStatus)
                || EXPORT_GOV_DONE.equals(invStatus)
                || EXPORT_GOV_PROCESSING.equals(invStatus)
                || EMAIL_DONE.equals(invStatus)
                || EMAIL_ERROR.equals(invStatus);
    }
}
