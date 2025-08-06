package vn.com.opes.policies.com;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.base.CaseFormat;
import com.google.i18n.phonenumbers.NumberParseException;
import com.google.i18n.phonenumbers.PhoneNumberUtil;
import com.google.i18n.phonenumbers.Phonenumber;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.tuple.Pair;
import org.springframework.util.StringUtils;
import vn.com.opes.integration.utils.DateTimeUtil;
import vn.com.opes.integration.utils.NumberUtil;
import vn.com.opes.integration.utils.StringUtil;
import vn.com.opes.policies.dao.dto.ApiFieldValueDto;
import vn.com.opes.policies.dao.dto.TempValueDto;
import vn.com.opes.policies.dao.enums.ContextMode;
import vn.com.opes.policies.dao.enums.DbType;
import vn.com.opes.policies.dao.enums.FieldType;
import vn.com.opes.policies.emb.EmbInstance;
import vn.com.opes.policies.emb.funcs.AbstractFunc;
import vn.com.opes.policies.emb.refs.ObjDateTime;
import vn.com.opes.policies.service.utilities.SalePlatformCryptoTokenHelper;

import javax.annotation.Nullable;
import javax.sql.rowset.serial.SerialClob;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.sql.Clob;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;


@Slf4j
public final class ConvertComponent {

    private static final String _TODAY = "TODAY";
    private static final String _NOW = "NOW";
    private static final String _defaultDateFormat = "dd-MM-yyyy HH:mm:ss";
    private static final String _hnDateTimeZoneIdString = "+07:00";

    public static ZoneId hnDateTimeZoneId() {
        return ZoneId.of(_hnDateTimeZoneIdString);
    }

    public static Long toThousandRoundDown(double value) {
        return (long) (Math.floor(value / 1000) * 1000);
    }

    public static Long toThousandRoundUp(double value) {
        return (long) (Math.ceil(value / 1000) * 1000);
    }

    public static Long toThousandRound(double value) {
        return (long) (Math.round(value / 1000) * 1000);
    }


//    public static void main(String[] args){
//        double check = 2812500*0.055;
//
////        double check = 11111.5;
//        long result = roundMoney(check);
//        long test = result;
//    }

    public static Long roundMoney(double value) {
        return Math.round(value);
    }

    public static String normalizeVehiclePlateNumber(String input) {
        return StringUtil.removeSpecialChar(input).toUpperCase();
    }

    public static String normalizePhoneNumber(String input) {
        String str = StringUtil.removeSpecialChar(input);
        if (StringUtils.hasText(str) && str.startsWith("84")) {
            return NumberUtil.ZERO + str.substring(2);
        }
        return str;
    }

    public static String normalizeVietName(String input) {
        String str = StringUtil.vietUpperString(input);
        if (StringUtils.hasText(str) && str.startsWith("84")) {
            return NumberUtil.ZERO + str.substring(2);
        }
        return str;
    }

