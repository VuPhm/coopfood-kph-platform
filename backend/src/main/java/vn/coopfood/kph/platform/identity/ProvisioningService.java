package vn.coopfood.kph.platform.identity;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProvisioningService {

	private static final Set<Role> GLOBAL_ROLES = Set.of(Role.CATALOG_ADMIN, Role.CHAIN_ADMIN);
	private static final Set<Role> STORE_ROLES = Set.of(Role.EMPLOYEE, Role.STORE_MANAGER);

	private final ProvisioningRepository repository;
	private final PasswordEncoder passwordEncoder;

	public ProvisioningService(ProvisioningRepository repository, PasswordEncoder passwordEncoder) {
		this.repository = repository;
		this.passwordEncoder = passwordEncoder;
	}

	public List<ProvisioningRepository.AdminUser> listUsers() {
		return repository.listUsers();
	}

	@Transactional
	public ProvisioningRepository.AdminUser createUser(AuthenticatedUser actor, CreateUserRequest request) {
		String username = requiredTrimmed(request.username(), "username", "INVALID_USERNAME");
		String displayName = requiredTrimmed(request.displayName(), "displayName", "INVALID_DISPLAY_NAME");
		validatePassword(request.password());
		Set<Role> roles = validateGlobalRoles(request.roles());
		UUID userId = UUID.randomUUID();
		Instant now = Instant.now();
		repository.insertUser(userId, username, passwordEncoder.encode(request.password()), displayName, now);
		repository.replaceGlobalRoles(userId, roles);
		repository.appendAudit(actor.id(), "USER_CREATED", "USER", userId, null,
			json("fields", "username,displayName,roles"), now);
		return repository.findUser(userId).orElseThrow();
	}

	@Transactional
	public ProvisioningRepository.AdminUser updateUser(AuthenticatedUser actor, UUID userId,
			UpdateUserRequest request) {
		ensureUser(userId);
		if (request.displayName() == null && request.active() == null && request.password() == null) {
			throw invalid("EMPTY_UPDATE", "Phải có ít nhất một trường cần cập nhật");
		}
		String displayName = request.displayName() == null ? null
			: requiredTrimmed(request.displayName(), "displayName", "INVALID_DISPLAY_NAME");
		if (request.password() != null) validatePassword(request.password());
		Instant now = Instant.now();
		repository.updateUserProfile(userId, displayName, request.active(),
			request.password() == null ? null : passwordEncoder.encode(request.password()), now);
		repository.appendAudit(actor.id(), "USER_UPDATED", "USER", userId, null,
			json("fields", changedFields(request.displayName() != null, request.active() != null, request.password() != null)), now);
		return repository.findUser(userId).orElseThrow();
	}

	@Transactional
	public ProvisioningRepository.AdminUser updateUserRoles(AuthenticatedUser actor, UUID userId, Set<Role> roles) {
		ensureUser(userId);
		Set<Role> validatedRoles = validateGlobalRoles(roles);
		repository.replaceGlobalRoles(userId, validatedRoles);
		Instant now = Instant.now();
		repository.appendAudit(actor.id(), "USER_ROLES_REPLACED", "USER", userId, null,
			json("roles", validatedRoles.stream().map(Role::name).sorted().reduce((left, right) -> left + "," + right).orElse("")), now);
		return repository.findUser(userId).orElseThrow();
	}

	public List<ProvisioningRepository.AdminStore> listStores() {
		return repository.listStores();
	}

	@Transactional
	public ProvisioningRepository.AdminStore createStore(AuthenticatedUser actor, CreateStoreRequest request) {
		String code = requiredTrimmed(request.storeCode(), "storeCode", "INVALID_STORE_CODE");
		String name = requiredTrimmed(request.storeName(), "storeName", "INVALID_STORE_NAME");
		UUID storeId = UUID.randomUUID();
		Instant now = Instant.now();
		repository.insertStore(storeId, code, name, now);
		repository.appendAudit(actor.id(), "STORE_CREATED", "STORE", storeId, storeId,
			json("fields", "storeCode,storeName"), now);
		return repository.findStore(storeId).orElseThrow();
	}

	@Transactional
	public ProvisioningRepository.AdminStore updateStore(AuthenticatedUser actor, UUID storeId,
			UpdateStoreRequest request) {
		ensureStore(storeId);
		if (request.storeName() == null && request.active() == null) {
			throw invalid("EMPTY_UPDATE", "Phải có ít nhất một trường cần cập nhật");
		}
		String name = request.storeName() == null ? null
			: requiredTrimmed(request.storeName(), "storeName", "INVALID_STORE_NAME");
		Instant now = Instant.now();
		repository.updateStore(storeId, name, request.active(), now);
		repository.appendAudit(actor.id(), "STORE_UPDATED", "STORE", storeId, storeId,
			json("fields", changedFields(request.storeName() != null, request.active() != null)), now);
		return repository.findStore(storeId).orElseThrow();
	}

	public List<ProvisioningRepository.AdminMembership> listMemberships(UUID storeId) {
		ensureStore(storeId);
		return repository.listMemberships(storeId);
	}

	@Transactional
	public ProvisioningRepository.AdminMembership upsertMembership(AuthenticatedUser actor, UUID storeId,
			UUID userId, MembershipRequest request) {
		var store = ensureStore(storeId);
		var user = ensureUser(userId);
		if (!STORE_ROLES.contains(request.role())) {
			throw invalid("INVALID_MEMBERSHIP_ROLE", "Membership chỉ được dùng EMPLOYEE hoặc STORE_MANAGER");
		}
		boolean active = request.active() == null || request.active();
		if (active && (!store.active() || !user.active())) {
			throw new ProvisioningException(HttpStatus.UNPROCESSABLE_ENTITY, "MEMBERSHIP_TARGET_INACTIVE",
				"Không thể bật membership cho user hoặc store đang inactive");
		}
		Instant now = Instant.now();
		repository.upsertMembership(userId, storeId, request.role(), active, now);
		repository.appendAudit(actor.id(), "MEMBERSHIP_UPSERTED", "MEMBERSHIP", userId, storeId,
			json("role", request.role().name() + ",active=" + active), now);
		return repository.findMembership(storeId, userId).orElseThrow();
	}

	private ProvisioningRepository.AdminUser ensureUser(UUID userId) {
		return repository.findUser(userId).orElseThrow(() -> notFound("USER_NOT_FOUND", "Không tìm thấy user"));
	}

	private ProvisioningRepository.AdminStore ensureStore(UUID storeId) {
		return repository.findStore(storeId).orElseThrow(() -> notFound("STORE_NOT_FOUND", "Không tìm thấy cửa hàng"));
	}

	private Set<Role> validateGlobalRoles(Set<Role> roles) {
		if (roles != null && roles.stream().anyMatch(role -> role == null)) {
			throw invalid("INVALID_GLOBAL_ROLE", "Global role không được null");
		}
		Set<Role> requested = roles == null ? Set.of() : Set.copyOf(roles);
		if (!GLOBAL_ROLES.containsAll(requested)) {
			throw invalid("INVALID_GLOBAL_ROLE", "Global role chỉ được dùng CATALOG_ADMIN hoặc CHAIN_ADMIN");
		}
		return Set.copyOf(requested);
	}

	private String requiredTrimmed(String value, String field, String code) {
		if (value == null || value.isBlank() || !value.trim().equals(value)) {
			throw invalid(code, field + " không được rỗng hoặc có khoảng trắng đầu/cuối");
		}
		return value;
	}

	private void validatePassword(String password) {
		if (password == null || password.length() < 12 || password.length() > 200 || password.isBlank()) {
			throw invalid("INVALID_PASSWORD", "Mật khẩu phải dài từ 12 đến 200 ký tự");
		}
	}

	private String changedFields(boolean first, boolean second, boolean third) {
		StringBuilder fields = new StringBuilder();
		if (first) fields.append("displayName,");
		if (second) fields.append("active,");
		if (third) fields.append("password,");
		return fields.toString().replaceAll(",$", "");
	}

	private String changedFields(boolean first, boolean second) {
		return changedFields(first, second, false);
	}

	private String json(String key, String value) {
		String escaped = value.replace("\\", "\\\\").replace("\"", "\\\"");
		return "{\"" + key + "\":\"" + escaped + "\"}";
	}

	private ProvisioningException invalid(String code, String message) {
		return new ProvisioningException(HttpStatus.UNPROCESSABLE_ENTITY, code, message);
	}

	private ProvisioningException notFound(String code, String message) {
		return new ProvisioningException(HttpStatus.NOT_FOUND, code, message);
	}

	public record CreateUserRequest(String username, String password, String displayName, Set<Role> roles) {
	}

	public record UpdateUserRequest(String displayName, String password, Boolean active) {
	}

	public record CreateStoreRequest(String storeCode, String storeName) {
	}

	public record UpdateStoreRequest(String storeName, Boolean active) {
	}

	public record MembershipRequest(Role role, Boolean active) {
	}
}
