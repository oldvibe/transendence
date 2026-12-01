package ma.wcupatlas.shared.exception;

public record LocalizedMessage(String key, Object[] arguments) {

	public static LocalizedMessage of(String key, Object... arguments) {
		return new LocalizedMessage(key, arguments);
	}
}
