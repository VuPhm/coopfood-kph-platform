package vn.coopfood.kph.platform.kph;

import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import tools.jackson.databind.ObjectMapper;
import vn.coopfood.kph.platform.identity.AuthenticatedUser;

@RestController
@RequestMapping("/api/stores/{storeId}/kph")
public class KphController {

	private final KphService service;
	private final ObjectMapper objectMapper;

	public KphController(KphService service, ObjectMapper objectMapper) {
		this.service = service;
		this.objectMapper = objectMapper;
	}

	@GetMapping
	public List<KphService.KphResponse> list(@PathVariable UUID storeId, @AuthenticationPrincipal AuthenticatedUser actor) {
		return service.list(storeId, actor);
	}

	@PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public KphService.KphResponse create(@PathVariable UUID storeId, @AuthenticationPrincipal AuthenticatedUser actor,
		@RequestPart("payload") String payload, @RequestPart(value = "photos", required = false) List<MultipartFile> photos) {
		try {
			return service.create(storeId, actor, objectMapper.readValue(payload, KphService.CreateKphRequest.class), photos);
		} catch (tools.jackson.core.JacksonException exception) {
			throw new KphException("KPH_PAYLOAD_INVALID", "Payload phiếu KPH không hợp lệ", exception);
		}
	}

	@PostMapping(path = "/invalidate", consumes = MediaType.APPLICATION_JSON_VALUE)
	public List<KphService.KphResponse> invalidate(@PathVariable UUID storeId,
		@AuthenticationPrincipal AuthenticatedUser actor, @RequestBody KphService.InvalidateKphRequest request) {
		return service.invalidate(storeId, actor, request);
	}

	@GetMapping("/{recordId}/photos/{ordinal}")
	public ResponseEntity<byte[]> photo(@PathVariable UUID storeId, @PathVariable UUID recordId, @PathVariable int ordinal,
		@AuthenticationPrincipal AuthenticatedUser actor) {
		KphService.PhotoResource resource = service.photo(storeId, recordId, ordinal, actor);
		return ResponseEntity.ok().header(HttpHeaders.CACHE_CONTROL, "private, no-store")
			.contentType(MediaType.parseMediaType(resource.contentType())).body(resource.bytes());
	}

	@ExceptionHandler(KphException.class)
	ResponseEntity<ErrorResponse> handleKph(KphException exception) {
		return ResponseEntity.status(exception.status()).body(new ErrorResponse(exception.code(), exception.getMessage()));
	}

	record ErrorResponse(String code, String message) {
	}
}
