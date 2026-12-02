package cl.duoc.teqgastos.usuarios.controller;

import cl.duoc.teqgastos.usuarios.dto.Dtos.LoginRequest;
import cl.duoc.teqgastos.usuarios.dto.Dtos.UsuarioRequest;
import cl.duoc.teqgastos.usuarios.dto.Dtos.UsuarioResponse;
import cl.duoc.teqgastos.usuarios.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class UsuarioController {

    private final UsuarioService service;

    public UsuarioController(UsuarioService service) {
        this.service = service;
    }

    @Operation(summary = "Inicia sesión con correo, contraseña y rol")
    @PostMapping("/auth/login")
    public UsuarioResponse login(@Valid @RequestBody LoginRequest req) {
        return UsuarioResponse.de(service.login(req));
    }

    @Operation(summary = "Lista todos los usuarios")
    @GetMapping("/usuarios")
    public List<UsuarioResponse> listar() {
        return service.listar().stream().map(UsuarioResponse::de).toList();
    }

    @Operation(summary = "Obtiene un usuario por id")
    @GetMapping("/usuarios/{id}")
    public UsuarioResponse obtener(@PathVariable Long id) {
        return UsuarioResponse.de(service.obtener(id));
    }

    @Operation(summary = "Obtiene un usuario por correo (lo usa ms-gastos para validar al técnico)")
    @GetMapping("/usuarios/email/{email}")
    public UsuarioResponse obtenerPorEmail(@PathVariable String email) {
        return UsuarioResponse.de(service.obtenerPorEmail(email));
    }

    @Operation(summary = "Crea un usuario")
    @PostMapping("/usuarios")
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioResponse crear(@Valid @RequestBody UsuarioRequest req) {
        return UsuarioResponse.de(service.crear(req));
    }

    @Operation(summary = "Actualiza nombre, rol o contraseña de un usuario")
    @PutMapping("/usuarios/{id}")
    public UsuarioResponse actualizar(@PathVariable Long id, @Valid @RequestBody UsuarioRequest req) {
        return UsuarioResponse.de(service.actualizar(id, req));
    }

    @Operation(summary = "Elimina un usuario")
    @DeleteMapping("/usuarios/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id) {
        service.eliminar(id);
    }
}
