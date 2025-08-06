package vn.com.opes.invoices.utils;

import lombok.experimental.UtilityClass;
import org.springframework.data.util.Pair;
import org.springframework.util.StringUtils;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@UtilityClass
public class NumberUtils {
    private static Snowflake snowflake = new Snowflake();

    public String uniqueKey() {
        return String.valueOf(snowflake.nextId());
    }

    public String convertMoneyText(Long amount) {
        String str = readNumber(amount).getSecond();
        if (StringUtils.hasText(str)) {
            return str.substring(0, 1).toUpperCase() + str.substring(1);
        }
        return "";
    }

    public static Integer objToInteger(Object value, Integer defaultVal) {
        if (value == null) {
            return defaultVal;
        } else {
            if (value instanceof Integer) {
                return (Integer) value;
            } else {
                try {
                    return Integer.parseInt(String.valueOf(value));
                } catch (Exception ex) {
                    return defaultVal;
                }
            }
        }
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

    public static final String ZERO = "0";
    static final String KHONG = "không";
    static final String MOT = "một";
    static final String HAI = "hai";
    static final String BA = "ba";
    static final String BON = "bốn";
    static final String NAM = "năm";
    static final String SAU = "sáu";
    static final String BAY = "bảy";
    static final String TAM = "tám";
    static final String CHIN = "chín";
    static final String LAM = "lăm";
    static final String LE = "lẻ";
    static final String MUOI = "mươi";
    static final String MUOIF = "mười";
    static final String MOTS = "mốt";
    static final String TRAM = "trăm";

    static final List<String> number = new ArrayList<String>() {{
        add(KHONG);
        add(MOT);
        add(HAI);
        add(BA);
        add(BON);
        add(NAM);
        add(SAU);
        add(BAY);
        add(TAM);
        add(CHIN);
    }};

    static final List<String> units = new ArrayList<String>() {{
        add("");
        add("nghìn");
        add("triệu");
        add("tỷ");
        add("nghìn tỷ");
        add("triệu tỷ");
        add("tỷ tỷ");
    }};


    static List<String> splitStringEvery(String s, int interval) {
        int arrayLength = s.length() / interval;

        List<String> result = new ArrayList<>();
        int j = 0;
        int lastIndex = arrayLength;


        for (int i = 0; i < lastIndex; i++) {
            result.add(s.substring(j, j + interval));
            j += interval;
        }
        return result;
    }

    static List<String> split(String str, int chunkSize) {
        int du = str.length() % chunkSize;
        //Nếu độ dài chuổi không phải bội số của chunkSize thì thêm # vào trước cho đủ.
        if (du != 0) {
            int count = chunkSize - du;
            for (int i = 0; i < count; i++) str = "#" + str;
        }
//    print("string: "+str);

        return splitStringEvery(str, chunkSize);
    }

    static int convertToInt(String val, int defaultVal) {
        try {
            return Integer.parseInt(val);
        } catch (Exception ignored) {
        }
        return defaultVal;
    }


    static List<String> read3Num(String input, int index) {
        List<String> kq = new ArrayList<>();
        String a = input;//.replaceAll("#", "");
        //int num = int.tryParse(a.replaceAll("#", ""));
        //if (num == null) return kq;

        String a1 = a.substring(0, 1);
        String a2 = a.substring(1, 2);
        String a3 = a.substring(2, 3);


        int hang_tram = (!a1.equals("#")) ? (convertToInt(a1, 0)) : 0;
        int hang_chuc = (!a2.equals("#")) ? (convertToInt(a2, -1)) : -1;
        int hang_dv = (!a3.equals("#")) ? (convertToInt(a3, -1)) : -1;


        //xét hàng trăm
        if (index > 0) {
            if (Integer.parseInt(a2) > 0 || Integer.parseInt(a3) > 0) {
                kq.add(number.get(hang_tram));
                kq.add(TRAM);
            }
            if (Integer.parseInt(a1) > 0 && Integer.parseInt(a2) == 0 && Integer.parseInt(a3) == 0) {
                kq.add(number.get(hang_tram));
                kq.add(TRAM);
            }
        } else {
            if ((hang_tram > 0)) {
                kq.add(number.get(hang_tram));
                kq.add(TRAM);
            }
        }


        //xét hàng chục
        switch (hang_chuc) {
            case -1:
                break;
            case 1:
                kq.add(MUOIF);
                break;
            case 0:
                if (hang_dv != 0) kq.add(LE);
                break;
            default:
                kq.add(number.get(hang_chuc));
                kq.add(MUOI);
                break;
        }


        //xét hàng đơn vị
        switch (hang_dv) {
            case -1:
                break;
            case 1:
                if ((hang_chuc != 0) && (hang_chuc != 1) && (hang_chuc != -1))
                    kq.add(MOTS);
                else kq.add(number.get(hang_dv));
                break;
            case 5:
                if ((hang_chuc != 0) && (hang_chuc != -1))
                    kq.add(LAM);
                else kq.add(number.get(hang_dv));
                break;
            case 0:
//                if (!StringUtils.isEmpty(hang_dv)) kq.add(number.get(hang_dv));
                break;
            default:
                kq.add(number.get(hang_dv));
                break;
        }
        return kq;
    }

    public static Pair<String, String> readNumber(Long number) {
        if (number == null) {
            _readNum("0");
        }
        return _readNum(String.valueOf(number));
    }

    public static Pair<String, String> readNumberClearZero(Long number) {
        if (number == null || number.equals(0L)) {
            return Pair.of("", "");
        }
        return _readNum(String.valueOf(number));
    }


    static Pair<String, String> _readNum(String a) {
        if (a.equals("0")) {
            return Pair.of(a, number.get(0));
        } else {
            List<String> kq = new ArrayList<>();

            //Cắt chuổi string chử số ra thành các chuổi nhỏ 3 chử số
            List<String> list3Number = split(a, 3);
            String display = String.join(".", list3Number).replace("#", "");

            int numLength = list3Number.size() - 1;
            for (int i = 0; i <= numLength; i++) {
                List<String> check = read3Num(list3Number.get(i), i);
                boolean added = check.size() > 0;
                if (added && check.size() == 1) {
                    added = !check.get(0).equals(KHONG);
                }

                if (added) {
                    kq.addAll(check);
                    int inUnit = numLength - i;
                    if (inUnit > 0) {
                        kq.add(units.get(inUnit));
                    }
                }
            }

            return Pair.of(display, String.join(" ", kq));
        }
    }

    public String formatNumber(double number) {
//        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.forLanguageTag("vi"));
        DecimalFormat myFormatter = new DecimalFormat("#,###");
        return myFormatter.format(number);
    }

    public String formatDistance(Double num) {
        return Optional.ofNullable(num).map(v -> new DecimalFormat("#.#").format(v)).orElse(null);
    }
}
