package cl.duoc.teqgastos.usuarios;

import cl.duoc.teqgastos.usuarios.controller.UsuarioController;
import cl.duoc.teqgastos.usuarios.model.Rol;
import cl.duoc.teqgastos.usuarios.model.Usuario;
import cl.duoc.teqgastos.usuarios.service.Excepciones;
import cl.duoc.teqgastos.usuarios.service.UsuarioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UsuarioController.class)
class UsuarioControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private UsuarioService service;

    @Test
    void loginDevuelveElUsuarioSinContrasena() throws Exception {
        Usuario u = new Usuario("jefe@teqmed.cl", "Jefe", "hash", Rol.JEFATURA);
        u.setId(3L);
        when(service.login(any())).thenReturn(u);

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"jefe@teqmed.cl\",\"password\":\"clave123\",\"rol\":\"JEFATURA\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("JEFATURA"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void loginInvalidoDevuelve401() throws Exception {
        when(service.login(any())).thenThrow(new Excepciones.NoAutorizado("Correo o contraseña incorrectos"));

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"jefe@teqmed.cl\",\"password\":\"mala\",\"rol\":\"JEFATURA\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value("Correo o contraseña incorrectos"));
    }

    @Test
    void crearConCorreoNoCorporativoDevuelve400() throws Exception {
        mvc.perform(post("/api/usuarios").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"x@gmail.com\",\"nombre\":\"Persona\",\"password\":\"clave123\",\"rol\":\"TECNICO\"}"))
                .andExpect(status().isBadRequest());
    }
}
