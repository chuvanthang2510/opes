package vn.com.opes.utils;

import lombok.experimental.UtilityClass;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.springframework.util.StringUtils;

@UtilityClass
public class ExcelUtils {
    final DataFormatter dataFormatter = new DataFormatter();

    public String getCellValue(Row row, int idx) {
        var cell = row.getCell(idx, Row.MissingCellPolicy.CREATE_NULL_AS_BLANK);
        String value = null;
        if (cell.getCellType() == CellType.FORMULA) {
            switch (cell.getCachedFormulaResultType()) {
                case BOOLEAN:
                    value = String.valueOf(cell.getBooleanCellValue());
                    break;
                case NUMERIC:
                    value = String.valueOf(cell.getNumericCellValue());
                    break;
                case STRING:
                    value = String.valueOf(cell.getRichStringCellValue());
                    break;
            }
        } else {
            switch (cell.getCellType()) {
                case BOOLEAN:
                    value = String.valueOf(cell.getBooleanCellValue());
                    break;
                case NUMERIC:
                    value = String.valueOf(cell.getNumericCellValue());
                    break;
                case STRING:
                    value = String.valueOf(cell.getRichStringCellValue());
                    break;
            }
//            value = dataFormatter.formatCellValue(cell);
        }
        return StringUtils.hasText(value)
                ? value.equalsIgnoreCase("#N/A") ? null : value
                : null;
    }
}