    public static Pair<Object, String> convertValues(Object input, FieldType fieldType, EmbInstance embInstance) {
        Pair<Object, String> result = null;
        var value = (fieldType.getRefFunc() == null) ? input : fieldType.getRefFunc().invoke(input, embInstance);

        if (fieldType.isString()) {
            if (fieldType.isFormatEmail()) {
                String email = objToString(value, null).trim();
                if (StringUtil.isEmail(email)) {
                    result = Pair.of(email.toLowerCase(), null);
                } else {
                    result = Pair.of(null, email + " is not an email");
                }
            } else if (fieldType.isFormatPhone()) {
                String phone = objToString(value, null).trim();
                try {
                    Phonenumber.PhoneNumber numberProto = PhoneNumberUtil.getInstance().parse(phone, "VN");
                    if (PhoneNumberUtil.getInstance().isValidNumber(numberProto))
                        result = Pair.of(PhoneNumberUtil.getInstance().format(numberProto, PhoneNumberUtil.PhoneNumberFormat.NATIONAL)
                                        .replace(" ", ""),
                                null);
                    else
                        result = Pair.of(null, phone + " is not an valid phone number");
                } catch (NumberParseException e) {
//                    e.printStackTrace();
                    result = Pair.of(null, phone + " is not an valid phone number - " + e.getLocalizedMessage());
                }
            } else if (fieldType.isFormatVehiclePlatNoNormalize()) {
                result = Pair.of(normalizeVehiclePlateNumber(objToString(value, null)), null);
            } else if (fieldType.isFormatPhoneNormalize()) {
                result = Pair.of(normalizePhoneNumber(objToString(value, null)), null);
            } else if (fieldType.isFormatNameNormalize()) {
                result = Pair.of(normalizeVietName(objToString(value, null)), null);
            } else if (fieldType.isFormatUpperCase()) {
                result = Pair.of(objToString(value, null).toUpperCase(), null);
            } else if (fieldType.isFormatOnlyDate()) {
                result = Pair.of(objToString(value, "dd-MM-yyyy").toUpperCase(), null);
            } else if (fieldType.isFormatMoney()) {
                result = Pair.of(NumberUtil.readNumber(objToLong(value, 0L)).getFirst(), null);
            } else if (fieldType.isFormatMoneyWithCurrency()) {
                var arrSplit = fieldType.getFormat().split("\\.");
                var suffix = arrSplit[1];
                var formatted = String.format("%s %s", NumberUtil.readNumber(objToLong(value, 0L)).getFirst(), suffix);
                result = Pair.of(formatted, null);
            } else {
                result = Pair.of(objToString(value, null).trim(), null);
            }
        } else if (fieldType.isInteger()) {
            result = Pair.of(objToInteger(value, 0), null);
        } else if (fieldType.isBool()) {
            result = Pair.of(objToBool(value, null), null);
        } else if (fieldType.isFloat()) {
            result = Pair.of(objToFloat(value, 0F), null);
        } else if (fieldType.isLong()) {
            if (fieldType.isFormatToEpochSeconds()) {
                if (value instanceof Instant) {
                    result = Pair.of(((Instant) value).getEpochSecond(), null);
                } else {
                    result = Pair.of(objToLong(value, 0L), null);
                }
            } else {
                result = Pair.of(objToLong(value, 0L), null);
            }

        } else if (fieldType.isDouble()) {
            result = Pair.of(objToDouble(value, 0D), null);
        } else if (fieldType.isDate()) {
            if (value instanceof String) {
                if (_TODAY.equals(value)) {
                    result = Pair.of(ObjDateTime.date().getInstance(), null);
                } else if (_NOW.equals(value)) {
                    result = Pair.of(Instant.now(), null);
                } else {
                    result = Pair.of(objToDate(value, fieldType.getFormat()), null);
                }
            } else {
                result = Pair.of(objToDate(value, fieldType.getFormat()), null);
            }
        } else if (fieldType.isArray() || fieldType.isObject()) {
            result = Pair.of(value, null);
        }
        return result;
    }

    public static void applyFieldValue(ApiFieldValueDto fieldsDto, Object value, ContextMode mode, EmbInstance embInstance) {
        Pair<Object, String> result = convertValues(value, fieldsDto.getType(), embInstance);
        if (result != null) {
            fieldsDto.setValue(result.getLeft(), mode, embInstance);
            fieldsDto.setFormatError(result.getRight());
        }
    }


    public static void bindingListFieldValue(Map<String, ApiFieldValueDto> listFieldValue, Map<String, Object> data, ContextMode mode, EmbInstance embInstance) {
        listFieldValue.forEach((k, fieldsDto) -> {
            if (data.containsKey(fieldsDto.getName())) {
                fieldsDto.setFromRequest(true);
                Object val = data.get(fieldsDto.getName());
                if (val != null) {
                    ConvertComponent.applyFieldValue(fieldsDto, val, mode, embInstance);
                }
            } else {
                if (ContextMode.CHECK_PRICE == mode) {
                    Object value = fieldsDto.getDefaultValueCheckMode();
                    if (value == null)
                        value = fieldsDto.getDefaultValue();
                    data.put(fieldsDto.getName(), convertValues(value, fieldsDto.getType(), embInstance).getLeft());
                } else
                    data.put(fieldsDto.getName(), convertValues(fieldsDto.getDefaultValue(), fieldsDto.getType(), embInstance).getLeft());
            }

            if (fieldsDto.getValue() == null) {
                if (ContextMode.CHECK_PRICE == mode) {
                    if (fieldsDto.getDefaultValueCheckMode() != null) {
                        ConvertComponent.applyFieldValue(fieldsDto, fieldsDto.getDefaultValueCheckMode(), mode, embInstance);
                    }
                } else {
                    if (fieldsDto.getDefaultValue() != null) {
                        ConvertComponent.applyFieldValue(fieldsDto, fieldsDto.getDefaultValue(), mode, embInstance);
                    }
                }
            }
        });
    }

