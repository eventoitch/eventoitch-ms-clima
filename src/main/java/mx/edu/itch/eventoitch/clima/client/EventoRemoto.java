package mx.edu.itch.eventoitch.clima.client;

import java.util.Set;

/**
 * Datos del evento que clima necesita de ms-eventos. Los demás campos de la respuesta se ignoran.
 *
 * @param estado  estado del evento en ms-eventos (PROGRAMADO, CANCELADO, FINALIZADO, ...)
 * @param estatus 1 activo, 0 dado de baja (borrado lógico)
 */
public record EventoRemoto(Long idEvento, Boolean esAlAireLibre, String estado, Integer estatus) {

    private static final Set<String> ESTADOS_CERRADOS = Set.of("CANCELADO", "FINALIZADO");
    private static final int ESTATUS_ACTIVO = 1;

    public boolean estaDadoDeBaja() {
        return estatus == null || estatus != ESTATUS_ACTIVO;
    }

    public boolean estaCerrado() {
        return ESTADOS_CERRADOS.contains(estado);
    }
}
