package mx.edu.itch.eventoitch.clima.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/**
 * Configuración del servicio de clima: proveedor externo, ubicación por defecto, umbrales de riesgo y caché.
 */
@Validated
@ConfigurationProperties(prefix = "clima")
public record ClimaProperties(@Valid @NotNull Proveedor proveedor, @Valid @NotNull Ubicacion ubicacion,
                              @Valid @NotNull Riesgo riesgo, @Valid @NotNull Cache cache) {

    /**
     * La URL y los timeouts del proveedor se configuran en el cliente Feign {@code open-meteo}.
     *
     * @param diasPronostico días hacia adelante que cubre el pronóstico del proveedor
     */
    public record Proveedor(@NotBlank String zonaHoraria, @Positive int diasPronostico) {
    }

    public record Ubicacion(@NotBlank String ciudad, @NotNull Double latitud, @NotNull Double longitud) {
    }

    /**
     * @param probabilidadLluvia porcentaje a partir del cual un evento al aire libre está en riesgo
     * @param velocidadViento    km/h a partir de los cuales un evento al aire libre está en riesgo
     */
    public record Riesgo(@Positive int probabilidadLluvia, @Positive double velocidadViento) {
    }

    /**
     * @param vigencia tiempo durante el que se reutiliza una consulta del mismo evento y horario
     */
    public record Cache(@NotNull Duration vigencia) {
    }
}
