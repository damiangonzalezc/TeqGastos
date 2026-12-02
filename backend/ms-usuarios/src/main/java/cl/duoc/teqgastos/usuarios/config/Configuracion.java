package cl.duoc.teqgastos.usuarios.config;

import cl.duoc.teqgastos.usuarios.model.Rol;
import cl.duoc.teqgastos.usuarios.model.Usuario;
import cl.duoc.teqgastos.usuarios.repository.UsuarioRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class Configuracion {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** Usuarios de prueba (contraseña: clave123). Solo se crean si la tabla está vacía. */
    @Bean
    CommandLineRunner datosIniciales(UsuarioRepository repo, PasswordEncoder encoder) {
        return args -> {
            if (repo.count() > 0) return;
            String clave = encoder.encode("clave123");
            repo.save(new Usuario("tecnico@teqmed.cl", "Tecnico Terreno", clave, Rol.TECNICO));
            repo.save(new Usuario("ana@teqmed.cl", "Ana Rojas", clave, Rol.TECNICO));
            repo.save(new Usuario("jefe@teqmed.cl", "Jefe Servicio", clave, Rol.JEFATURA));
            repo.save(new Usuario("finanzas@teqmed.cl", "Finanzas TEQMED", clave, Rol.FINANZAS));
        };
    }
}
