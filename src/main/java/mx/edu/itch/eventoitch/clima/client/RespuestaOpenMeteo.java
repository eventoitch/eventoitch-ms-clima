package mx.edu.itch.eventoitch.clima.client;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.IntStream;

/**
 * Respuesta de Open-Meteo: listas paralelas, una posición por hora.
 */
public record RespuestaOpenMeteo(Horario hourly) {

    /**
     * Convierte las listas paralelas en una lista de horas, descartando las que vienen incompletas.
     */
    public List<PronosticoHora> aHoras() {
        return hourly == null || hourly.time() == null ? List.of() : hourly.aHoras();
    }

    public record Horario(
            List<LocalDateTime> time,
            @JsonProperty("temperature_2m") List<Double> temperatura,
            @JsonProperty("precipitation_probability") List<Integer> probabilidadLluvia,
            @JsonProperty("weather_code") List<Integer> codigoClima,
            @JsonProperty("wind_speed_10m") List<Double> velocidadViento) {

        List<PronosticoHora> aHoras() {
            return IntStream.range(0, time.size())
                    .filter(this::estaCompleta)
                    .mapToObj(i -> new PronosticoHora(time.get(i), temperatura.get(i), probabilidadLluvia.get(i),
                            codigoClima.get(i), velocidadViento.get(i)))
                    .toList();
        }

        private boolean estaCompleta(int i) {
            return temperatura.get(i) != null && codigoClima.get(i) != null && velocidadViento.get(i) != null;
        }
    }
}
