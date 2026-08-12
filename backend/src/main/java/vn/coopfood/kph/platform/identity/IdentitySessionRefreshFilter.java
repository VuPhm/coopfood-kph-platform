package vn.coopfood.kph.platform.identity;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/** Rechecks active account, global roles and memberships on every authenticated request. */
public class IdentitySessionRefreshFilter extends OncePerRequestFilter {

	private final IdentityRepository repository;

	public IdentitySessionRefreshFilter(IdentityRepository repository) {
		this.repository = repository;
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
			throws ServletException, IOException {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication != null && authentication.isAuthenticated()
				&& authentication.getPrincipal() instanceof AuthenticatedUser user) {
			var refreshed = repository.findActiveUser(user.id());
			if (refreshed.isEmpty()) {
				SecurityContextHolder.clearContext();
				if (request.getSession(false) != null) {
					request.getSession(false).invalidate();
				}
			} else {
				AuthenticatedUser refreshedUser = refreshed.get();
				List<SimpleGrantedAuthority> authorities = refreshedUser.roles().stream()
					.map(role -> new SimpleGrantedAuthority("ROLE_" + role.name()))
					.toList();
				SecurityContextHolder.getContext().setAuthentication(
					UsernamePasswordAuthenticationToken.authenticated(refreshedUser, null, authorities));
			}
		}
		filterChain.doFilter(request, response);
	}
}
