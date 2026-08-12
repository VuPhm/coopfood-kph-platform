package vn.coopfood.kph.platform.identity;

import jakarta.validation.Valid;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
public class ProvisioningController {

	private final ProvisioningService service;

	public ProvisioningController(ProvisioningService service) {
		this.service = service;
	}

	@GetMapping("/identity/users")
	public List<ProvisioningRepository.AdminUser> listUsers() {
		return service.listUsers();
	}

	@PostMapping("/identity/users")
	public ResponseEntity<ProvisioningRepository.AdminUser> createUser(
			@AuthenticationPrincipal AuthenticatedUser actor,
			@Valid @RequestBody ProvisioningService.CreateUserRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(service.createUser(actor, request));
	}

	@PatchMapping("/identity/users/{userId}")
	public ProvisioningRepository.AdminUser updateUser(@AuthenticationPrincipal AuthenticatedUser actor,
			@PathVariable UUID userId, @Valid @RequestBody ProvisioningService.UpdateUserRequest request) {
		return service.updateUser(actor, userId, request);
	}

	@PutMapping("/identity/users/{userId}/roles")
	public ProvisioningRepository.AdminUser updateUserRoles(@AuthenticationPrincipal AuthenticatedUser actor,
			@PathVariable UUID userId, @RequestBody Set<Role> roles) {
		return service.updateUserRoles(actor, userId, roles);
	}

	@GetMapping("/stores")
	public List<ProvisioningRepository.AdminStore> listStores() {
		return service.listStores();
	}

	@PostMapping("/stores")
	public ResponseEntity<ProvisioningRepository.AdminStore> createStore(
			@AuthenticationPrincipal AuthenticatedUser actor,
			@Valid @RequestBody ProvisioningService.CreateStoreRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(service.createStore(actor, request));
	}

	@PatchMapping("/stores/{storeId}")
	public ProvisioningRepository.AdminStore updateStore(@AuthenticationPrincipal AuthenticatedUser actor,
			@PathVariable UUID storeId, @Valid @RequestBody ProvisioningService.UpdateStoreRequest request) {
		return service.updateStore(actor, storeId, request);
	}

	@GetMapping("/stores/{storeId}/memberships")
	public List<ProvisioningRepository.AdminMembership> listMemberships(@PathVariable UUID storeId) {
		return service.listMemberships(storeId);
	}

	@PutMapping("/stores/{storeId}/memberships/{userId}")
	public ProvisioningRepository.AdminMembership upsertMembership(
			@AuthenticationPrincipal AuthenticatedUser actor, @PathVariable UUID storeId,
			@PathVariable UUID userId, @Valid @RequestBody ProvisioningService.MembershipRequest request) {
		return service.upsertMembership(actor, storeId, userId, request);
	}

	@ExceptionHandler(ProvisioningException.class)
	ResponseEntity<ErrorResponse> handleProvisioning(ProvisioningException exception) {
		return ResponseEntity.status(exception.status()).body(new ErrorResponse(exception.code(), exception.getMessage()));
	}

	@ExceptionHandler(DataIntegrityViolationException.class)
	ResponseEntity<ErrorResponse> handleConflict(DataIntegrityViolationException exception) {
		return ResponseEntity.status(HttpStatus.CONFLICT)
			.body(new ErrorResponse("PROVISIONING_CONFLICT", "Dữ liệu provisioning bị trùng hoặc vi phạm ràng buộc"));
	}

	record ErrorResponse(String code, String message) {
	}
}
