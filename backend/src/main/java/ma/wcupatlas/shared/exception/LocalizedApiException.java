package ma.wcupatlas.shared.exception;

import java.util.Locale;
import org.springframework.context.MessageSource;

public abstract class LocalizedApiException extends RuntimeException {

	private final LocalizedMessage localizedMessage;

	protected LocalizedApiException(String message) {
		super(message);
		this.localizedMessage = null;
	}

	protected LocalizedApiException(LocalizedMessage message) {
		super(message.key());
		this.localizedMessage = message;
	}

	public String resolveMessage(MessageSource messageSource, Locale locale) {
		if (localizedMessage == null) {
			return getMessage();
		}
		return messageSource.getMessage(
				localizedMessage.key(),
				localizedMessage.arguments(),
				getMessage(),
				locale);
	}
}
