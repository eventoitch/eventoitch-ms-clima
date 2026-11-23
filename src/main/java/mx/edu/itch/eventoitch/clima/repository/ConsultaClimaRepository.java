package mx.edu.itch.eventoitch.clima.repository;

import mx.edu.itch.eventoitch.clima.entity.ConsultaClima;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public interface ConsultaClimaRepository extends JpaRepository<ConsultaClima, Long> {

    Optional<ConsultaClima> findFirstByEventoIdOrderByFechaConsultaDesc(Long eventoId);

    Page<ConsultaClima> findAllByEventoId(Long eventoId, Pageable pageable);

    /**
     * Consultas del mismo evento, horario y lugar hechas después de {@code desde}, la más reciente primero.
     */
    @Query("""
            select c from ConsultaClima c
            where c.eventoId = :eventoId and c.fechaEvento = :fecha
              and c.horaInicio = :inicio and c.horaFin = :fin
              and c.latitud = :latitud and c.longitud = :longitud
              and c.esAlAireLibre = :alAireLibre and c.fechaConsulta > :desde
            order by c.fechaConsulta desc
            """)
    List<ConsultaClima> buscarRecientes(Long eventoId, LocalDate fecha, LocalTime inicio, LocalTime fin,
                                        Double latitud, Double longitud, boolean alAireLibre, Instant desde);
}
