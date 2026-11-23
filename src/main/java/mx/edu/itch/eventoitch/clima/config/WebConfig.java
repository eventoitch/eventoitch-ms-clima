package mx.edu.itch.eventoitch.clima.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.web.config.EnableSpringDataWebSupport;

import java.time.Clock;

import static org.springframework.data.web.config.EnableSpringDataWebSupport.PageSerializationMode.VIA_DTO;

/**
 * Registra las propiedades del servicio, el reloj (reemplazable en pruebas) y el formato JSON de las páginas.
 */
@Configuration
@EnableConfigurationProperties({JwtProperties.class, ClimaProperties.class})
@EnableSpringDataWebSupport(pageSerializationMode = VIA_DTO)
public class WebConfig {

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
