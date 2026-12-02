package cl.duoc.teqgastos.usuarios;

import cl.duoc.teqgastos.usuarios.dto.Dtos.LoginRequest;
import cl.duoc.teqgastos.usuarios.dto.Dtos.UsuarioRequest;
import cl.duoc.teqgastos.usuarios.model.Rol;
import cl.duoc.teqgastos.usuarios.model.Usuario;
import cl.duoc.teqgastos.usuarios.repository.UsuarioRepository;
import cl.duoc.teqgastos.usuarios.service.Excepciones;
import cl.duoc.teqgastos.usuarios.service.UsuarioService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class UsuarioServiceTest {

    private UsuarioRepository repo;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private UsuarioService service;
    private Usuario tecnico;

    @BeforeEach
    void setUp() {
        repo = mock(UsuarioRepository.class);
        service = new UsuarioService(repo, encoder);
        tecnico = new Usuario("tecnico@teqmed.cl", "Tecnico", encoder.encode("clave123"), Rol.TECNICO);
        tecnico.setId(1L);
        when(repo.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void loginCorrecto() {
        when(repo.findByEmailIgnoreCase("tecnico@teqmed.cl")).thenReturn(Optional.of(tecnico));
        Usuario u = service.login(new LoginRequest("tecnico@teqmed.cl", "clave123", Rol.TECNICO));
        assertEquals(1L, u.getId());
    }

    @Test
    void loginConClaveIncorrectaFalla() {
        when(repo.findByEmailIgnoreCase("tecnico@teqmed.cl")).thenReturn(Optional.of(tecnico));
        assertThrows(Excepciones.NoAutorizado.class,
                () -> service.login(new LoginRequest("tecnico@teqmed.cl", "otra123", Rol.TECNICO)));
    }

    @Test
    void loginConRolDistintoFalla() {
        when(repo.findByEmailIgnoreCase("tecnico@teqmed.cl")).thenReturn(Optional.of(tecnico));
        assertThrows(Excepciones.NoAutorizado.class,
                () -> service.login(new LoginRequest("tecnico@teqmed.cl", "clave123", Rol.JEFATURA)));
    }

    @Test
    void loginDeUsuarioInexistenteFalla() {
        when(repo.findByEmailIgnoreCase(any())).thenReturn(Optional.empty());
        assertThrows(Excepciones.NoAutorizado.class,
                () -> service.login(new LoginRequest("nadie@teqmed.cl", "clave123", Rol.TECNICO)));
    }

    @Test
    void crearCifraLaContrasena() {
        when(repo.existsByEmailIgnoreCase("nuevo@teqmed.cl")).thenReturn(false);
        Usuario u = service.crear(new UsuarioRequest("Nuevo@teqmed.cl", "Nuevo Usuario", "clave123", Rol.TECNICO));
        assertEquals("nuevo@teqmed.cl", u.getEmail());
        assertNotEquals("clave123", u.getPasswordHash());
        assertTrue(encoder.matches("clave123", u.getPasswordHash()));
    }

    @Test
    void crearConCorreoRepetidoFalla() {
        when(repo.existsByEmailIgnoreCase("tecnico@teqmed.cl")).thenReturn(true);
        assertThrows(Excepciones.Conflicto.class,
                () -> service.crear(new UsuarioRequest("tecnico@teqmed.cl", "Otro", "clave123", Rol.TECNICO)));
    }

    @Test
    void crearSinContrasenaFalla() {
        assertThrows(Excepciones.DatoInvalido.class,
                () -> service.crear(new UsuarioRequest("x@teqmed.cl", "Sin Clave", "", Rol.TECNICO)));
    }

    @Test
    void actualizarCambiaRolYMantieneClaveSiNoViene() {
        String hashAnterior = tecnico.getPasswordHash();
        when(repo.findById(1L)).thenReturn(Optional.of(tecnico));
        Usuario u = service.actualizar(1L, new UsuarioRequest("tecnico@teqmed.cl", "Jefe Nuevo", null, Rol.JEFATURA));
        assertEquals(Rol.JEFATURA, u.getRol());
        assertEquals("Jefe Nuevo", u.getNombre());
        assertEquals(hashAnterior, u.getPasswordHash());
    }

    @Test
    void obtenerInexistenteFalla() {
        when(repo.findById(9L)).thenReturn(Optional.empty());
        assertThrows(Excepciones.NoEncontrado.class, () -> service.obtener(9L));
    }

    @Test
    void eliminarInexistenteFalla() {
        when(repo.existsById(9L)).thenReturn(false);
        assertThrows(Excepciones.NoEncontrado.class, () -> service.eliminar(9L));
    }

    @Test
    void eliminarExistenteLlamaAlRepositorio() {
        when(repo.existsById(1L)).thenReturn(true);
        service.eliminar(1L);
        verify(repo).deleteById(1L);
    }
}
