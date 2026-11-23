package mx.edu.itch.eventoitch.clima.security;

import mx.edu.itch.eventoitch.clima.entity.TipoUsuario;

/**
 * Identidad extraída de un access token válido.
 */
public record UsuarioAutenticado(Long usuarioId, String username, TipoUsuario rol) {
}
