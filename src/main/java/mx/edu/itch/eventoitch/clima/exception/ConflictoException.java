package mx.edu.itch.eventoitch.clima.exception;

/**
 * La petición es válida pero choca con el estado actual del evento; se responde como 409.
 */
public class ConflictoException extends RuntimeException {

    public ConflictoException(String mensaje) {
        super(mensaje);
    }
}
