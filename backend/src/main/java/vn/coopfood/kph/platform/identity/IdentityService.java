package vn.coopfood.kph.platform.identity;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class IdentityService {

	private final IdentityRepository repository;
	private final PasswordEncoder passwordEncoder;

	public IdentityService(IdentityRepository repository, PasswordEncoder passwordEncoder) {
		this.repository = repository;
		this.passwordEncoder = passwordEncoder;
	}

	public AuthenticatedUser authenticate(String username, String password) {
		if (username == null || username.isBlank() || password == null) {
			throw new BadCredentialsException("Thông tin đăng nhập không hợp lệ");
		}
		return repository.findByUsername(username.trim())
			.filter(identity -> identity.active() && passwordEncoder.matches(password, identity.passwordHash()))
			.map(IdentityRepository.UserIdentity::user)
			.orElseThrow(() -> new BadCredentialsException("Thông tin đăng nhập không hợp lệ"));
	}
}
