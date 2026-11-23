package mx.edu.itch.eventoitch.clima.client;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class RespuestaOpenMeteoTest {

    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    @Test
    void convierteListasParalelasYDescartaHorasIncompletas() {
        RespuestaOpenMeteo respuesta = jsonMapper.readValue("""
                {"hourly":{"time":["2026-10-24T00:00","2026-10-24T01:00"],
                  "temperature_2m":[20.0,null],"precipitation_probability":[null,5],
                  "weather_code":[3,2],"wind_speed_10m":[2.8,3.0]}}
                """, RespuestaOpenMeteo.class);

        assertThat(respuesta.aHoras())
                .containsExactly(new PronosticoHora(LocalDateTime.of(2026, 10, 24, 0, 0), 20.0, null, 3, 2.8));
    }

    @Test
    void respuestaSinDatosHorariosDaListaVacia() {
        assertThat(new RespuestaOpenMeteo(null).aHoras()).isEmpty();
    }
}
