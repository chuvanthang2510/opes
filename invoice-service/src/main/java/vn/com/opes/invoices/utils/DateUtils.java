package vn.com.opes.invoices.utils;

import lombok.experimental.UtilityClass;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

@UtilityClass
public class DateUtils {

    public static final ZoneId ZONE_ID_HANOI = ZoneId.of("+07:00");
    public static final String CERTIFICATE_TIME_PATTERN = "HH:mm, dd/MM/yyyy";
    public static final String CERTIFICATE_DATE_PATTERN = "dd/MM/yyyy";

    public LocalDateTime convertStringToDateTime(String time, String patternStr) {
        if (StringUtils.isEmpty(time) || StringUtils.isEmpty(patternStr)) return null;

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern(patternStr).withZone(ZONE_ID_HANOI);
        return LocalDateTime.parse(time, formatter);
    }

    public Instant convertString(String time, String patternStr) {
        if (StringUtils.isEmpty(time) || StringUtils.isEmpty(patternStr)) return null;

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern(patternStr).withZone(ZONE_ID_HANOI);
        LocalDateTime ldt = LocalDateTime.parse(time, formatter);
        return ldt.toInstant(ZoneOffset.of("+07:00"));
    }

    public String convertInstant(Instant time, String patternStr) {
        if (time == null || StringUtils.isEmpty(patternStr)) return null;

        return DateTimeFormatter.ofPattern(patternStr).withZone(ZONE_ID_HANOI).format(time);
    }

    public String toHoursMinuteDate(Instant time) {
        if (time == null) return "";
        var dateTime = LocalDateTime.ofInstant(time, ZONE_ID_HANOI);
        return String.format("%02d giờ %02d phút, ngày %02d/%02d/%d", dateTime.getHour(), dateTime.getMinute(), dateTime.getDayOfMonth(), dateTime.getMonthValue(), dateTime.getYear());
    }

    public String currentTimeString() {
        DateTimeFormatter formater = DateTimeFormatter.ofPattern("yyMMddHHmmssSSS").withZone(ZONE_ID_HANOI);
        return LocalDateTime.now().format(formater);
    }
}
