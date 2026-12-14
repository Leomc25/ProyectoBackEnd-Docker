package com.example.ProyectoBackEnd;

import com.example.ProyectoBackEnd.dao.entity.UsuarioEntity;
import com.example.ProyectoBackEnd.service.UsuarioService;
import jakarta.transaction.Transactional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class ProyectoBackEndApplicationTests {

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    @DisplayName("1. Carga del contexto de Spring Boot")
    void contextLoads() {
        assertNotNull(usuarioService);
        assertNotNull(passwordEncoder);
    }

    @Test
    @Transactional
    @DisplayName("2. Guardar usuario nuevo debe encriptar la contraseña con BCrypt (con rollback automático)")
    void guardarUsuarioNuevo_DebeEncriptarClave() {
        UsuarioEntity nuevo = new UsuarioEntity();
        nuevo.setUsuario("test_springboot_junit");
        nuevo.setContraseña("clavePlana123");
        nuevo.setRol("USER");

        usuarioService.guardarUsuario(nuevo);

        UsuarioEntity guardado = usuarioService.buscarPorNombre("test_springboot_junit");
        assertNotNull(guardado);
        assertEquals(1, guardado.getEstado());
        assertNotEquals("clavePlana123", guardado.getContraseña());
        assertTrue(guardado.getContraseña().startsWith("$2a$"));
        assertTrue(passwordEncoder.matches("clavePlana123", guardado.getContraseña()));
    }

    @Test
    @DisplayName("3. Login con usuario real 'admin' y clave correcta debe autenticar")
    void validarLogin_AdminValido_DebeRetornarUsuario() {
        UsuarioEntity request = new UsuarioEntity();
        request.setUsuario("admin");
        request.setContraseña("1234");

        UsuarioEntity resultado = usuarioService.validarLogin(request);

        assertNotNull(resultado);
        assertEquals("admin", resultado.getUsuario());
        assertEquals("ADMIN", resultado.getRol());
    }

    @Test
    @DisplayName("4. Login con contraseña incorrecta debe devolver null")
    void validarLogin_ClaveIncorrecta_DebeRetornarNull() {
        UsuarioEntity request = new UsuarioEntity();
        request.setUsuario("admin");
        request.setContraseña("clave_incorrecta_999");

        UsuarioEntity resultado = usuarioService.validarLogin(request);

        assertNull(resultado);
    }

    @Test
    @Transactional
    @DisplayName("5. Eliminación lógica debe cambiar estado a 0 sin afectar BD real (rollback)")
    void eliminarUsuario_DebeCambiarEstadoACero() {
        UsuarioEntity temp = new UsuarioEntity();
        temp.setUsuario("temp_eliminar_junit");
        temp.setContraseña("1234");
        temp.setRol("USER");
        usuarioService.guardarUsuario(temp);

        UsuarioEntity creado = usuarioService.buscarPorNombre("temp_eliminar_junit");
        assertNotNull(creado);

        usuarioService.eliminarUsuario(creado.getIdUsuario());

        UsuarioEntity eliminado = usuarioService.buscarPorId(creado.getIdUsuario());
        assertEquals(0, eliminado.getEstado());
        assertNotNull(eliminado.getFechaEliminacion());
    }
}