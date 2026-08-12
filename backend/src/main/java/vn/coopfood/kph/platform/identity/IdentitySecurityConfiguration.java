package vn.coopfood.kph.platform.identity;

import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.context.SecurityContextHolderFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.csrf.CsrfTokenRepository;

@Configuration
@EnableWebSecurity
public class IdentitySecurityConfiguration {

	@Bean
	PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}

	@Bean
	IdentitySessionRefreshFilter identitySessionRefreshFilter(IdentityRepository repository) {
		return new IdentitySessionRefreshFilter(repository);
	}

	@Bean
	AuthenticationProvider identityAuthenticationProvider(IdentityService identityService) {
		return new AuthenticationProvider() {
			@Override
			public Authentication authenticate(Authentication authentication) throws AuthenticationException {
				AuthenticatedUser user = identityService.authenticate(authentication.getName(),
					String.valueOf(authentication.getCredentials()));
				List<SimpleGrantedAuthority> authorities = user.roles().stream()
					.map(role -> new SimpleGrantedAuthority("ROLE_" + role.name()))
					.toList();
				return UsernamePasswordAuthenticationToken.authenticated(user, null, authorities);
			}

			@Override
			public boolean supports(Class<?> authentication) {
				return UsernamePasswordAuthenticationToken.class.isAssignableFrom(authentication);
			}
		};
	}

	@Bean
	AuthenticationManager authenticationManager(AuthenticationProvider provider) {
		return new ProviderManager(provider);
	}

	@Bean
	CsrfTokenRepository csrfTokenRepository() {
		return CookieCsrfTokenRepository.withHttpOnlyFalse();
	}

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http, CsrfTokenRepository csrfTokenRepository,
			IdentitySessionRefreshFilter identitySessionRefreshFilter) throws Exception {
		http
			.csrf(csrf -> csrf
				.csrfTokenRepository(csrfTokenRepository)
				.csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler())
				.ignoringRequestMatchers("/api/auth/login", "/api/auth/logout"))
			.authorizeHttpRequests(authorize -> authorize
				.requestMatchers("/actuator/**", "/api/auth/login").permitAll()
				.requestMatchers("/api/auth/logout", "/api/auth/me", "/api/stores/**", "/api/catalog/**")
					.authenticated()
				.requestMatchers("/api/admin/catalog/**").hasRole("CATALOG_ADMIN")
				.requestMatchers("/api/admin/identity/**", "/api/admin/stores/**").hasRole("CHAIN_ADMIN")
				.anyRequest().denyAll())
			.exceptionHandling(exception -> exception
				.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
			.sessionManagement(session -> session
				.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
				.sessionFixation(fixation -> fixation.changeSessionId()))
			.formLogin(form -> form.disable())
			.httpBasic(basic -> basic.disable())
			.logout(logout -> logout.disable())
			.addFilterAfter(identitySessionRefreshFilter, SecurityContextHolderFilter.class);
		return http.build();
	}
}
