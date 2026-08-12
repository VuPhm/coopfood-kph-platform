package vn.coopfood.kph.platform.catalog.lookup;

import org.springframework.dao.DataAccessException;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class CatalogLookupService {

	private final JdbcTemplate jdbcTemplate;

	public CatalogLookupService(JdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
	}

	public CatalogLookupResponse lookup(String barcode) {
		try {
			CatalogLookupResponse.Product product = jdbcTemplate.queryForObject(
				"SELECT pb.barcode, p.sku_code, p.product_name, s.supplier_code, s.supplier_name "
						+ "FROM product_barcodes pb "
						+ "JOIN products p ON p.id = pb.product_id AND p.catalog_version_id = pb.catalog_version_id "
						+ "JOIN catalog_versions cv ON cv.id = p.catalog_version_id "
						+ "JOIN product_suppliers ps ON ps.product_id = p.id "
						+ "AND ps.catalog_version_id = p.catalog_version_id AND ps.is_primary "
						+ "JOIN suppliers s ON s.id = ps.supplier_id "
						+ "AND s.catalog_version_id = p.catalog_version_id "
						+ "WHERE cv.is_current AND p.active AND pb.active AND pb.barcode = ?",
				(resultSet, rowNumber) -> new CatalogLookupResponse.Product(
					resultSet.getString("barcode"), resultSet.getString("sku_code"), resultSet.getString("product_name"),
					resultSet.getString("supplier_code"), resultSet.getString("supplier_name")), barcode);
			return new CatalogLookupResponse("found", barcode, product);
		} catch (EmptyResultDataAccessException exception) {
			return new CatalogLookupResponse("not-found", barcode, null);
		} catch (DataAccessException exception) {
			throw new CatalogLookupException(barcode, exception);
		}
	}

	public static class CatalogLookupException extends RuntimeException {
		private final String barcode;

		public CatalogLookupException(String barcode, Throwable cause) {
			super(cause);
			this.barcode = barcode;
		}

		public String barcode() {
			return barcode;
		}
	}
}