    public static String tableName(String name) {
        if (!StringUtils.hasText(name)) {
            return "";
        }
        if (name.contains(".")) {
            return name.split("\\.")[0];
        }
        return name;
    }

    public static String columnName(String name) {
        if (!StringUtils.hasText(name)) {
            return "";
        }
        if (name.contains(".")) {
            return name.split("\\.")[1];
        }
        return name;
    }

    public static String clobToString(Clob data) {
        StringBuilder sb = new StringBuilder();
        try {
            Reader reader = data.getCharacterStream();
            BufferedReader br = new BufferedReader(reader);

            String line;
            while (null != (line = br.readLine())) {
                sb.append(line);
            }
            br.close();
        } catch (SQLException | IOException e) {
            log.error("convert err", e);
        }
        return sb.toString();
    }

    public static Object stringToDBObj(boolean dbString, String value, DbType dbType, @Nullable String format) {
        if (dbType == DbType.VARCHAR2
                || dbType == DbType.VARCHAR
                || dbType == DbType.CHAR) {
            String temp = value;
            if (dbString) {
                if (temp.startsWith("'")) {
                    temp = temp.substring(1);
                }
                if (temp.endsWith("'")) {
                    temp = temp.substring(0, temp.length() - 1);
                }
            }

            return temp;
        } else if (dbType == DbType.DATE) {
            return instanceFromLocalString(value, StringUtils.hasText(format) ? format : _defaultDateFormat);
        } else if (dbType == DbType.NUMBER) {
            return stringToBigDecimal(value);
        } else if (dbType == DbType.FLOAT) {
            return stringToFloat(value);
        } else if (dbType == DbType.CLOB) {
            if (dbString) {
                try {
                    return value != null ? new SerialClob(
                            value.toCharArray()
                    ) : null;
                } catch (Exception throwables) {
                    throwables.printStackTrace();
                }
            }
            return value;
        }
        return null;
    }

    public static Object stringToDBObj(String value, DbType dbType, @Nullable String format) {
        return stringToDBObj(false, value, dbType, format);
    }

    //    public static Object stringToObj(String value, FieldType fieldType) {
//        Pair<Object,String> result = convertValues(value,fieldType);
//        if (result != null){
//            return result.getRight();
//        }
//        return null;
//    }
    public static void convertJsonObject(EmbInstance embInstance, Map<String, Object> docParams, Map<String, TempValueDto> maParams, int listSize) {
        maParams.forEach((k, value) -> {
            if (value.getMapper().hasChildren()) {
                Object obj = value.getValue();
                if (obj instanceof List) {
                    boolean isSetSortValue = false;
                    if (value.getMapper().getToType().isArraySort() && StringUtils.hasText(value.getMapper().getToType().getFormat())) {
                        isSetSortValue = true;
                        Collections.sort((List) obj, (o1, o2) -> {
                            var v1 = ((Map<String, TempValueDto>) o1).get(value.getMapper().getToType().getFormat());
                            var v2 = ((Map<String, TempValueDto>) o2).get(value.getMapper().getToType().getFormat());

                            if (v1 != null && v2 != null && v1.getValue() instanceof Comparable && v2.getValue() instanceof Comparable)
                                return ((Comparable) v1.getValue()).compareTo((Comparable) v2.getValue());
                            return 0;
                        });
                    }

                    List<Map<String, Object>> dataList = new ArrayList<>();
                    int size = ((List) obj).size();
                    for (int i = 0; i < size; i++) {
                        var e = ((List) obj).get(i);
                        Map<String, TempValueDto> maParamsChild = (Map<String, TempValueDto>) e;

                        if (isSetSortValue) {
                            int finalCnt = i;
                            maParamsChild.forEach((ck, cv) -> {
                                if (cv.getMapper().getToType().isSortValue()) {
                                    cv.setValue(String.valueOf(finalCnt + 1));
                                }
                            });
                        }

                        Map<String, Object> docParamsSub = new HashMap<>();
                        convertJsonObject(embInstance, docParamsSub, maParamsChild, size);
                        dataList.add(docParamsSub);
                    }

                    docParams.put(k, dataList);
                } else if (obj instanceof Map) {
                    Map<String, TempValueDto> maParamsChild = (Map<String, TempValueDto>) value.getValue();
                    Map<String, Object> docParamsSub = new HashMap<>();
                    convertJsonObject(embInstance, docParamsSub, maParamsChild, listSize);
                    docParams.put(k, docParamsSub);
                }

            } else {
                docParams.put(k, toJsonPureWithFormat(embInstance, value.getValue(), value.getDefaultValue(), value.getToType(), listSize));
            }
        });
    }

