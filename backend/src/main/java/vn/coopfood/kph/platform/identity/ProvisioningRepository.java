package vn.coopfood.kph.platform.identity;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class ProvisioningRepository {

	private final JdbcTemplate jdbcTemplate;

	public ProvisioningRepository(JdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
	}

	public Optional<AdminUser> findUser(UUID userId) {
		List<AdminUser> users = jdbcTemplate.query(
			"SELECT id, username, display_name, active FROM app_users WHERE id = ?",
			(resultSet, rowNumber) -> readUser(resultSet), userId);
		return users.stream().findFirst();
	}

	public List<AdminUser> listUsers() {
		return jdbcTemplate.query(
			"SELECT id, username, display_name, active FROM app_users ORDER BY username",
			(resultSet, rowNumber) -> readUser(resultSet));
	}

	public Optional<AdminStore> findStore(UUID storeId) {
		List<AdminStore> stores = jdbcTemplate.query(
			"SELECT id, store_code, store_name, active FROM stores WHERE id = ?",
			(resultSet, rowNumber) -> readStore(resultSet), storeId);
		return stores.stream().findFirst();
	}

	public List<AdminStore> listStores() {
		return jdbcTemplate.query(
			"SELECT id, store_code, store_name, active FROM stores ORDER BY store_code",
			(resultSet, rowNumber) -> readStore(resultSet));
	}

	public List<AdminMembership> listMemberships(UUID storeId) {
		return jdbcTemplate.query(
			"SELECT sm.user_id, u.username, u.display_name, sm.store_id, sm.role, sm.active "
					+ "FROM store_memberships sm JOIN app_users u ON u.id = sm.user_id "
					+ "WHERE sm.store_id = ? ORDER BY u.username",
			(resultSet, rowNumber) -> new AdminMembership(
				resultSet.getObject("user_id", UUID.class), resultSet.getString("username"),
				resultSet.getString("display_name"), resultSet.getObject("store_id", UUID.class),
				Role.valueOf(resultSet.getString("role")), resultSet.getBoolean("active")), storeId);
	}

	public Optional<AdminMembership> findMembership(UUID storeId, UUID userId) {
		List<AdminMembership> memberships = jdbcTemplate.query(
			"SELECT sm.user_id, u.username, u.display_name, sm.store_id, sm.role, sm.active "
					+ "FROM store_memberships sm JOIN app_users u ON u.id = sm.user_id "
					+ "WHERE sm.store_id = ? AND sm.user_id = ?",
			(resultSet, rowNumber) -> new AdminMembership(
				resultSet.getObject("user_id", UUID.class), resultSet.getString("username"),
				resultSet.getString("display_name"), resultSet.getObject("store_id", UUID.class),
				Role.valueOf(resultSet.getString("role")), resultSet.getBoolean("active")), storeId, userId);
		return memberships.stream().findFirst();
	}

	public void insertUser(UUID id, String username, String passwordHash, String displayName, Instant now) {
		jdbcTemplate.update(
			"INSERT INTO app_users (id, username, password_hash, display_name, active, created_at, updated_at) "
					+ "VALUES (?, ?, ?, ?, TRUE, ?, ?)", id, username, passwordHash, displayName,
					Timestamp.from(now), Timestamp.from(now));
	}

	public void updateUserProfile(UUID userId, String displayName, Boolean active, String passwordHash, Instant now) {
		jdbcTemplate.update(
			"UPDATE app_users SET display_name = COALESCE(?, display_name), active = COALESCE(?, active), "
					+ "password_hash = COALESCE(?, password_hash), updated_at = ? WHERE id = ?",
			displayName, active, passwordHash, Timestamp.from(now), userId);
	}

	public Set<Role> findGlobalRoles(UUID userId) {
		return Set.copyOf(jdbcTemplate.query(
			"SELECT role FROM user_roles WHERE user_id = ? ORDER BY role",
			(resultSet, rowNumber) -> Role.valueOf(resultSet.getString("role")), userId));
	}

	public void replaceGlobalRoles(UUID userId, Set<Role> roles) {
		jdbcTemplate.update("DELETE FROM user_roles WHERE user_id = ?", userId);
		for (Role role : roles) {
			jdbcTemplate.update("INSERT INTO user_roles (user_id, role) VALUES (?, ?)", userId, role.name());
		}
	}

	public void insertStore(UUID id, String storeCode, String storeName, Instant now) {
		jdbcTemplate.update(
			"INSERT INTO stores (id, store_code, store_name, active, created_at, updated_at) "
					+ "VALUES (?, ?, ?, TRUE, ?, ?)", id, storeCode, storeName,
					Timestamp.from(now), Timestamp.from(now));
	}

	public void updateStore(UUID storeId, String storeName, Boolean active, Instant now) {
		jdbcTemplate.update(
			"UPDATE stores SET store_name = COALESCE(?, store_name), active = COALESCE(?, active), "
					+ "updated_at = ? WHERE id = ?", storeName, active, Timestamp.from(now), storeId);
	}

	public void upsertMembership(UUID userId, UUID storeId, Role role, boolean active, Instant now) {
		jdbcTemplate.update(
			"INSERT INTO store_memberships (user_id, store_id, role, active, created_at, updated_at) "
					+ "VALUES (?, ?, ?, ?, ?, ?) ON CONFLICT (user_id, store_id) DO UPDATE SET "
					+ "role = EXCLUDED.role, active = EXCLUDED.active, updated_at = EXCLUDED.updated_at",
			userId, storeId, role.name(), active, Timestamp.from(now), Timestamp.from(now));
	}

	public void appendAudit(UUID actorUserId, String action, String targetType, UUID targetId, UUID storeId,
			String metadataJson, Instant now) {
		jdbcTemplate.update(
			"INSERT INTO audit_events (id, actor_user_id, action, target_type, target_id, store_id, metadata, occurred_at) "
					+ "VALUES (?, ?, ?, ?, ?, ?, CAST(? AS jsonb), ?)",
			UUID.randomUUID(), actorUserId, action, targetType, targetId, storeId, metadataJson, Timestamp.from(now));
	}

	private AdminUser readUser(ResultSet resultSet) throws SQLException {
		UUID id = resultSet.getObject("id", UUID.class);
		return new AdminUser(id, resultSet.getString("username"), resultSet.getString("display_name"),
			resultSet.getBoolean("active"), findGlobalRoles(id));
	}

	private AdminStore readStore(ResultSet resultSet) throws SQLException {
		return new AdminStore(resultSet.getObject("id", UUID.class), resultSet.getString("store_code"),
			resultSet.getString("store_name"), resultSet.getBoolean("active"));
	}

	public record AdminUser(UUID id, String username, String displayName, boolean active, Set<Role> roles) {
	}

	public record AdminStore(UUID id, String storeCode, String storeName, boolean active) {
	}

	public record AdminMembership(UUID userId, String username, String displayName, UUID storeId, Role role,
			boolean active) {
	}
}
