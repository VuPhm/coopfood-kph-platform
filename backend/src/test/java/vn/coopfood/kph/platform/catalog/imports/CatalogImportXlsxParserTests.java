package vn.coopfood.kph.platform.catalog.imports;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import org.apache.poi.ss.usermodel.FormulaError;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

class CatalogImportXlsxParserTests {

	private final CatalogImportXlsxParser parser = new CatalogImportXlsxParser();

	@Test
	void readsNumericAndTextIdentifiersWithoutFloatingPointNormalization() throws IOException {
		CatalogImportParser.ParsedImport parsed = parser.parse(workbookWithValidRows(), 10);

		assertEquals(2, parsed.rows().size());
		assertTrue(parsed.batchMessages().isEmpty());
		assertEquals("0007", parsed.rows().get(0).normalizedPayload().get("supplierCode"));
		assertEquals("0890123456789", parsed.rows().get(0).normalizedPayload().get("barcode"));
		assertEquals("12345678901234", parsed.rows().get(1).normalizedPayload().get("barcode"));
		assertEquals("SKU-000099", parsed.rows().get(1).normalizedPayload().get("skuCode"));
	}

	@Test
	void rejectsFormulaErrorAndPrecisionLossCellsByRow() throws IOException {
		CatalogImportParser.ParsedImport parsed = parser.parse(workbookWithUnsafeCells(), 10);

		assertEquals(3, parsed.rows().size());
		assertTrue(parsed.hasErrors());
		assertTrue(parsed.rows().get(0).messages().contains("FORMULA_CELL_NOT_ALLOWED:barcode"));
		assertTrue(parsed.rows().get(1).messages().contains("ERROR_CELL_NOT_ALLOWED:barcode"));
		assertTrue(parsed.rows().get(2).messages().contains("NUMERIC_PRECISION_LOSS:barcode"));
	}

	@Test
	void rejectsBatchThatExceedsConfiguredRowLimit() throws IOException {
		CatalogImportParser.ParsedImport parsed = parser.parse(workbookWithValidRows(), 1);

		assertTrue(parsed.hasErrors());
		assertEquals(java.util.List.of("MAX_ROWS_EXCEEDED:1"), parsed.batchMessages());
		assertTrue(parsed.rows().isEmpty());
	}

	private byte[] workbookWithValidRows() throws IOException {
		try (XSSFWorkbook workbook = new XSSFWorkbook()) {
			Sheet sheet = workbook.createSheet("Sheet1");
			addHeader(sheet, "Tên sản phẩm ");
			var first = sheet.createRow(1);
			first.createCell(0).setCellValue(7D);
			first.getCell(0).getCellStyle().setDataFormat(workbook.createDataFormat().getFormat("0000"));
			first.createCell(1).setCellValue("NCC Demo");
			first.createCell(2).setCellValue("0890123456789");
			first.createCell(3).setCellValue("SKU-000042");
			first.createCell(4).setCellValue("Sản phẩm 01");
			var second = sheet.createRow(2);
			second.createCell(0).setCellValue("0008");
			second.createCell(1).setCellValue("NCC Khác");
			second.createCell(2).setCellValue(12345678901234D);
			second.createCell(3).setCellValue("SKU-000099");
			second.createCell(4).setCellValue("Sản phẩm 02");
			return bytes(workbook);
		}
	}

	private byte[] workbookWithUnsafeCells() throws IOException {
		try (XSSFWorkbook workbook = new XSSFWorkbook()) {
			Sheet sheet = workbook.createSheet("Sheet1");
			addHeader(sheet, "Tên sản phẩm");
			for (int rowNumber = 1; rowNumber <= 3; rowNumber++) {
				var row = sheet.createRow(rowNumber);
				row.createCell(0).setCellValue("0007");
				row.createCell(1).setCellValue("NCC Demo");
				row.createCell(3).setCellValue("SKU-" + rowNumber);
				row.createCell(4).setCellValue("Sản phẩm " + rowNumber);
			}
			sheet.getRow(1).createCell(2).setCellFormula("1234567890123");
			sheet.getRow(2).createCell(2).setCellErrorValue(FormulaError.VALUE.getCode());
			sheet.getRow(3).createCell(2).setCellValue(1234567890123456D);
			return bytes(workbook);
		}
	}

	private void addHeader(Sheet sheet, String productNameHeader) {
		var header = sheet.createRow(0);
		header.createCell(0).setCellValue("NCC");
		header.createCell(1).setCellValue("Tên NCC");
		header.createCell(2).setCellValue("UPC");
		header.createCell(3).setCellValue("SKU");
		header.createCell(4).setCellValue(productNameHeader);
	}

	private byte[] bytes(Workbook workbook) throws IOException {
		try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
			workbook.write(output);
			return output.toByteArray();
		}
	}
}
