/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.example.ProyectoBackEnd.config;
import com.example.ProyectoBackEnd.dao.entity.UsuarioEntity;
import com.example.ProyectoBackEnd.repository.UsuarioRepositorio;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.lang.reflect.Method;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class SecurityFilter implements Filter {

    @Autowired
    private UsuarioRepositorio usuarioRepositorio;

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;
        String path = req.getRequestURI();
        String metodo = req.getMethod();

        // Asegurar cabeceras CORS para que el navegador permita leer los errores 401/403
        res.setHeader("Access-Control-Allow-Origin", "http://localhost:3000");
        res.setHeader("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
        res.setHeader("Access-Control-Allow-Headers", "Content-Type, Authorization, X-Usuario-Logueado");
        res.setHeader("Access-Control-Expose-Headers", "X-Usuario-Logueado");

        // 1. Permitir siempre el preflight OPTIONS de CORS
        if ("OPTIONS".equalsIgnoreCase(metodo)) {
            res.setStatus(HttpServletResponse.SC_OK);
            return;
        }

        // 2. Proteger rutas exclusivas de Administración (/api/auditoria y /api/usuarios)
        if (path.startsWith("/api/auditoria") || path.startsWith("/api/usuarios")) {
            String usuarioHeader = req.getHeader("X-Usuario-Logueado");

            // Si alguien entra directo por URL en el navegador o sin sesión activa
            if (usuarioHeader == null || usuarioHeader.trim().isEmpty() || "null".equalsIgnoreCase(usuarioHeader.trim())) {
                res.setStatus(HttpServletResponse.SC_UNAUTHORIZED); // 401
                res.setContentType("application/json;charset=UTF-8");
                res.getWriter().write("{\"error\": \"No autorizado: Debe iniciar sesión para acceder a este recurso.\"}");
                return;
            }

            // Buscar el usuario en la Base de Datos y verificar si es ADMIN
            UsuarioEntity user = usuarioRepositorio.findByUsuario(usuarioHeader.trim());
            if (user == null || !esUsuarioAdmin(user)) {
                res.setStatus(HttpServletResponse.SC_FORBIDDEN); // 403
                res.setContentType("application/json;charset=UTF-8");
                res.getWriter().write("{\"error\": \"Acceso denegado: Se requieren permisos de Administrador.\"}");
                return;
            }
        }

        // 3. Proteger el endpoint de Tareas para que requiera sesión iniciada
        if (path.startsWith("/api/tareas") || path.startsWith("/api/tareas-rest")) {
            String usuarioHeader = req.getHeader("X-Usuario-Logueado");
            if (usuarioHeader == null || usuarioHeader.trim().isEmpty() || "null".equalsIgnoreCase(usuarioHeader.trim())) {
                res.setStatus(HttpServletResponse.SC_UNAUTHORIZED); // 401
                res.setContentType("application/json;charset=UTF-8");
                res.getWriter().write("{\"error\": \"No autorizado: Inicie sesión para gestionar tareas.\"}");
                return;
            }
        }

        chain.doFilter(request, response);
    }

    // Verifica de forma segura si el UsuarioEntity es Administrador
    private boolean esUsuarioAdmin(UsuarioEntity user) {
        try {
            // 1. Validar por username directo ("admin")
            if (user.getUsuario() != null && "admin".equalsIgnoreCase(user.getUsuario().trim())) {
                return true;
            }
            // 2. Validar si existe getRol() en UsuarioEntity (sea String o Entidad Rol)
            for (Method m : user.getClass().getMethods()) {
                if (m.getName().equalsIgnoreCase("getRol") && m.getParameterCount() == 0) {
                    Object rolObj = m.invoke(user);
                    if (rolObj != null) {
                        String rolTexto = rolObj.toString().toUpperCase();
                        if (rolTexto.contains("ADMIN")) {
                            return true;
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return false;
    }
}