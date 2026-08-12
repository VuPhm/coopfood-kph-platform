package vn.coopfood.kph.platform.catalog.imports;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/admin/catalog/imports")
public class CatalogImportPreviewController {

	private final CatalogImportPreviewService service;

	public CatalogImportPreviewController(CatalogImportPreviewService service) {
		this.service = service;
	}

	@PostMapping(value = "/preview", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public CatalogImportPreview preview(@RequestPart("file") MultipartFile file) {
		return service.preview(file);
	}

	@ExceptionHandler(CatalogImportPreviewService.CatalogImportPreviewException.class)
	ResponseEntity<ErrorResponse> handleInvalidImport(CatalogImportPreviewService.CatalogImportPreviewException exception) {
		return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ErrorResponse("INVALID_IMPORT", exception.getMessage()));
	}

	record ErrorResponse(String code, String message) {
	}
}
