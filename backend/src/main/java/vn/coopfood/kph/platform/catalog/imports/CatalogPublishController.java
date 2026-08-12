package vn.coopfood.kph.platform.catalog.imports;

import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/catalog/imports")
public class CatalogPublishController {

	private final CatalogPublishService service;

	public CatalogPublishController(CatalogPublishService service) {
		this.service = service;
	}

	@PostMapping("/{batchId}/publish")
	public CatalogPublishResponse publish(@PathVariable UUID batchId) {
		return service.publish(batchId);
	}

	@ExceptionHandler(CatalogPublishService.CatalogPublishException.class)
	ResponseEntity<ErrorResponse> handlePublishError(CatalogPublishService.CatalogPublishException exception) {
		HttpStatus status = switch (exception.code()) {
			case "BATCH_NOT_FOUND" -> HttpStatus.NOT_FOUND;
			case "BATCH_NOT_PUBLISHABLE", "EMPTY_BATCH", "ROW_NOT_PUBLISHABLE", "INVALID_STAGING",
				"SUPPLIER_NAME_CONFLICT", "PRODUCT_IDENTITY_CONFLICT" -> HttpStatus.CONFLICT;
			default -> HttpStatus.INTERNAL_SERVER_ERROR;
		};
		return ResponseEntity.status(status).body(new ErrorResponse(exception.code(), exception.getMessage()));
	}

	record ErrorResponse(String code, String message) {
	}
}
