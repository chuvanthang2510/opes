package vn.com.opes.policies.com;

import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;
import vn.com.opes.integration.utils.MapUtil;
import vn.com.opes.integration.utils.StringUtil;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


@Slf4j
public class LegacyMafcUtil {
    private static final int FULL_COLUMNS = 12;
    private final static String _custName = "custName";
    private final static String _custDob = "custDob";
    private final static String _custId = "custId";
    private final static String _custSex = "custSex";
    private final static String _custCountry = "custCountry";
    private final static String _custIdIssueDt = "custIdIssueDt";
    private final static String _custIdIssueDesc = "custIdIssueDesc";
    private final static String _polLoanContractNo = "polLoanContractNo";
    private final static String _polBeginDate = "polBeginDate";
    private final static String _polTenue = "polTenue";
    private final static String _polLoanAmt = "polLoanAmt";
    public final static String polInsuranceRate = "polInsuranceRate";

    public static String loanContractNo(Map<String, Object> request){
        return (String) request.get(_polLoanContractNo);
    }

    public static Map<String, Object> convertRequest(Map<String,Object> body) throws Exception{

        try {
            String inputData = (String)body.get("inputData");
            String[] inputArray = inputData.split("\\|");

            Map<String,Object> request = new HashMap<>();

            request.put(_custName, inputArray[0]);
            request.put(_custDob, inputArray[1]);
            request.put(_custId, inputArray[2]);
            String gender = inputArray[3];
            if (gender.equals("1")){
                request.put(_custSex, "M");
            }
            else if (gender.equals("0")){
                request.put(_custSex, "F");
            }
            else {
//            errorMessage = "cust sex is not correct!";
//            return false;
            }

            request.put(_custCountry, inputArray[4]);
            request.put(_custIdIssueDt, inputArray[5]);
            request.put(_custIdIssueDesc, inputArray[6]);
            request.put(_polLoanContractNo, inputArray[7]);
            request.put(_polBeginDate, inputArray[8]);
            request.put(_polTenue, inputArray[9]);
            request.put(_polLoanAmt, inputArray[10]);

            return request;
        }
        catch (Exception ex){
            throw ex;
        }

    }


    public static Map<String, Object> convertRequestV3(Map<String,Object> body) throws Exception{

        try {
            String inputData = (String)body.get("inputData");
            String[] inputArray = inputData.split("\\|");

            Map<String,Object> request = new HashMap<>();

            request.put(_custName, inputArray[0]);
            request.put(_custDob, inputArray[1]);
            request.put(_custId, inputArray[2]);
            String gender = inputArray[3];
            if (gender.equals("1")){
                request.put(_custSex, "M");
            }
            else if (gender.equals("0")){
                request.put(_custSex, "F");
            }
            else {
//            errorMessage = "cust sex is not correct!";
//            return false;
            }

            request.put(_custCountry, inputArray[4]);
            request.put(_custIdIssueDt, inputArray[5]);
            request.put(_custIdIssueDesc, inputArray[6]);
            request.put(_polLoanContractNo, inputArray[7]);
            request.put(_polBeginDate, inputArray[8]);
            request.put(_polTenue, inputArray[9]);
            request.put(_polLoanAmt, inputArray[10]);

            var len = inputArray.length;
            request.put(polInsuranceRate, inputArray[len - 1]);


            return request;
        }
        catch (Exception ex){
            throw ex;
        }

    }




    private final static List<String> mafeInsPersonRelation = new ArrayList<String>(){{
        add("Bên mua bảo hiểm");
        add("Vợ/ chồng");
        add("Bố ruột");
        add("Mẹ ruột");
        add("Bố chồng/ vợ");
        add("Mẹ chồng/ vợ");
        add("Con thứ 1");
        add("Con thứ 2");
        add("Con thứ 3");
        add("Con thứ 4");
    }};

    private final static Map<String,Integer> mafcRalationMapper = new HashMap<String,Integer>(){{
        put("BUYR",0);
        put("WFHB",1);
        put("FATH",2);
        put("MOTH",3);
        put("FALW",4);
        put("MOLW",5);
        put("CHD1",6);
        put("CHD2",7);
        put("CHD3",8);
        put("CHD4",9);
    }};


    private final static Map<String,Long> feeMapper = new HashMap<>(){{
        put("PKG_MAFC_PA_3",449000L);
        put("PKG_MAFC_PA_4",599000L);
        put("PKG_MAFC_PA_5",749000L);
        put("PKG_MAFC_PA_6",899000L);
        put("PKG_MAFC_PA_2",299000L);
    }};

    public static Long getFeeOfPkgCode(String code){
        return feeMapper.get(code);
    }

