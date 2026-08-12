package vn.coopfood.kph.platform.catalog.lookup;

public record CatalogLookupResponse(
	String status,
	String barcode,
	Product product) {

	public record Product(
		String barcode,
		String skuCode,
		String productName,
		String supplierCode,
		String supplierName) {
	}
}
