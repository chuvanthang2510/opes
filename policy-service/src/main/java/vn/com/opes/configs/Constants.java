package vn.com.opes.configs;

public final class Constants {
    public static final String USER_TYPE = "type";
    public static final String USER_ID = "userId";
    public static final String NO_CLI_ID = "no_id";
    public static final String MOBILE_CHANNEL = "MOBILE";
    public static final String WEB_CHANNEL = "WEB";

    public static final String SYSTEM_ACCOUNT = "system";
    public static final String ANONYMOUS_USER = "anonymoususer";


    public static final String SPRING_PROFILE_DEVELOPMENT = "dev";
    public static final String SPRING_PROFILE_TEST = "test";
    public static final String SPRING_PROFILE_PRODUCTION_A = "aprod";
    public static final String SPRING_PROFILE_PRODUCTION_B = "bprod";


    public static final String CONFIG_KEY_VALUE_PAYMENT_RECEIVE_ALERT = "PAYMENT_RECEIVE_ALERT";
    public static final String CONFIG_KEY_VALUE_SOFT_CHECK_INVALID_ALERT = "SOFT_CHECK_INVALID_ALERT";
    public static final String CONFIG_KEY_VALUE_REQUEST_FAILURE_ALERT = "REQUEST_FAILURE_ALERT";

    public static final String  PROG_SEABANK_PA = "PROG_SEABANK_PA";
    public static final String  PROG_VPB_MARATHON_PA = "PROG_VPB_MARATHON_PA";

    public static final Boolean allowCFECRLRunning = true;

    public static final String  PROG_BE_TRIP = "BE TRIP V3";

    public static final String PROG_GSM_TRIP_PA = "PROG_GSM_TRIP_PA";


    public static boolean isProdFromSeaBankApi(String progCode) {
        return progCode.equalsIgnoreCase(PROG_SEABANK_PA) || progCode.equalsIgnoreCase(PROG_VPB_MARATHON_PA);
    }
}