    public enum LegacyResponseCodeMAFCPA {
        SUCCESS (0, "Thành công"),
        ERROR_POLICY_EXISTENCE(1, "Đã tồn tại hợp đồng bảo hiểm"),
        ERROR_POLICY_OUTOF_AGE (2, "Độ tuổi không được tham gia bảo hiểm"),
        ERROR_POLICY_EXCEED_LOAN_PERIOD_AGE (3, "Thời hạn vay tối thiểu và Độ tuổi không được tham gia bảo hiểm (Tổng cộng trên 74 năm)"),
        ERROR_INVALID_PAN_ID(4, "Thiếu hoặc Sai số CMND"),
        ERROR_INVALID_GENDER(5, "Sai mã giới tính (0,1)"),
        ERROR_DATE_DISBURSE_TOO_OLD(6, "Thời gian giải ngân quá thời hạn được phép cấp bảo hiểm"),
        //        ERROR_DATE_MATURITY_INVALID("07", "Thời gian đáo hạn phải lớn hơn Thời gian giải ngân tối thiểu 01 tháng"), KHONG dung do doi tac KHONG gui ngay dao han ma gui thoi gian vay (months)
        ERROR_ALLPOLICY_EXCEED_MAX_COMPENSATION (8, "Từ chối cấp đơn do Khách hàng có nhiều HĐTD và HĐBH, Số tiền Quyền lợi bảo hiểm tạm tính bằng 0."),
        ERROR_ADDRESS_EMPTY (9, "Địa chỉ không có."),
        ERROR_WRONG_INSURANCES(10, "Sai mã bảo hiểm của người được bảo hiểm. (0,9)"),
        ERROR_WRONG_RELATION(11, "Sai quan hệ của người được bảo hiểm."),
        ERROR_WRONG_INSURANCE_AMOUNT(12, "Tổng số tiền bảo hiểm cho một người trên hệ thống đã vượt quá hạn mức cho phép."),
        ERROR_WRONG_INSURANCES_TOOMATCH(13, "Tối đa chỉ 6 người cho mỗi hợp đồng - bao gồmm cả bên mua"),
        ERROR_WRONG_INSURANCES_WRONG(14, "Gói bảo hiểm không khớp với số lượng người được bảo hiểm"),

        ERROR_INPUT_WRONG_PHONE(86, "Số điện thoại không hợp lệ: Di động 10 số, Cố định 11 số"),
        ERROR_INPUT_WRONG_CONTRACT_NO(87, "Sai mã hợp đồng tín dụng"),
        ERROR_INPUT_WRONG_NAME(88, "Sai tên khách hàng"),
        ERROR_INPUT_WRONG_ID_DATE(89, "Ngày cấp CMT/CCCD/Passport sai định dạng"),
        ERROR_INPUT_WRONG_DOB(90, "Ngày sinh nhật sai định dạng"),
        ERROR_INPUT_WRONG_TENURE(91, "Thời hạn vay phải lớn hơn 0"),
        ERROR_INPUT_WRONG_EFFECTIVE_DATE(911, "Ngày hiệu lực hợp đồng ngoài khoảng cho phép"),

        ERROR_INPUT_WRONG_DISBUR_DATE(930, "Lỗi thời gian giải ngân: null"),
        ERROR_INPUT_WRONG_DISBUR_AMOUNT(940, "Số tiền vay phải lớn hơn 0"),


        ERROR_DATABASE_CHECK (94, "Lỗi xử lý check database"),
        ERROR_INPUT_WRONG_JSONFORMAT (95, "Lỗi dữ liệu đầu vào không hợp khuôn dạng"),
        ERROR_DATABASE_UPDATE (96, "Lỗi xử lý update database"),
        ERROR_DATABASE_INSERT(97, "Lỗi xử lý insert database"),
        ERROR_AUTHEN(98, "Lỗi thông tin xác thực"),
        ERROR_INTERNAL(99, "Lỗi hệ thống"), // mọi lỗi không xác định còn lại
        ERROR_NOT_SUPPORT_API(100, "Lỗi methodId chưa hỗ trợ")
        ;

        private final int statusCode;
        private final String message;

        LegacyResponseCodeMAFCPA(int statusCode, String message) {
            this.statusCode= statusCode;
            this.message = message;
        }

        public boolean isSuccess() {return  SUCCESS.statusCode == statusCode; }

        public String getMessage() {
            return message;
        }

        public int getStatusCode () {
            return statusCode;
        }

        public String getStatusCodeString () {
            return statusCode < 10 ? "0"+statusCode : "" + statusCode;
        }

