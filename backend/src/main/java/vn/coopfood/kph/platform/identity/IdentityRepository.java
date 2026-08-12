package vn.coopfood.kph.platform.identity;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class IdentityRepository {

	private final JdbcTemplate jdbcTemplate;

	public IdentityRepository(JdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
	}

	public Optional<UserIdentity> findByUsername(String username) {
		try {
			UserIdentity identity = jdbcTemplate.queryForObject(
				"SELECT id, username, password_hash, display_name, active FROM app_users WHERE username = ?",
				(resultSet, rowNumber) -> readUser(resultSet.getObject("id", UUID.class),
					resultSet.getString("username"), resultSet.getString("password_hash"),
					resultSet.getString("display_name"), resultSet.getBoolean("active")),
				username);
			return Optional.ofNullable(identity);
		} catch (EmptyResultDataAccessException exception) {
			return Optional.empty();
		}
	}

	public Optional<AuthenticatedUser> findActiveUser(UUID userId) {
		try {
			UserIdentity identity = jdbcTemplate.queryForObject(
				"SELECT id, username, password_hash, display_name, active FROM app_users WHERE id = ?",
				(resultSet, rowNumber) -> readUser(resultSet.getObject("id", UUID.class),
					resultSet.getString("username"), resultSet.getString("password_hash"),
					resultSet.getString("display_name"), resultSet.getBoolean("active")),
				userId);
			if (identity == null || !identity.active()) {
				return Optional.empty();
			}
			return Optional.of(identity.user());
		} catch (EmptyResultDataAccessException exception) {
			return Optional.empty();
		}
	}

	private UserIdentity readUser(UUID id, String username, String passwordHash, String displayName, boolean active) {
		Set<Role> roles = Set.copyOf(jdbcTemplate.query(
			"SELECT role FROM user_roles WHERE user_id = ? ORDER BY role",
			(resultSet, rowNumber) -> Role.valueOf(resultSet.getString("role")), id));
		List<StoreMembership> memberships = jdbcTemplate.query(
			"SELECT sm.store_id, s.store_code, s.store_name, sm.role "
					+ "FROM store_memberships sm JOIN stores s ON s.id = sm.store_id "
					+ "WHERE sm.user_id = ? AND sm.active AND s.active ORDER BY s.store_code",
			(resultSet, rowNumber) -> new StoreMembership(
				resultSet.getObject("store_id", UUID.class), resultSet.getString("store_code"),
				resultSet.getString("store_name"), Role.valueOf(resultSet.getString("role"))), id);
		return new UserIdentity(id, username, passwordHash, displayName, active,
			new AuthenticatedUser(id, username, displayName, roles, memberships));
	}

	public record UserIdentity(UUID id, String username, String passwordHash, String displayName,
		boolean active, AuthenticatedUser user) {
	}
}
