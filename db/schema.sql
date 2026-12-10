-- Esquema de la base de datos de ms-clima (MySQL 8).
-- Corresponde a la entidad ConsultaClima; la aplicacion arranca con JPA_DDL_AUTO=validate.
CREATE DATABASE IF NOT EXISTS eventoitch_clima
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE eventoitch_clima;

-- Pronostico consultado para el horario de un evento. Se guarda para reutilizar consultas recientes
-- del mismo evento, horario y lugar, y para el historial de alertas de riesgo.
CREATE TABLE IF NOT EXISTS consultas_clima (
  id                   BIGINT       NOT NULL AUTO_INCREMENT,
  evento_id            BIGINT       NOT NULL,
  fecha_evento         DATE         NOT NULL,
  hora_inicio          TIME(6)      NOT NULL,
  hora_fin             TIME(6)      NOT NULL,
  es_al_aire_libre     BOOLEAN      NOT NULL,
  ciudad               VARCHAR(100) NOT NULL,
  latitud              DOUBLE       NOT NULL,
  longitud             DOUBLE       NOT NULL,
  temperatura          DOUBLE       NOT NULL COMMENT 'Promedio en el horario del evento, en grados C',
  probabilidad_lluvia  INT          NOT NULL COMMENT 'Maxima en el horario del evento, en %',
  condicion_climatica  VARCHAR(60)  NOT NULL COMMENT 'Condicion mas severa en el horario del evento',
  velocidad_viento     DOUBLE       NOT NULL COMMENT 'Maxima en el horario del evento, en km/h',
  fecha_consulta       DATETIME(6)  NOT NULL,
  alerta_riesgo        BOOLEAN      NOT NULL,
  PRIMARY KEY (id),
  INDEX idx_consultas_clima_evento (evento_id, fecha_consulta)
);
