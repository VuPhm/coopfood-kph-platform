package vn.coopfood.kph.platform.catalog.imports;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class CatalogImportParserTests {

	private final CatalogImportParser parser = new CatalogImportParser();

	@Test
	void validFixtureTrimsHeaderAndPreservesIdentifierText() throws IOException {
		CatalogImportParser.ParsedImport parsed = parser.parse(resource("catalog/valid-identifiers.csv"));

		assertEquals(3, parsed.rows().size());
		assertTrue(parsed.batchMessages().isEmpty());
		assertEquals("0007", parsed.rows().get(0).normalizedPayload().get("supplierCode"));
		assertEquals("0890123456789", parsed.rows().get(0).normalizedPayload().get("barcode"));
		assertEquals("SKU-000042", parsed.rows().get(1).normalizedPayload().get("skuCode"));
	}

	@Test
	void conflictingBarcodeIsBatchAndRowError() throws IOException {
		CatalogImportParser.ParsedImport parsed = parser.parse(resource("catalog/conflicting-barcode.csv"));

		assertTrue(parsed.hasErrors());
		assertTrue(parsed.batchMessages().contains("BARCODE_CONFLICT"));
		assertTrue(parsed.rows().stream().allMatch(CatalogImportParser.ParsedRow::hasErrors));
	}

	@Test
	void missingRequiredHeaderIsReportedWithoutGuessing() {
		CatalogImportParser.ParsedImport parsed = parser.parse(
			("NCC,UPC,SKU,Tên sản phẩm\n0007,0890123456789,SKU-000042,Sản phẩm\n")
					.getBytes(StandardCharsets.UTF_8));

		assertTrue(parsed.hasErrors());
		assertTrue(parsed.batchMessages().contains("MISSING_REQUIRED_HEADER:supplierName"));
		assertTrue(parsed.rows().isEmpty());
	}

	@Test
	void duplicateRowWarnsAndMultipleSupplierBlocksPublish() {
		CatalogImportParser.ParsedImport parsed = parser.parse(
			("NCC,Tên NCC,UPC,SKU,Tên sản phẩm\n"
					+ "0007,NCC Demo,0890123456789,SKU-000042,Sản phẩm\n"
					+ "0007,NCC Demo,0890123456789,SKU-000042,Sản phẩm\n"
					+ "0008,NCC Khác,12345678901234,SKU-000042,Sản phẩm\n"
					+ "0009,NCC Thứ ba,12345678901235,SKU-000099,Sản phẩm khác\n"
					+ "0009,NCC Thứ ba,12345678901235,SKU-000099,Sản phẩm khác\n")
					.getBytes(StandardCharsets.UTF_8));

		assertTrue(parsed.hasErrors());
		assertTrue(parsed.batchMessages().contains("DUPLICATE_ROW"));
		assertTrue(parsed.batchMessages().contains("MULTIPLE_SUPPLIERS_FOR_SKU"));
		assertEquals("ERROR", parsed.rows().get(1).status());
		assertTrue(parsed.rows().get(1).messages().contains("DUPLICATE_ROW"));
		assertEquals("WARNING", parsed.rows().get(4).status());
		assertTrue(parsed.rows().get(2).hasErrors());
	}

	private byte[] resource(String path) throws IOException {
		try (InputStream stream = getClass().getClassLoader().getResourceAsStream(path)) {
			if (stream == null) {
				throw new IOException("Fixture not found: " + path);
			}
			return stream.readAllBytes();
		}
	}
}
