package mx.edu.itch.eventoitch.clima.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Resultado de una consulta de pronóstico para el horario de un evento (entidad Clima del documento del
 * proyecto). Además de los atributos del PDF guarda fecha y horario del evento para reutilizar consultas.
 */
@Entity
@Table(name = "consultas_clima")
@Getter
@Setter
@NoArgsConstructor
public class ConsultaClima {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "evento_id", nullable = false)
    private Long eventoId;

    @Column(name = "fecha_evento", nullable = false)
    private LocalDate fechaEvento;

    @Column(name = "hora_inicio", nullable = false)
    private LocalTime horaInicio;

    @Column(name = "hora_fin", nullable = false)
    private LocalTime horaFin;

    @Column(name = "es_al_aire_libre", nullable = false)
    private boolean esAlAireLibre;

    @Column(nullable = false, length = 100)
    private String ciudad;

    @Column(nullable = false)
    private Double latitud;

    @Column(nullable = false)
    private Double longitud;

    /** Temperatura promedio en el horario del evento, en °C. */
    @Column(nullable = false)
    private Double temperatura;

    /** Probabilidad de lluvia máxima en el horario del evento, en %. */
    @Column(name = "probabilidad_lluvia", nullable = false)
    private Integer probabilidadLluvia;

    /** Condición más severa en el horario del evento. */
    @Column(name = "condicion_climatica", nullable = false, length = 60)
    private String condicionClimatica;

    /** Velocidad máxima del viento en el horario del evento, en km/h. */
    @Column(name = "velocidad_viento", nullable = false)
    private Double velocidadViento;

    @Column(name = "fecha_consulta", nullable = false)
    private Instant fechaConsulta;

    @Column(name = "alerta_riesgo", nullable = false)
    private boolean alertaRiesgo;
}