        @Override
        public String toString() {
            return statusCode + ": " + message;
        }
    }
    public static LegacyResponseCodeMAFCPA validateInputParameters(Map<String,Object> input){

        Map<String, Integer> relationCounter = new HashMap<>();
        LocalDate dateToday = LocalDate.now();
        LocalDateTime dateTimeToday = LocalDateTime.of(
                dateToday.getYear(),
                dateToday.getMonthValue(),
                dateToday.getDayOfMonth(),0,0,0
        );

        if(!StringUtils.hasText(MapUtil.stringVal("fullName",input))){
            return LegacyResponseCodeMAFCPA.ERROR_INPUT_WRONG_NAME; //
        }
        if(!input.containsKey("birthday")){
            return LegacyResponseCodeMAFCPA.ERROR_INPUT_WRONG_DOB;
        }
        if(!input.containsKey("effectiveDate")){
            return LegacyResponseCodeMAFCPA.ERROR_INPUT_WRONG_EFFECTIVE_DATE;
        }
        else{

            // validate effective date.
            int durationCheck = 2;

            DayOfWeek dayOfWeek = dateToday.getDayOfWeek();
            if (dayOfWeek == DayOfWeek.MONDAY || dayOfWeek == DayOfWeek.TUESDAY){
                durationCheck = 4;
            }

//            Instant minDay = Instant.ofEpochSecond(dateTimeToday.toEpochSecond(ZoneOffset.UTC) ).minus(
//                    durationCheck,
//                    ChronoUnit.DAYS
//            );

            LocalDateTime minDay = dateTimeToday.minusDays(durationCheck);
            LocalDateTime day = LocalDateTime.ofInstant(MapUtil.timeValString("effectiveDate",input, "dd-MM-yyyy HH:mm:ss"), ZoneOffset.systemDefault());

            log.info("effective policy min day : {}", minDay.toString());
            log.info("effective policy day: {}", day.toString());

            if(day.isBefore(minDay)){
                log.warn("Ngay hieu luc hđ ngoai khoang cho phep::: " + input.toString());
//                return LegacyResponseCodeMAFCPA.ERROR_INPUT_WRONG_EFFECTIVE_DATE;
            }
        }

        if (!StringUtil.regexValidateIdNumber(MapUtil.stringVal("idNumber",input)))
            return LegacyResponseCodeMAFCPA.ERROR_INVALID_PAN_ID;

        if(!StringUtils.hasText(MapUtil.stringVal("gender",input))){
            return LegacyResponseCodeMAFCPA.ERROR_INVALID_GENDER;
        }
        if(!StringUtils.hasText(MapUtil.stringVal("phone",input))){
            return LegacyResponseCodeMAFCPA.ERROR_INPUT_WRONG_PHONE;
        }

        if(!StringUtils.hasText(MapUtil.stringVal("address",input))){
            return LegacyResponseCodeMAFCPA.ERROR_ADDRESS_EMPTY;
        }

        var listInsurance = MapUtil.listJsonVal("insurances", input);
        if(listInsurance == null || listInsurance.isEmpty()){
            return LegacyResponseCodeMAFCPA.ERROR_WRONG_INSURANCES; //
        }
        else if(listInsurance.size() > 5){
            return LegacyResponseCodeMAFCPA.ERROR_WRONG_INSURANCES_TOOMATCH; //
        }
        else if(listInsurance.stream().anyMatch(e -> {
            boolean check = !e.containsKey("relation");
            if(!check){
                Integer relationIndex = mafcRalationMapper.get(MapUtil.stringVal("relation",e));
                check = (relationIndex == null || relationIndex < 1 || relationIndex > 9);
            }


            if(!check){
                // this mean there are 2 persons have same a relation ship with buyer.
                if(relationCounter.containsKey(MapUtil.stringVal("relation",e))){
                    check = true;
                }
                else{
                    relationCounter.put(MapUtil.stringVal("relation",e),1);
                }
            }
            return check;
        })){
            return LegacyResponseCodeMAFCPA.ERROR_WRONG_RELATION; //
        }



//        else if(data.getInsurances().stream().noneMatch(e -> (e.getRelation() == 0))){
//            return Constants.B2BErrorResponse.ERROR_WRONG_INSURANCES; //
//        }

        // validate age of buyer ...
        if(!input.containsKey("birthday")){
            return LegacyResponseCodeMAFCPA.ERROR_POLICY_OUTOF_AGE;
        }
        else {

            LocalDateTime minday = dateTimeToday.minusYears(65);
            LocalDateTime maxDay = dateTimeToday.minusYears(1);
            LocalDateTime day = LocalDateTime.ofInstant(MapUtil.timeValString("birthday",input, "dd-MM-yyyy HH:mm:ss"), ZoneOffset.systemDefault());

            log.info("buyer birthday min: {}", minday.toString());
            log.info("buyer birthday max: {}", maxDay.toString());
            log.info("buyer birthday: {}", day.toString());

            if(day.isBefore(minday)){
                return LegacyResponseCodeMAFCPA.ERROR_POLICY_OUTOF_AGE;
            }
            else if(day.isAfter(maxDay)){
                return LegacyResponseCodeMAFCPA.ERROR_POLICY_OUTOF_AGE;
            }
        }

        listInsurance.add(0, new HashMap<>(){{
            put("fullName",MapUtil.stringVal("fullName",input));
            put("relation","BUYR");
        }});

        return LegacyResponseCodeMAFCPA.SUCCESS;
    }
}
