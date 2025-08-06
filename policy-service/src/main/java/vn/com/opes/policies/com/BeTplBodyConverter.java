package vn.com.opes.policies.com;

import org.springframework.util.StringUtils;
import vn.com.opes.integration.utils.MapUtil;
import vn.com.opes.integration.utils.StringUtil;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class BeTplBodyConverter {
    private final static String package_type = "package_type";
    private final static String type_vehicle = "type_vehicle";
    private final static String aim_use = "aim_use";
    private final static String amount_seat = "amount_seat";
    private final static String payload_vehicle = "payload_vehicle";
    private final static String special_use = "special_use";


    private final static String package_typeValueCar = "Ô tô";
    private final static String package_typeValueMotor = "Xe máy";

    private final static String aim_useValueBusiness = "Kinh doanh";
    private final static String aim_useValueNoneBusiness = "Không kinh doanh";

    private static boolean package_type_isCar(Map<String,Object> body){
        var vType = ((String)body.get("package_type")).trim();
        if (package_typeValueCar.equals(vType)){
            return true;
        }

        return false;
    }


    private static String aim_use(Map<String,Object> body){
        var business = ((String) body.get("aim_use")).trim();
        if (aim_useValueBusiness.equals(business)){
            return OpesTplConst.V_USING_BUSINESS;
        }
        return OpesTplConst.V_USING_NONE_BUSINESS;
    }
    private static Integer amount_seat(Map<String,Object> body){
        return ConvertComponent.objToInteger(body.get("amount_seat"),-1);
    }



//    private final static String payload_vehicleValue3Under = "Dưới 3 tấn";
//    private final static String payload_vehicleValue3to8 = "Từ 3 - 8 tấn";
//    private final static String payload_vehicleValue9to15 = "Trên 8 - 15 tấn";
//    private final static String payload_vehicleValue15Over = "Trên 15 tấn";

//    public static void main(String[] args){
//        var test = StringUtil.getDigits("Trên 1,5 tấn");
//        var test2 = StringUtil.convertToFloat(test,0);
//    }

    private static Float payload_vehicle(Map<String,Object> body){
        var value = ((String) body.get("payload_vehicle")).trim();
        if (StringUtils.hasText(value)){
            return StringUtil.convertToFloat(StringUtil.getDigits(value),0f);
        }
//        if (payload_vehicleValue3Under.equals(value)){
//            return 2F;
//        }
//        else if (payload_vehicleValue3to8.equals(value)){
//            return 5F;
//        }
//        else if (payload_vehicleValue9to15.equals(value)){
//            return 10F;
//        }
//        else if (payload_vehicleValue15Over.equals(value)){
//            return 21F;
//        }
        return null;
    }



    private final static String special_useValueTaxi = "Xe taxi";
    private final static String special_useValueBus = "Xe buýt";
    private final static String special_useValueTruckRoMook = "Đầu kéo rơ-moóc";
    private final static String special_useValueTruckMoney = "Xe chở tiền";
    private final static String special_useValueAmbulance = "Xe cứu thương";
    private final static String special_useValueTruckOther = "Máy kéo - xe máy chuyên dùng";
    private final static String special_useValueCarSpec = "Xe ô tô chuyên dùng khác";

    private static String special_use(Map<String,Object> body){
        var value = ((String) body.get("special_use")).trim();
        if (special_useValueTaxi.equals(value)){
            return OpesTplConst.V_TYPE_TAXI;
        }
        else if (special_useValueBus.equals(value)){
            return OpesTplConst.V_TYPE_BUS;
        }
        else if (special_useValueTruckRoMook.equals(value)){
            return OpesTplConst.V_TYPE_TRUCK_ROMOOK;
        }
        else if (special_useValueTruckMoney.equals(value)){
            return OpesTplConst.V_TYPE_TRUCK_MONEY;
        }
        else if (special_useValueAmbulance.equals(value)){
            return OpesTplConst.V_TYPE_AMBULANCE;
        }
        else if (special_useValueTruckOther.equals(value)){
            return OpesTplConst.V_TYPE_TRACTOR_OTHER;
        }
        else if (special_useValueCarSpec.equals(value)){
            return OpesTplConst.V_TYPE_CAR_SPEC;
        }

        return null;
    }
    private final static String type_vehicleValueBike50CCUnder = "Từ 50cc trở xuống và xe máy điện";
    private final static String type_vehicleValueBike50CCOver = "Trên 50cc";
    private final static String type_vehicleValueBike3Wheel = "Xe 3 bánh";
    private final static String type_vehicleValueCar = "Chở người";
    private final static String type_vehicleValueCarPickup = "Pickup - Minivan";
    private final static String type_vehicleValueCarTruck = "Chở hàng";
    private final static String type_vehicleValueCarTruckSpec = "Xe chuyên dụng";

    private static String type_vehicle(Map<String,Object> body){

        var vSub =  special_use(body);
        if (vSub != null){
            return vSub;
        }

        var vType = ((String) body.get("type_vehicle")).trim();
        if (type_vehicleValueBike50CCUnder.equals(vType)){
            return OpesTplConst.V_TYPE_BIKE;
        }
        else if (type_vehicleValueBike50CCOver.equals(vType)){
            return OpesTplConst.V_TYPE_BIKEO50;
        }
        else if (type_vehicleValueBike3Wheel.equals(vType)){
            return OpesTplConst.V_TYPE_BIKE3;
        }
        else if (type_vehicleValueCar.equals(vType)){
            return OpesTplConst.V_TYPE_CAR;
        }
        else if (type_vehicleValueCarPickup.equals(vType)){
            return OpesTplConst.V_TYPE_PICKUP;
        }
        else if (type_vehicleValueCarTruck.equals(vType)){
            return OpesTplConst.V_TYPE_TRUCK;
        }

        return "";
    }

    public static Map<String,Object> convertCheckPrice(Map<String,Object> body){
        // {"durations": 12, "vehicleUsing": "BUSINESS", "vehicleType": "CAR", "vehicleSeatCount": 12, "vehicleWeight": 2000 }
        boolean isCar = package_type_isCar(body);
        Integer durations = 12;
        String vehicleUsing = aim_use(body);
        Integer vehicleSeatCount =  amount_seat(body);
        Float vehicleWeight =  payload_vehicle(body);
        String vehicleType = type_vehicle(body);

        return new HashMap<>(){{
            put("durations",durations);
            put("vehicleUsing",vehicleUsing);
            put("vehicleType",vehicleType);
            put("vehicleSeatCount",vehicleSeatCount);
            put("vehicleWeight",vehicleWeight);
        }};
    }


    public static List<String> missingKeySubmitOrder(Map<String,Object> body){
        return Stream.of(
                "aim_use",
                "package_type",
                "type_vehicle",
                "fee_with_vat",
                "start_date",
                "insuranced_name",
                "insuranced_phone",
                "insuranced_address",
                "buyer_name",
                "buyer_phone",
                "buyer_address"
        ).filter(e -> !body.containsKey(e)).collect(Collectors.toList());
    }


    public static Map<String, Object> convertOrder(Map<String,Object> body){
        Integer durations = 12;
        String vehicleUsing = aim_use(body);
        Integer vehicleSeatCount =  amount_seat(body);
        Float vehicleWeight =  payload_vehicle(body);
        String vehicleType = type_vehicle(body);

        Long premium = MapUtil.longVal("fee_with_vat", body);
        var dateStr = MapUtil.stringVal("start_date",body);
        var date = ConvertComponent.instanceFromLocalString(dateStr, "yyyy-M-d HH:mm:ss");
        String effectiveDate = ConvertComponent.instantToString(date,"dd-MM-yyyy");

        dateStr = MapUtil.stringVal("end_date",body);
        date = ConvertComponent.instanceFromLocalString(dateStr, "yyyy-M-d HH:mm:ss");
        String expireDate = ConvertComponent.instantToString(date,"dd-MM-yyyy");

        String ownerId = MapUtil.stringVal("insuranced_id",body);
        String ownerName = MapUtil.stringVal("insuranced_name",body);
        String ownerEmail = MapUtil.stringVal("insuranced_email",body);
        String ownerPhone = MapUtil.stringVal("insuranced_phone",body);
        String ownerAddress = MapUtil.stringVal("insuranced_address",body);
//        String ownerAddress = MapUtil.string("insuranced_address_detail",body);

        String buyerName = MapUtil.stringVal("buyer_name",body);
        String buyerEmail = MapUtil.stringVal("buyer_email",body);
        String buyerPhone = MapUtil.stringVal("buyer_phone",body);
        String buyerAddress = MapUtil.stringVal("buyer_address",body);
//        String buyerAddress = MapUtil.string("buyer_address_detail",body);


        String vehiclePlateNo = MapUtil.stringVal("vehicle_plate",body);
        String vehicleEngineNo = MapUtil.stringVal("vehicle_engine",body);
        String vehicleChassisNo = MapUtil.stringVal("chassis",body);
        Integer vehicleYear = MapUtil.intVal("year_manufacture",body);


        boolean exInvoice = false;
        if (body.containsKey("is_export_invoice") && body.get("is_export_invoice") instanceof Boolean){
            exInvoice = (Boolean) body.get("is_export_invoice");
        }

        // {
        // "paymentChannel": "ATM_CARD",
        // "effectiveDate": "2021-02-21T01:54:15.691Z","expireDate": "20-03-2022", "durations": 12,
        // "ownerName": "ownerName", "ownerAddress": "ownerAddress", "ownerEmail": "abc@opes.com.vn", "ownerId": "123", "ownerPhone": "12334",
        // "vehicleUsing": "BUSINESS", "vehicleType": "CAR", "vehicleBrand": "vehicleBrand", "vehicleModelCode": "vehicleModelCode",
        // "vehicleColor": "Red", "vehicleYear": 2000, "vehicleSeatCount": 12, "vehiclePlateNo": "120", "vehicleEngineNo": "vehicleEngineNo",
        // "vehicleChassisNo": "vehicleChassisNo", "vehicleCC": 2000, "vehicleWeight": 2000,
        // "buyerEmail": "demo@opes.com.vn", "buyerPhone": "buyerPhone", "buyerName": "buyerName",
        // "invoiceCompanyName": "companyName", "invoiceTaxCode": "taxCode", "invoiceAddress": "address", "invoiceIsCompany": true, "invoiceExport": true
        // }

        var beRequest = new HashMap<String,Object>(){{
            // pricing
            put("durations",durations);
            put("premium",premium);
            put("vehicleUsing",vehicleUsing);
            put("vehicleType",vehicleType);
            put("vehicleSeatCount",vehicleSeatCount);
            put("vehicleWeight",vehicleWeight);
            put("vehicleYear",vehicleYear);

            // owner
            put("effectiveDate", effectiveDate);
            put("expireDate", expireDate);
            put("ownerId", ownerId);
            put("ownerName", ownerName);
            put("ownerEmail", ownerEmail);
            put("ownerPhone", ownerPhone);
            put("ownerAddress", ownerAddress);

            // buyer
            put("buyerName", buyerName);
            put("buyerEmail", buyerEmail);
            put("buyerPhone", buyerPhone);
            put("buyerAddress", buyerAddress);
            // vehicle
            put("vehiclePlateNo", vehiclePlateNo);
            put("vehicleEngineNo", vehicleEngineNo);
            put("vehicleChassisNo", vehicleChassisNo);
        }};


        if (exInvoice){
            beRequest.put("invoiceExport",true);

            boolean invoiceIsCompany = body.containsKey("invoice_company_name")
                    || body.containsKey("tax_code")
                    || body.containsKey("invoice_address");
            beRequest.put("invoiceIsCompany",invoiceIsCompany);
            beRequest.put("invoiceEmail",body.get("invoice_email"));
            if (invoiceIsCompany){
                beRequest.put("invoiceTaxCode",body.get("tax_code"));
                beRequest.put("invoiceAddress",body.get("invoice_address"));
                beRequest.put("invoiceCompanyName",body.get("invoice_company_name"));
            }

        }


        return beRequest;
    }

}