    public static Object toJsonPureWithFormat(EmbInstance embInstance, Object obj, String defaultValue, FieldType toType, int listSize) {
        if (obj == null) {
            if (StringUtils.hasText(defaultValue) && FieldType.DF_CURRENT_TIME.equals(defaultValue)) {
                return toJsonPureWithFormat(embInstance, Instant.now(), defaultValue, toType, listSize);
            }
            return defaultValue;
        } else if (toType.isFormatRefObj()) {
            return embInstance.getStringRefObj(toType.getFormat(), obj);
        } else if (toType.isFormatMoney()) {
            return NumberUtil.readNumber(objToLong(obj, 0L)).getFirst();
        } else if (toType.isFormatMoneyWithCurrency()) {
            var arrSplit = toType.getFormat().split("\\.");
            var suffix = arrSplit[1];
            return String.format("%s %s", NumberUtil.readNumber(objToLong(obj, 0L)).getFirst(), suffix);
        } else if (toType.isInteger()) {
            return NumberUtil.objToInteger(obj, 0);
        } else if (toType.isFloat()) {
            return objToLong(obj, 0L);
        } else if (toType.isBool()) {
            return NumberUtil.objToBool(obj, false);
        } else if (toType.isFormatMoneyText()) {
            String str = NumberUtil.readNumber(objToLong(obj, 0L)).getSecond();
            if (StringUtils.hasText(str)) {
                return str.substring(0, 1).toUpperCase() + str.substring(1);
            }
            return "";
        } else if (toType.isFormatRefFunc()) {
            AbstractFunc func = embInstance.createFunc(toType.getFormat());
            if (func != null) {
                Object newObjc = func.runWithValue(ConvertComponent.objToString(obj), listSize);
                return ConvertComponent.objToString(newObjc);
            }
            return ConvertComponent.objToString(obj);
        } else if (toType.isStringToObject()) {
            if (obj instanceof String) {
                var mapper = new ObjectMapper();
                try {
                    return mapper.readValue((String) obj, Object.class);
                } catch (Exception e) {
                }
            }
            return obj;

        } else if (obj instanceof Instant) {
            if (toType.isFormatHoursMinuteDate()) {
                ObjDateTime dateTime = ObjDateTime.of((Instant) obj);
                return dateTime.toHoursMinuteDate(null);
            } else if (toType.isFormatHoursMinuteDayMonthYear()) {
                ObjDateTime dateTime = ObjDateTime.of((Instant) obj);
                return dateTime.toHoursMinuteDayMonthYear(null);
            } else if (toType.isFormatDayMonthYear()) {
                ObjDateTime dateTime = ObjDateTime.of((Instant) obj);
                return dateTime.toDayMonthYear(null);
            } else if (toType.isDDMMYYYYSLASH()) {
                ObjDateTime dateTime = ObjDateTime.of((Instant) obj);
                return dateTime.toddMMyyyySlash();
            } else {
                return DateTimeUtil.toString((Instant) obj, toType.getFormat());
            }

        } else if (obj instanceof String) {
            if (toType.isFormatCertUrlString()) {
                return embInstance.certUrlString((String) obj);
            } else if (toType.isCarPlateNo()) {
                return StringUtil.formatVietPlatNoCar1((String) obj);
            }
            return (String) obj;
        }

        if (toType.isSalePlatformEncoded()) {
            return SalePlatformCryptoTokenHelper.encryptAes164(obj.toString());
        }

        if (toType.isSalePlatformEncodedUrl()) {
            return Base64.getUrlEncoder().withoutPadding()
                    .encodeToString((SalePlatformCryptoTokenHelper.encryptAes164(obj.toString()).getBytes(StandardCharsets.UTF_8)));
        }
        return obj + "";
    }

