//package vn.com.opes.invoices.utils;
//
//import lombok.experimental.UtilityClass;
//import org.apache.commons.lang3.RandomStringUtils;
//
//import java.time.LocalDateTime;
//import java.time.ZoneId;
//import java.time.format.DateTimeFormatter;
//
//@UtilityClass
//public class DocumentUtils {
//
////    public String generateUrlCertificateCode(String suffix) {
////        return generateFileCode(suffix) + ".pdf";
////    }
//
//    public String generateFileCode(String suffix) {
//        String var10000 = currentTimeString();
//        String localDatetime =  var10000 +"U02"+ suffix;
//        int length = 30 - localDatetime.length();
//        length = length < 0 ? 3 : length;
//        String generatedString = RandomStringUtils.random(length, true, false);
//        return localDatetime + generatedString.toUpperCase();
//    }
//
//    public String currentTimeString() {
//        DateTimeFormatter formater = DateTimeFormatter.ofPattern("yyMMddHHmmssSSS").withZone(ZoneId.of("Asia/Ho_Chi_Minh"));
//        return LocalDateTime.now().format(formater);
//    }
//}
