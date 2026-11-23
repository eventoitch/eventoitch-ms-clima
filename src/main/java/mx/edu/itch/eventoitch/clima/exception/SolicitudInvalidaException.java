package mx.edu.itch.eventoitch.clima.exception;

/**
 * La petición es válida en forma pero no se puede atender, por ejemplo una fecha fuera del rango de pronóstico.
 */
public class SolicitudInvalidaException extends RuntimeException {

    public SolicitudInvalidaException(String mensaje) {
        super(mensaje);
    }
}
