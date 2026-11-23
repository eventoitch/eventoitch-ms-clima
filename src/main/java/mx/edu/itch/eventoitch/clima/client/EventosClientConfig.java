package mx.edu.itch.eventoitch.clima.client;

import feign.RequestInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpHeaders;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Configuración solo del cliente de ms-eventos (no es un {@code @Configuration} global).
 */
public class EventosClientConfig {

    /**
     * Reenvía el header {@code Authorization} de la petición en curso, como pide ESTANDARES.md.
     */
    @Bean
    RequestInterceptor reenviarJwtDelUsuario() {
        return plantilla -> {
            if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes atributos) {
                String token = atributos.getRequest().getHeader(HttpHeaders.AUTHORIZATION);
                if (token != null) {
                    plantilla.header(HttpHeaders.AUTHORIZATION, token);
                }
            }
        };
    }
}
