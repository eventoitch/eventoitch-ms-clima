package mx.edu.itch.eventoitch.clima.exception;

/**
 * No existe el recurso solicitado.
 */
public class RecursoNoEncontradoException extends RuntimeException {

    public RecursoNoEncontradoException(String mensaje) {
        super(mensaje);
    }
}
