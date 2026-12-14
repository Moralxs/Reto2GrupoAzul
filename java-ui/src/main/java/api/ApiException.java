package api;

/** Error devuelto por la API, con un mensaje apto para mostrar al usuario. */
public class ApiException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	public ApiException(String mensaje) {
		super(mensaje);
	}
}
