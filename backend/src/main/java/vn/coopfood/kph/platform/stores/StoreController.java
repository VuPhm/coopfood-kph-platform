package vn.coopfood.kph.platform.stores;

import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.coopfood.kph.platform.identity.AuthenticatedUser;
import vn.coopfood.kph.platform.identity.StoreMembership;

@RestController
@RequestMapping("/api/stores")
public class StoreController {

	@GetMapping
	public List<StoreMembership> list(@AuthenticationPrincipal AuthenticatedUser user) {
		return user.memberships();
	}

	@GetMapping("/{storeId}")
	public StoreMembership get(@PathVariable UUID storeId, @AuthenticationPrincipal AuthenticatedUser user) {
		return user.memberships().stream()
			.filter(membership -> membership.storeId().equals(storeId))
			.findFirst()
			.orElseThrow(() -> new StoreAccessDeniedException(storeId));
	}

	@ExceptionHandler(StoreAccessDeniedException.class)
	ResponseEntity<ErrorResponse> handleStoreAccessDenied(StoreAccessDeniedException exception) {
		return ResponseEntity.status(HttpStatus.FORBIDDEN)
			.body(new ErrorResponse("STORE_ACCESS_DENIED", "User không thuộc cửa hàng được yêu cầu"));
	}

	static class StoreAccessDeniedException extends RuntimeException {
		StoreAccessDeniedException(UUID storeId) {
			super("Store access denied: " + storeId);
		}
	}

	record ErrorResponse(String code, String message) {
	}
}
