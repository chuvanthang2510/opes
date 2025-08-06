package vn.com.opes.policies.com;

import org.apache.commons.lang3.tuple.Pair;
import org.springframework.util.StringUtils;
import vn.com.opes.policies.dao.dto.query.QConditionDto;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public final class ParserComponent {

    private static final String _addTimesRegex = "^([0-9])+:(Month|Day|Year|Hours)$";

    public static boolean matchAddTime(String value) {
        if (!StringUtils.hasText(value)) {
            return false;
        }
        return matcher(_addTimesRegex, value).find();
    }


    private static final String _fieldNameRegex = "\\$\\w+\\s*:";


    private static final String _fetchCauseRegex = "^\\$\\w+\\s*:=.*$";
    private static final String _valueFetchRegex = "=.*";

    private static final String _orderByCauseRegex = "^\\$\\w+\\s*:(asc|desc).*$";
    private static final String _valueOrderByRegex = ":(asc|desc)";


    private static final String _filterCauseRegex = "^\\(|\\$\\w+\\(.*\\)$";
    private static final String _queryCauseRegex = "^\\(|\\$\\w+\\s*:(=|>|<|!=|>=|<=|in|like|isNull|isNotNull|notIn).*(;|\\))$";
    private static final String _valueQueryRegex = ":(=|>|<|!=|>=|<=|in|like|isNull|isNotNull|notIn).*";
    private static final String _leadingQueryRegex = "\\s+\\w+\\s+(\\(|\\$)";
    private static final String _opIsNull = "isNull";
    private static final String _opIsNotNull = "isNotNull";
    private static final String _opLike = "like";
    private static final String _opIn = "in";
    private static final String _opNotIn = "notIn";
    private static final String _opEq = "=";
    private static final String _opDiff = "!=";
    private static final String _opLagerOrEq = ">=";
    private static final String _opSmallerOrEq = "<=";
    private static final String _opSmaller = "<";
    private static final String _opLager = ">";

    public static boolean isOpIn(String input) {
        return _opIn.equals(input);
    }


    public static Matcher matcher(String regex, String input) {
        Pattern rg = Pattern.compile(regex);
        return rg.matcher(input);
    }


    public static boolean filterIsMatched(String inputValue) {
        boolean check = matcher(_fieldNameRegex, inputValue).find();
//        if (check){
//            check = CharMatcher.is('(').countIn(inputValue) == CharMatcher.is(')').countIn(inputValue);
//        }
        return check;
    }


    public static boolean queryIsMatched(String inputValue) {
        boolean check = matcher(_queryCauseRegex, inputValue).find();
//        if (check){
//            check = CharMatcher.is('(').countIn(inputValue) == CharMatcher.is(')').countIn(inputValue);
//        }
        return check;
    }


    public static boolean isMatchedSelecting(String input){
        return StringUtils.hasText(input) && input.trim().startsWith("$") && input.trim().endsWith(")");
    }

    public static Map<String, Boolean> selectedJsonMap(String selecting){
        var temp = selecting.replace("$(","").replace(")","");
        var selectedJsonMap = Arrays.stream(temp.split(",")).collect(Collectors.toMap(String::trim, v -> true));
        if (!selectedJsonMap.containsKey("polSumId")){
            selectedJsonMap.put("polSumId",true);
        }
        if (!selectedJsonMap.containsKey("id")){
            selectedJsonMap.put("id",true);
        }

        return selectedJsonMap;
    }



    public static List<QConditionDto> makeQConditions(String input){
        var tempList = input.split(";");
        List<QConditionDto> result = new ArrayList<>();
        int i = 0;
        for(var it : tempList){
            var condition = queryCondition(i,it);
            if (condition != null){
                result.add(condition);
            }
            else{
                if (StringUtils.hasText(it)){
                    result.get(result.size()-1).setTailing(it);
                }
            }
            i++;
        }
        return result;
    }

    //($field1:=acb; and $field2:=1; and $field4:in(val1, val2)); or $field3:=28-11-2021 10:11:12;
    private static QConditionDto queryCondition(int index, String input) {
        Matcher fieldMatch = matcher(_fieldNameRegex, input);
        Matcher valueMatch = matcher(_valueQueryRegex, input);

        if (fieldMatch.find() && valueMatch.find()) {
            QConditionDto condition = new QConditionDto(index, input);
            Matcher leadingMatch = matcher(_leadingQueryRegex, input);
            String field = input.substring(fieldMatch.start() + 1, fieldMatch.end() - 1).trim();
            String value = input.substring(valueMatch.start() + 1, valueMatch.end()).trim();

            String operator;
            if (value.startsWith(_opLike)) {
                operator = _opLike;
            } else if (value.startsWith(_opIsNull)) {
                operator = _opIsNull;
            } else if (value.startsWith(_opIsNotNull)) {
                operator = _opIsNotNull;
            } else if (value.startsWith(_opIn)) {
                operator = _opIn;
            } else if (value.startsWith(_opEq)) {
                operator = _opEq;
            } else if (value.startsWith(_opNotIn)) {
                operator = _opNotIn;
            } else if (value.startsWith(_opDiff)) {
                operator = _opDiff;
            } else if (value.startsWith(_opLagerOrEq)) {
                operator = _opLagerOrEq;
            } else if (value.startsWith(_opSmallerOrEq)) {
                operator = _opSmallerOrEq;
            } else if (value.startsWith(_opLager)) {
                operator = _opLager;
            } else if (value.startsWith(_opSmaller)) {
                operator = _opSmaller;
            } else {
                operator = "";
            }

            condition.setFieldName(field);
            condition.setOperator(operator);
            if (_opIsNotNull.equals(operator)) {
                condition.setNoneOperator(true);
                condition.setDirectValue(true);
                condition.setStrValue(value.replace(operator, "IS NOT NULL").trim());
            } else if (_opIsNull.equals(operator)) {
                condition.setNoneOperator(true);
                condition.setDirectValue(true);
                condition.setStrValue(value.replace(operator, "IS NULL").trim());
            }else if (_opNotIn.equals(operator)) {
                condition.setStrValue(value.replace(operator, "").trim());
                condition.setOperator("NOT IN");
            }
            else {
                condition.setStrValue(value.replace(operator, "").trim());
            }

            if (leadingMatch.find()) {
                var temp = input.substring(leadingMatch.start(), leadingMatch.end()).trim().replace("$","");
                condition.setLeading(temp);
            }
            return condition;
        }

        return null;
    }

    public static Pair<String, String> orderByClauseMatched(String inputValue) {
        String input = inputValue.trim();
        Pattern regex = Pattern.compile(_orderByCauseRegex);
        if (regex.matcher(input).find()) {
            Matcher fieldMatch = matcher(_fieldNameRegex, input);
            Matcher valueMatch = matcher(_valueOrderByRegex, input);
            if (fieldMatch.find() && valueMatch.find()) {
                String field = input.substring(fieldMatch.start() + 1, fieldMatch.end() - 1).trim();
                String value = input.substring(valueMatch.start() + 1, valueMatch.end()).trim();
                return Pair.of(field, value);
            }
        }
        return null;
    }

    public static Pair<String, String> fetchClauseMatched(String inputValue) {
        String input = inputValue.trim();
        Pattern regex = Pattern.compile(_fetchCauseRegex);
        if (regex.matcher(input).find()) {
            Matcher fieldMatch = matcher(_fieldNameRegex, input);
            Matcher valueMatch = matcher(_valueFetchRegex, input);
            if (fieldMatch.find() && valueMatch.find()) {
                String field = input.substring(fieldMatch.start() + 1, fieldMatch.end() - 1).trim();
                String value = input.substring(valueMatch.start() + 1, valueMatch.end()).trim();
                return Pair.of(field, value);
            }
        }
        return null;
    }

}