    public static BigDecimal stringToBigDecimal(String value) {
        if (StringUtils.hasText(value)) {
            if (value.contains(".")) {
                return BigDecimal.valueOf(objToDouble(value, 0D));
            }
            return BigDecimal.valueOf(objToLong(value, 0L));
        }
        return null;
    }

    public static Float stringToFloat(String value) {
        return objToFloat(value, 0F);
    }

    public static Integer objToInteger(Object value, Integer defaultVal) {
        if (value == null) {
            return defaultVal;
        } else {
            if (value instanceof String && (((String) value).equalsIgnoreCase("true") || ((String) value).equalsIgnoreCase("false"))) {
                return ((String) value).equals("true") ? 1 : 0;
            } else if (value instanceof Boolean) {
                return ((Boolean) value) ? 1 : 0;
            } else if (value instanceof Integer) {
                return (Integer) value;
            } else {
                try {
                    return Integer.parseInt(objToString(value, null));
                } catch (Exception ex) {
                    ex.printStackTrace();
                    return defaultVal;
                }
            }
        }
    }

    public static Float objToFloat(Object value, Float defaultVal) {
        if (value == null) {
            return defaultVal;
        } else {
            if (value instanceof Float) {
                return (Float) value;
            } else {
                try {
                    return Float.parseFloat(objToString(value, null));
                } catch (Exception ex) {
                    ex.printStackTrace();
                    return defaultVal;
                }
            }
        }
    }

    public static Boolean objToBool(Object value, Boolean defaultVal) {
        if (value == null) {
            return defaultVal;
        } else {
            if (value instanceof Boolean) {
                return (Boolean) value;
            } else {
                try {
                    var strValue = objToString(value, null).toLowerCase();
                    if ("1".equals(strValue)) {
                        return Boolean.TRUE;
                    } else if ("0".equals(strValue)) {
                        return Boolean.FALSE;
                    }
                    return Boolean.parseBoolean(strValue);
                } catch (Exception ex) {
                    ex.printStackTrace();
                    return defaultVal;
                }
            }
        }
    }

    public static Long objToLong(Object value, Long defaultVal) {
        if (value == null) {
            return defaultVal;
        } else {
            if (value instanceof String && (((String) value).equalsIgnoreCase("true") || ((String) value).equalsIgnoreCase("false"))) {
                return ((String) value).equals("true") ? 1L : 0L;
            } else if (value instanceof Boolean) {
                return ((Boolean) value) ? 1L : 0L;
            } else if (value instanceof Long) {
                return (Long) value;
            } else {
                try {
                    return Long.parseLong(objToString(value, null));
                } catch (Exception ex) {
                    ex.printStackTrace();
                    return defaultVal;
                }
            }
        }
    }

    public static Double objToDouble(Object value, Double defaultVal) {
        if (value == null) {
            return defaultVal;
        } else {
            if (value instanceof String && (((String) value).equalsIgnoreCase("true") || ((String) value).equalsIgnoreCase("false"))) {
                return ((String) value).equals("true") ? 1D : 0D;
            } else if (value instanceof Boolean) {
                return ((Boolean) value) ? 1D : 0D;
            } else if (value instanceof Double) {
                return (Double) value;
            } else {
                try {
                    return Double.parseDouble(objToString(value, null));
                } catch (Exception ex) {
                    ex.printStackTrace();
                    return defaultVal;
                }
            }
        }
    }

    public static Map<String, Object> makeCamelJson(Map obj, Map<String, String> convertorDictionary) {
        var body = new HashMap<String, Object>();
        obj.forEach((k, v) -> {
            var convertKey = snackToCamelCaseIfNeeded((String) k, convertorDictionary);
            if (v instanceof List) {
                body.put(convertKey, listCamelJson((List<Object>) v, convertorDictionary));
            } else if (v instanceof Map) {
                body.put(convertKey, mapCamelJson((Map) v, convertorDictionary));
            } else {
                body.put(convertKey, v);
            }
        });

        return body;
    }

