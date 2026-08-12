package vn.coopfood.kph.platform.catalog.lookup;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/catalog")
public class CatalogLookupController {

	private final CatalogLookupService service;

	public CatalogLookupController(CatalogLookupService service) {
		this.service = service;
	}

	@GetMapping("/lookup")
	public CatalogLookupResponse lookup(@RequestParam String barcode) {
		return service.lookup(barcode);
	}

	@ExceptionHandler(CatalogLookupService.CatalogLookupException.class)
	ResponseEntity<CatalogLookupResponse> handleLookupError(CatalogLookupService.CatalogLookupException exception) {
		return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
			.body(new CatalogLookupResponse("error", exception.barcode(), null));
	}
}
