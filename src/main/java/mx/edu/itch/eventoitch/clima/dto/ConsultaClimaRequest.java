package mx.edu.itch.eventoitch.clima.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Datos del evento para consultar su pronóstico. La ubicación es opcional: sin latitud y longitud se usa la
 * del ITCH; se envían para un evento fuera del instituto (por ejemplo, tras un cambio de ubicación).
 */
public record ConsultaClimaRequest(
        @NotNull @Positive Long eventoId,
        @NotNull LocalDate fecha,
        @NotNull LocalTime horaInicio,
        @NotNull LocalTime horaFin,
        @NotNull Boolean esAlAireLibre,
        @DecimalMin("-90") @DecimalMax("90") Double latitud,
        @DecimalMin("-180") @DecimalMax("180") Double longitud,
        @Size(max = 100) String ciudad
) {
}
