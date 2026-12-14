package com.example.ProyectoBackEnd.service.impl;

import com.example.ProyectoBackEnd.dao.entity.UsuarioEntity;
import com.example.ProyectoBackEnd.repository.UsuarioRepositorio;
import com.example.ProyectoBackEnd.service.UsuarioService;
import jakarta.transaction.Transactional;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UsuarioServiceImpl implements UsuarioService {

    @Autowired
    private UsuarioRepositorio usuarioRepositorio;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private boolean esHashBCrypt(String valor) {
        return valor != null && (valor.startsWith("$2a$") || valor.startsWith("$2b$") || valor.startsWith("$2y$"));
    }

    @Override
    public UsuarioEntity validarLogin(UsuarioEntity loginRequest) {
        UsuarioEntity user = usuarioRepositorio.findByUsuario(loginRequest.getUsuario());
        if (user == null || user.getEstado() == null || user.getEstado() != 1) {
            return null;
        }

        String claveIngresada = loginRequest.getContraseña();
        String claveGuardada = user.getContraseña();
        if (claveIngresada == null || claveGuardada == null) {
            return null;
        }

        // Caso 1: Contraseña ya hasheada con BCrypt
        if (esHashBCrypt(claveGuardada)) {
            if (passwordEncoder.matches(claveIngresada, claveGuardada)) {
                return user;
            }
            return null;
        }

        // Caso 2 (transición): Si en BD aún había una clave en texto plano, valida y la migra a BCrypt
        if (claveGuardada.equals(claveIngresada)) {
            user.setContraseña(passwordEncoder.encode(claveIngresada));
            usuarioRepositorio.save(user);
            return user;
        }

        return null;
    }

    @Override
    @Transactional
    public void eliminarUsuario(Integer id) {
        UsuarioEntity u = usuarioRepositorio.findById(id).orElse(null);
        if (u != null) {
            u.setEstado(0);
            u.setFechaEliminacion(LocalDateTime.now());
            usuarioRepositorio.save(u);
        }
    }

    @Override
    public List<UsuarioEntity> listarTodos() {
        return usuarioRepositorio.findAll();
    }

    @Override
    public void guardarUsuario(UsuarioEntity usuario) {
        if (usuario.getEstado() == null) {
            usuario.setEstado(1);
        }

        String clave = usuario.getContraseña();
        if (clave != null && !clave.isBlank()) {
            // Si es edición y no envían nueva clave, conservar la actual de BD
            if (usuario.getIdUsuario() != null && usuario.getIdUsuario() > 0) {
                UsuarioEntity actual = usuarioRepositorio.findById(usuario.getIdUsuario()).orElse(null);
                if (actual != null && !esHashBCrypt(clave)) {
                    usuario.setContraseña(passwordEncoder.encode(clave));
                } else if (actual != null && clave.equals(actual.getContraseña())) {
                    usuario.setContraseña(actual.getContraseña());
                } else if (!esHashBCrypt(clave)) {
                    usuario.setContraseña(passwordEncoder.encode(clave));
                }
            } else if (!esHashBCrypt(clave)) {
                usuario.setContraseña(passwordEncoder.encode(clave));
            }
        }

        usuarioRepositorio.save(usuario);
    }

    @Override
    public UsuarioEntity buscarPorId(Integer id) {
        return usuarioRepositorio.findById(id).orElse(null);
    }

    @Override
    public List<UsuarioEntity> listarEliminados() {
        return usuarioRepositorio.findByEstado(0);
    }

    @Override
    public UsuarioEntity buscarPorNombre(String usuario) {
        return usuarioRepositorio.findByUsuario(usuario);
    }
}