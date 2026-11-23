package mx.edu.itch.eventoitch.clima.controller;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import mx.edu.itch.eventoitch.clima.client.PronosticoHora;
import feign.FeignException;
import feign.Request;
import feign.RequestTemplate;
import mx.edu.itch.eventoitch.clima.client.EventoRemoto;
import mx.edu.itch.eventoitch.clima.client.EventosClient;
import mx.edu.itch.eventoitch.clima.client.OpenMeteoClient;
import mx.edu.itch.eventoitch.clima.repository.ConsultaClimaRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * API con la cadena de seguridad real y H2; el proveedor externo y ms-eventos se simulan.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ConsultaClimaControllerTest {

    private static final String SECRETO = "secreto-de-pruebas-con-al-menos-treinta-y-dos-caracteres";
    private static final String URL = "/api/v1/consultas-clima";
    private static final LocalDate MANANA = LocalDate.now(ZoneId.of("America/Mexico_City")).plusDays(1);
    private static final String CONSULTA = """
            {"eventoId":10,"fecha":"%s","horaInicio":"10:00","horaFin":"12:00","esAlAireLibre":true}
            """.formatted(MANANA);

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ConsultaClimaRepository repository;
    @MockitoBean
    private OpenMeteoClient proveedor;
    @MockitoBean
    private EventosClient eventosClient;

    @BeforeEach
    void eventoVigente() {
        when(eventosClient.buscar(10L)).thenReturn(Optional.of(new EventoRemoto(10L, true, "PROGRAMADO", 1)));
    }

    @AfterEach
    void limpiar() {
        repository.deleteAll();
    }

    @Test
    void organizadorConsultaYLaSegundaVezSeReutiliza() throws Exception {
        when(proveedor.pronosticoPorHora(anyDouble(), anyDouble(), any(), any())).thenReturn(List.of(
                new PronosticoHora(MANANA.atTime(10, 0), 22, 80, 61, 10),
                new PronosticoHora(MANANA.atTime(11, 0), 23, 40, 3, 12)));

        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(CONSULTA).header(HttpHeaders.AUTHORIZATION, bearer("ORGANIZADOR")))
                .andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.LOCATION, containsString(URL + "/")))
                .andExpect(jsonPath("$.alertaRiesgo").value(true))
                .andExpect(jsonPath("$.mensaje").value("Evento en riesgo por condiciones meteorológicas"))
                .andExpect(jsonPath("$.probabilidadLluvia").value(80));
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(CONSULTA).header(HttpHeaders.AUTHORIZATION, bearer("ORGANIZADOR")))
                .andExpect(status().isOk());

        mvc.perform(get(URL + "/eventos/10/ultima").header(HttpHeaders.AUTHORIZATION, bearer("ESTUDIANTE")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.eventoId").value(10));
        mvc.perform(get(URL).param("eventoId", "10").header(HttpHeaders.AUTHORIZATION, bearer("ESTUDIANTE")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(1));
    }

    @Test
    void estudianteNoPuedeConsultarAlProveedor() throws Exception {
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(CONSULTA).header(HttpHeaders.AUTHORIZATION, bearer("ESTUDIANTE")))
                .andExpect(status().isForbidden());
    }

    @Test
    void sinTokenResponde401() throws Exception {
        mvc.perform(get(URL + "/1")).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void proveedorCaidoResponde503ConFormatoComun() throws Exception {
        when(proveedor.pronosticoPorHora(anyDouble(), anyDouble(), any(), any()))
                .thenThrow(new FeignException.ServiceUnavailable("caido",
                        Request.create(Request.HttpMethod.GET, "http://open-meteo", Map.of(), null, null, new RequestTemplate()),
                        null, Map.of()));

        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(CONSULTA).header(HttpHeaders.AUTHORIZATION, bearer("ADMINISTRADOR")))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.mensaje").value("El proveedor de clima no está disponible"));
    }

    @Test
    void validaCamposObligatorios() throws Exception {
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content("{}").header(HttpHeaders.AUTHORIZATION, bearer("ORGANIZADOR")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detalles.length()").value(5));
    }

    @Test
    void consultaInexistenteResponde404() throws Exception {
        mvc.perform(get(URL + "/999").header(HttpHeaders.AUTHORIZATION, bearer("ESTUDIANTE")))
                .andExpect(status().isNotFound());
    }

    private static String bearer(String rol) {
        Instant ahora = Instant.now();
        return "Bearer " + Jwts.builder()
                .subject("prueba@itch.edu.mx")
                .claim("usuarioId", 1)
                .claim("rol", rol)
                .claim("tipo", "ACCESS")
                .issuedAt(Date.from(ahora))
                .expiration(Date.from(ahora.plusSeconds(600)))
                .signWith(Keys.hmacShaKeyFor(SECRETO.getBytes(StandardCharsets.UTF_8)))
                .compact();
    }
}