    private static List<Object> listCamelJson(List<Object> json, Map<String, String> convertorDictionary) {
        var body = new ArrayList<>();
        json.forEach((v) -> {
            if (v instanceof Map) {
                body.add(mapCamelJson((Map) v, convertorDictionary));
            } else {
                body.add(v);
            }
        });

        return body;
    }

    private static Map<String, Object> mapCamelJson(Map json, Map<String, String> convertorDictionary) {
        var body = new HashMap<String, Object>();
        json.forEach((k, v) -> {
            var convertKey = snackToCamelCaseIfNeeded((String) k, convertorDictionary);
            if (v instanceof List) {
                body.put(convertKey, listCamelJson((List<Object>) v, convertorDictionary));
            } else {
                body.put(convertKey, v);
            }
        });

        return body;
    }

    private static String snackToCamelCaseIfNeeded(String input, Map<String, String> convertorDictionary) {
        var result = input;
        if (input.contains("_") || StringUtil.isAllUpperCase(input)) {
            result = snackToCamelCase(input);
        }
        if (!convertorDictionary.isEmpty() && convertorDictionary.containsKey(result)) {
            result = convertorDictionary.get(result);
        }
        return result;
    }

    public static String snackToCamelCase(String input) {
        return CaseFormat.UPPER_UNDERSCORE.to(CaseFormat.LOWER_CAMEL, input);
    }

    public static String objToString(Object obj) {
        return objToString(obj, null);
    }

    public static String objToString(Object obj, String format) {
        if (obj == null) {
            return "";
        } else if (obj instanceof String) {
            return (String) obj;
        } else if (obj instanceof Instant) {
            return instantToString((Instant) obj, format);
        }
        return obj.toString();
    }

    public static Instant instanceFromLocalString(String dateStr, String pattern) {
        if (!StringUtils.hasText(dateStr)) {
            return null;
        }
        if (dateStr.contains("T") && dateStr.contains("Z")) {
            return Instant.parse(dateStr);
        }


        try {
            Instant instant = null;
            ZoneId hnZoneId = hnDateTimeZoneId();
            var patternStr = pattern.replace('?', ' ');
            dateStr = dateStr.replace('?', ' ');

            if (pattern.contains("?")) {
                if (dateStr.contains(" ")) {
                    DateTimeFormatter format = DateTimeFormatter.ofPattern(patternStr)
                            .withZone(hnZoneId);
                    LocalDateTime localDate = LocalDateTime.parse(dateStr, format);
                    instant = localDate.atZone(hnZoneId).toInstant();
                } else {
                    DateTimeFormatter format = DateTimeFormatter.ofPattern(pattern.split("\\?")[0])
                            .withZone(hnZoneId);
                    LocalDateTime localDate = LocalDate.parse(dateStr, format).atStartOfDay();
                    instant = localDate.atZone(hnZoneId).toInstant();
                }
            } else {
                DateTimeFormatter format = DateTimeFormatter.ofPattern(patternStr)
                        .withZone(hnZoneId);

                LocalDateTime localDate;
                if (patternStr.contains("H") || patternStr.contains("mm")) {
                    localDate = LocalDateTime.parse(dateStr, format);
                } else {
                    localDate = LocalDate.parse(dateStr, format).atStartOfDay();
                }
                instant = localDate.atZone(hnZoneId).toInstant();
            }

            return instant;
        } catch (Exception ex) {
            ex.printStackTrace();
            return null;
        }
    }

    public static Instant objToDate(Object obj, String format) {
        if (obj instanceof Instant) {
            return (Instant) obj;
        }
        return instanceFromLocalString(objToString(obj, format), format);
    }


    public static String instantToString(Instant instant, String patternStr) {
        //@JsonFormat(pattern="dd-MM-yyyy HH:mm:ss", timezone = "GMT+07:00")
        if (instant == null) return "";
        try {
            String formatStr = StringUtils.hasText(patternStr) ? patternStr : _defaultDateFormat;
            ZoneId hnZoneId = hnDateTimeZoneId();
            DateTimeFormatter formater = DateTimeFormatter.ofPattern(formatStr)
                    .withZone(hnZoneId);
            LocalDateTime ldt = LocalDateTime.ofInstant(instant, hnZoneId);
//            LocalDate localDate = ldt.toLocalDate() ;
            return ldt.format(formater);
        } catch (Exception ex) {
            ex.printStackTrace();
            return "";
        }
    }
}
