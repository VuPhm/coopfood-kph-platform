package vn.coopfood.kph.platform.identity;

import java.util.List;
import java.util.Set;
import java.util.UUID;

public record AuthenticatedUser(
	UUID id,
	String username,
	String displayName,
	Set<Role> roles,
	List<StoreMembership> memberships) {

	public AuthenticatedUser {
		roles = Set.copyOf(roles);
		memberships = List.copyOf(memberships);
	}

	public boolean hasRole(Role role) {
		return roles.contains(role);
	}

	public boolean hasMembership(UUID storeId) {
	return memberships.stream().anyMatch(membership -> membership.storeId().equals(storeId));
	}
}
