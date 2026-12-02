package cl.duoc.teqgastos.usuarios.dto;

import cl.duoc.teqgastos.usuarios.model.Rol;
import cl.duoc.teqgastos.usuarios.model.Usuario;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Objetos que entran y salen por la API (nunca se expone el hash de la contraseña). */
public final class Dtos {

    private Dtos() {
    }

    public record LoginRequest(
            @NotBlank(message = "El correo es obligatorio") @Email(message = "Correo no válido") String email,
            @NotBlank(message = "La contraseña es obligatoria") String password,
            @NotNull(message = "El rol es obligatorio") Rol rol) {
    }

    public record UsuarioRequest(
            @NotBlank(message = "El correo es obligatorio")
            @Email(message = "Correo no válido")
            @Pattern(regexp = "(?i).+@teqmed\\.cl$", message = "Debe ser un correo @teqmed.cl")
            String email,
            @NotBlank(message = "El nombre es obligatorio") @Size(min = 3, max = 120) String nombre,
            @Size(min = 6, message = "La contraseña debe tener al menos 6 caracteres") String password,
            @NotNull(message = "El rol es obligatorio") Rol rol) {
    }

    public record UsuarioResponse(Long id, String email, String nombre, Rol rol, boolean activo) {
        public static UsuarioResponse de(Usuario u) {
            return new UsuarioResponse(u.getId(), u.getEmail(), u.getNombre(), u.getRol(), u.isActivo());
        }
    }

    public record ErrorResponse(int status, String mensaje) {
    }
}
