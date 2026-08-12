package vn.coopfood.kph.platform.catalog.imports;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFCell;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

/** Reads XLSX cells without routing identifiers through a floating-point value. */
@Component
public class CatalogImportXlsxParser {

	private static final int MAX_EXCEL_NUMERIC_DIGITS = 15;

	private final DataFormatter dataFormatter = new DataFormatter(Locale.ROOT);

	public CatalogImportParser.ParsedImport parse(byte[] bytes, int maxRows) {
		if (bytes == null || bytes.length == 0) {
			return CatalogImportParser.ParsedImport.batchError("EMPTY_FILE");
		}
		try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
			if (workbook.getNumberOfSheets() == 0) {
				return CatalogImportParser.ParsedImport.batchError("MISSING_SHEET");
			}
			XSSFSheet sheet = workbook.getSheetAt(0);
			List<List<CatalogImportParser.ImportCell>> records = new ArrayList<>();
			int columnCount = sheet.getRow(0) == null ? 0 : Math.max(0, sheet.getRow(0).getLastCellNum());
			for (int rowIndex = 0; rowIndex <= sheet.getLastRowNum(); rowIndex++) {
				Row row = sheet.getRow(rowIndex);
				int rowColumnCount = row == null ? 0 : Math.max(0, row.getLastCellNum());
				columnCount = Math.max(columnCount, rowColumnCount);
				records.add(readRow(row, columnCount));
			}
			return new CatalogImportParser().parseXlsxRecords(records, maxRows);
		} catch (IOException | RuntimeException exception) {
			return CatalogImportParser.ParsedImport.batchError("XLSX_READ_ERROR");
		}
	}

	private List<CatalogImportParser.ImportCell> readRow(Row row, int columnCount) {
		List<CatalogImportParser.ImportCell> cells = new ArrayList<>();
		for (int columnIndex = 0; columnIndex < columnCount; columnIndex++) {
			Cell cell = row == null ? null : row.getCell(columnIndex, Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);
			cells.add(readCell(cell));
		}
		return cells;
	}

	private CatalogImportParser.ImportCell readCell(Cell cell) {
		if (cell == null || cell.getCellType() == CellType.BLANK) {
			return CatalogImportParser.ImportCell.plain("");
		}
		return switch (cell.getCellType()) {
			case STRING -> CatalogImportParser.ImportCell.plain(cell.getStringCellValue());
			case NUMERIC -> readNumericCell(cell);
			case FORMULA -> CatalogImportParser.ImportCell.invalid(
				"=" + cell.getCellFormula(), "FORMULA_CELL_NOT_ALLOWED");
			case ERROR -> CatalogImportParser.ImportCell.invalid(cell.toString(), "ERROR_CELL_NOT_ALLOWED");
			default -> CatalogImportParser.ImportCell.invalid(cell.toString(), "UNSUPPORTED_CELL_TYPE");
		};
	}

	private CatalogImportParser.ImportCell readNumericCell(Cell cell) {
		String rawValue = cell instanceof XSSFCell xssfCell ? xssfCell.getRawValue() : cell.toString();
		if (rawValue == null || rawValue.isBlank()) {
			return CatalogImportParser.ImportCell.invalid("", "NUMERIC_CELL_UNREADABLE");
		}
		String displayValue = dataFormatter.formatCellValue(cell);
		if (displayValue.matches(".*[eE].*")) {
			if (numericIntegerDigits(rawValue) > MAX_EXCEL_NUMERIC_DIGITS) {
				return CatalogImportParser.ImportCell.invalid(displayValue, "NUMERIC_PRECISION_LOSS");
			}
			return CatalogImportParser.ImportCell.invalid(displayValue, "SCIENTIFIC_NUMBER_NOT_ALLOWED");
		}
		if (displayValue.matches("[+-]?\\d+")) {
			String displayDigits = displayValue.startsWith("-") || displayValue.startsWith("+")
				? displayValue.substring(1) : displayValue;
			if (displayDigits.length() > MAX_EXCEL_NUMERIC_DIGITS) {
				return CatalogImportParser.ImportCell.invalid(displayValue, "NUMERIC_PRECISION_LOSS");
			}
			return CatalogImportParser.ImportCell.plain(displayValue);
		}
		if (rawValue.matches(".*[eE].*")) {
			return CatalogImportParser.ImportCell.invalid(rawValue, "SCIENTIFIC_NUMBER_NOT_ALLOWED");
		}
		String digits = rawValue.startsWith("-") || rawValue.startsWith("+")
			? rawValue.substring(1) : rawValue;
		String integerPart = digits.contains(".") ? digits.substring(0, digits.indexOf('.')) : digits;
		if (integerPart.length() > MAX_EXCEL_NUMERIC_DIGITS) {
			return CatalogImportParser.ImportCell.invalid(rawValue, "NUMERIC_PRECISION_LOSS");
		}
		if (digits.contains(".") && !digits.substring(digits.indexOf('.') + 1).matches("0+")) {
			return CatalogImportParser.ImportCell.invalid(rawValue, "NON_INTEGER_NUMERIC_CELL");
		}

		String exactValue = displayValue.matches("[+-]?\\d+") ? displayValue : rawValue;
		return CatalogImportParser.ImportCell.plain(exactValue);
	}

	private int numericIntegerDigits(String rawValue) {
		try {
			String integer = new BigDecimal(rawValue).toBigInteger().abs().toString();
			return integer.length();
		} catch (NumberFormatException exception) {
			return Integer.MAX_VALUE;
		}
	}
}
