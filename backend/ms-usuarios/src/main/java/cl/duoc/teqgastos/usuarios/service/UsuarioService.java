package cl.duoc.teqgastos.usuarios.service;

import cl.duoc.teqgastos.usuarios.dto.Dtos.LoginRequest;
import cl.duoc.teqgastos.usuarios.dto.Dtos.UsuarioRequest;
import cl.duoc.teqgastos.usuarios.model.Usuario;
import cl.duoc.teqgastos.usuarios.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UsuarioService {

    private final UsuarioRepository repo;
    private final PasswordEncoder encoder;

    public UsuarioService(UsuarioRepository repo, PasswordEncoder encoder) {
        this.repo = repo;
        this.encoder = encoder;
    }

    /** Valida correo, contraseña y que el usuario tenga el rol con el que intenta entrar. */
    @Transactional(readOnly = true)
    public Usuario login(LoginRequest req) {
        Usuario u = repo.findByEmailIgnoreCase(req.email().trim())
                .orElseThrow(() -> new Excepciones.NoAutorizado("Correo o contraseña incorrectos"));
        if (!u.isActivo() || !encoder.matches(req.password(), u.getPasswordHash())) {
            throw new Excepciones.NoAutorizado("Correo o contraseña incorrectos");
        }
        if (u.getRol() != req.rol()) {
            throw new Excepciones.NoAutorizado("Este usuario no tiene el rol " + req.rol());
        }
        return u;
    }

    @Transactional(readOnly = true)
    public List<Usuario> listar() {
        return repo.findAll();
    }

    @Transactional(readOnly = true)
    public Usuario obtener(Long id) {
        return repo.findById(id).orElseThrow(() -> new Excepciones.NoEncontrado("Usuario " + id + " no existe"));
    }

    @Transactional(readOnly = true)
    public Usuario obtenerPorEmail(String email) {
        return repo.findByEmailIgnoreCase(email.trim())
                .orElseThrow(() -> new Excepciones.NoEncontrado("Usuario " + email + " no existe"));
    }

    @Transactional
    public Usuario crear(UsuarioRequest req) {
        if (req.password() == null || req.password().isBlank()) {
            throw new Excepciones.DatoInvalido("La contraseña es obligatoria");
        }
        String email = req.email().trim().toLowerCase();
        if (repo.existsByEmailIgnoreCase(email)) {
            throw new Excepciones.Conflicto("Ya existe un usuario con el correo " + email);
        }
        return repo.save(new Usuario(email, req.nombre().trim(), encoder.encode(req.password()), req.rol()));
    }

    /** Actualiza nombre, rol y, si viene, la contraseña. El correo no se cambia. */
    @Transactional
    public Usuario actualizar(Long id, UsuarioRequest req) {
        Usuario u = obtener(id);
        u.setNombre(req.nombre().trim());
        u.setRol(req.rol());
        if (req.password() != null && !req.password().isBlank()) {
            u.setPasswordHash(encoder.encode(req.password()));
        }
        return repo.save(u);
    }

    @Transactional
    public void eliminar(Long id) {
        if (!repo.existsById(id)) {
            throw new Excepciones.NoEncontrado("Usuario " + id + " no existe");
        }
        repo.deleteById(id);
    }
}
