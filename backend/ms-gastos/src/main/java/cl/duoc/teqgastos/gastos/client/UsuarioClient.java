package cl.duoc.teqgastos.gastos.client;

import cl.duoc.teqgastos.gastos.model.Enums.Rol;
import cl.duoc.teqgastos.gastos.service.Excepciones;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

/**
 * Comunicación entre microservicios: ms-gastos le pregunta a ms-usuarios
 * si un usuario existe y qué rol tiene.
 */
@Component
public class UsuarioClient {

    private final RestClient rest;

    public UsuarioClient(@Value("${teqgastos.usuarios.url}") String baseUrl) {
        this.rest = RestClient.builder().baseUrl(baseUrl).build();
    }

    record UsuarioDto(Long id, String email, String nombre, Rol rol, boolean activo) {
    }

    /** Devuelve el rol del usuario o lanza una excepción si no existe o el servicio no responde. */
    public Rol rolDe(String email) {
        try {
            UsuarioDto u = rest.get()
                    .uri("/api/usuarios/email/{email}", email)
                    .retrieve()
                    .body(UsuarioDto.class);
            if (u == null || !u.activo()) {
                throw new Excepciones.NoPermitido("El usuario " + email + " no está activo");
            }
            return u.rol();
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode() == HttpStatus.NOT_FOUND) {
                throw new Excepciones.NoPermitido("El usuario " + email + " no existe");
            }
            throw e;
        } catch (ResourceAccessException e) {
            throw new Excepciones.ServicioNoDisponible("El servicio de usuarios no responde");
        }
    }
}
