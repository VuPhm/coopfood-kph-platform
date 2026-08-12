package vn.coopfood.kph.platform.identity;

import org.springframework.http.HttpStatus;

public class ProvisioningException extends RuntimeException {

	private final HttpStatus status;
	private final String code;

	public ProvisioningException(HttpStatus status, String code, String message) {
		super(message);
		this.status = status;
		this.code = code;
	}

	public HttpStatus status() {
		return status;
	}

	public String code() {
		return code;
	}
}
