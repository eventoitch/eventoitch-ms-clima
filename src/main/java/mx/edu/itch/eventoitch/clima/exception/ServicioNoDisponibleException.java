package mx.edu.itch.eventoitch.clima.exception;

/**
 * Un servicio del equipo del que depende clima no respondió; se responde como 503.
 */
public class ServicioNoDisponibleException extends RuntimeException {

    public ServicioNoDisponibleException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
