package mx.edu.itch.eventoitch.clima.client;

import java.time.LocalDateTime;

/**
 * Pronóstico de una hora en la zona horaria local.
 *
 * @param probabilidadLluvia en %; el proveedor puede no darla para algunas horas
 * @param codigoClima        código WMO de la condición
 */
public record PronosticoHora(LocalDateTime hora, double temperatura, Integer probabilidadLluvia,
                             int codigoClima, double velocidadViento) {
}
