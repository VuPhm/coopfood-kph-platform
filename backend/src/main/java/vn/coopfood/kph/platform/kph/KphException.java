package vn.coopfood.kph.platform.kph;

import org.springframework.http.HttpStatus;

public class KphException extends RuntimeException {

	private final String code;
	private final HttpStatus status;

	public KphException(String code, String message) {
		this(code, HttpStatus.UNPROCESSABLE_ENTITY, message);
	}

	public KphException(String code, String message, Throwable cause) {
		super(message, cause);
		this.code = code;
		this.status = HttpStatus.UNPROCESSABLE_ENTITY;
	}

	public KphException(String code, HttpStatus status, String message) {
		super(message);
		this.code = code;
		this.status = status;
	}

	public KphException(String code, HttpStatus status, String message, Throwable cause) {
		super(message, cause);
		this.code = code;
		this.status = status;
	}

	public String code() { return code; }

	public HttpStatus status() { return status; }
}
