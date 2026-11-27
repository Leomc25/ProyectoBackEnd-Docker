/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.example.ProyectoBackEnd.aspect;

import com.example.ProyectoBackEnd.dao.entity.AuditoriaEntity;
import com.example.ProyectoBackEnd.dao.entity.TaskEntity;
import com.example.ProyectoBackEnd.dao.entity.UsuarioEntity;
import com.example.ProyectoBackEnd.repository.AuditoriaRepositorio;
import com.example.ProyectoBackEnd.repository.UsuarioRepositorio;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.time.LocalDateTime;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Aspect
@Component
public class LogginAspect {

    private final Logger logger = LoggerFactory.getLogger(this.getClass());

    @Autowired
    private AuditoriaRepositorio auditoriaRepositorio;

    @Autowired
    private UsuarioRepositorio usuarioRepositorio;

    @Around("execution(* com.example.ProyectoBackEnd.service.*.*(..))")
    public Object medirTiempoYRegistrar(ProceedingJoinPoint joinPoint) throws Throwable {
        long inicio = System.currentTimeMillis();
        String nombreMetodo = joinPoint.getSignature().getName();

        // Excluir métodos auxiliares internos para no ensuciar la auditoría
        if ("buscarPorNombre".equals(nombreMetodo)
                || "buscarPorId".equals(nombreMetodo)
                || nombreMetodo.toLowerCase().contains("auditoria")) {
            return joinPoint.proceed();
        }

        // Detectar si guardarTarea es CREACIÓN (id null/0) o EDICIÓN (id > 0) antes de proceder
        boolean esEdicionTarea = false;
        String detalleTarea = "";
        Object[] args = joinPoint.getArgs();

        if ("guardarTarea".equals(nombreMetodo) && args.length > 0 && args[0] instanceof TaskEntity) {
            TaskEntity tareaArg = (TaskEntity) args[0];
            esEdicionTarea = (tareaArg.getIdTarea() != null && tareaArg.getIdTarea() > 0);
            String titulo = tareaArg.getTitulo() != null ? tareaArg.getTitulo() : "";
            String estado = tareaArg.getEstado() != null ? tareaArg.getEstado() : "";
            if (esEdicionTarea) {
                detalleTarea = "Actualizó tarea #" + tareaArg.getIdTarea() + " (" + titulo + ") a estado: " + estado;
            } else {
                detalleTarea = "Creó tarea: " + titulo + " [" + estado + "]";
            }
        } else if ("eliminarTarea".equals(nombreMetodo) && args.length > 0) {
            detalleTarea = "Eliminó tarea #" + args[0];
        }

        // Identificar el usuario antes de ejecutar
        String usuarioDetectado = identificarUsuario(joinPoint, nombreMetodo);

        try {
            Object resultado = joinPoint.proceed();
            long tiempoTotal = System.currentTimeMillis() - inicio;

            // Si era validación de login y retornó null (falló), no registrar "Inició sesión"
            if ("validarLogin".equals(nombreMetodo) && resultado == null) {
                return null;
            }

            // Si el método devolvió un UsuarioEntity (ej. login exitoso), aseguramos su nombre
            if (resultado instanceof UsuarioEntity) {
                usuarioDetectado = ((UsuarioEntity) resultado).getUsuario();
            }

            // Registrar en BD con el detalle enriquecido si existe
            String operacionParaRegistrar = !detalleTarea.isEmpty() ? detalleTarea : nombreMetodo;
            registrarEnBaseDeDatos(operacionParaRegistrar, tiempoTotal, usuarioDetectado);

            logger.info("Operación {} completada en {} ms por {}", nombreMetodo, tiempoTotal, usuarioDetectado);
            return resultado;

        } catch (Throwable e) {
            long tiempoTotal = System.currentTimeMillis() - inicio;
            registrarEnBaseDeDatos("ERROR: " + nombreMetodo, tiempoTotal, usuarioDetectado);
            logger.error("Error en {}: {}", nombreMetodo, e.getMessage());
            throw e;
        }
    }

    private String identificarUsuario(ProceedingJoinPoint joinPoint, String nombreMetodo) {
        // Prioridad 1: Header HTTP 'X-Usuario-Logueado' o Sesión HTTP
        try {
            ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attrs != null) {
                HttpServletRequest request = attrs.getRequest();
                String headerUsuario = request.getHeader("X-Usuario-Logueado");
                if (headerUsuario != null && !headerUsuario.trim().isEmpty() && !"null".equalsIgnoreCase(headerUsuario.trim())) {
                    return headerUsuario.trim();
                }

                HttpSession session = request.getSession(false);
                if (session != null) {
                    UsuarioEntity ue = (UsuarioEntity) session.getAttribute("usuarioLogeado");
                    if (ue == null) {
                        ue = (UsuarioEntity) session.getAttribute("usuarioLogueado");
                    }
                    if (ue != null) {
                        return ue.getUsuario();
                    }
                }
            }
        } catch (Exception ignored) {
        }

        // Prioridad 2: Extraer usuario de los argumentos del método (TaskEntity, UsuarioEntity, ID o String)
        Object[] args = joinPoint.getArgs();
        for (Object arg : args) {
            if (arg instanceof UsuarioEntity) {
                return ((UsuarioEntity) arg).getUsuario();
            }
            if (arg instanceof TaskEntity) {
                TaskEntity te = (TaskEntity) arg;
                if (te.getUsuario() != null) {
                    if (te.getUsuario().getUsuario() != null) {
                        return te.getUsuario().getUsuario();
                    }
                    if (te.getUsuario().getIdUsuario() > 0) {
                        return usuarioRepositorio.findById(te.getUsuario().getIdUsuario())
                                .map(UsuarioEntity::getUsuario)
                                .orElse(null);
                    }
                }
            }
            // Si es listarTareasPorUsuario(int idUsuario), buscamos el usuario por su ID
            if (arg instanceof Integer && "listarTareasPorUsuario".equals(nombreMetodo)) {
                Integer idUser = (Integer) arg;
                return usuarioRepositorio.findById(idUser)
                        .map(UsuarioEntity::getUsuario)
                        .orElse(null);
            }
            if (arg instanceof String && !((String) arg).trim().isEmpty()) {
                return (String) arg;
            }
        }

        return null;
    }

    private void registrarEnBaseDeDatos(String metodoOriginal, long ms, String usuarioNombre) {
        try {
            String operacionAmigable;

            // Si ya viene formateado con detalle de tarea, lo usamos directo
            if (metodoOriginal.startsWith("Creó tarea:")
                    || metodoOriginal.startsWith("Actualizó tarea #")
                    || metodoOriginal.startsWith("Eliminó tarea #")) {
                operacionAmigable = metodoOriginal;
            } else {
                switch (metodoOriginal) {
                    case "loginAccion":
                    case "validarLogin":
                        operacionAmigable = "Inició sesión";
                        break;
                    case "cerrarSesion":
                    case "LogOut":
                        operacionAmigable = "Cerró sesión";
                        break;
                    case "listarTodos":
                        operacionAmigable = "Ingresó a Gestión de Usuarios";
                        break;
                    case "listarEliminados":
                        operacionAmigable = "Ingresó al módulo de Usuarios Eliminados";
                        break;
                    case "guardarUsuario":
                        operacionAmigable = "Registró o actualizó un usuario";
                        break;
                    case "eliminarUsuario":
                        operacionAmigable = "Desactivó un usuario (Baja lógica)";
                        break;
                    case "reactivarUsuario":
                        operacionAmigable = "Reactivó un usuario";
                        break;
                    case "listarPaginado":
                    case "listarPorUsuario":
                    case "listarTareasPorUsuario":
                        operacionAmigable = "Visualizó el panel de tareas";
                        break;
                    case "guardarTarea":
                        operacionAmigable = "Creó o editó una tarea";
                        break;
                    case "cambiarEstado":
                        operacionAmigable = "Cambió el estado de una tarea";
                        break;
                    case "eliminarTarea":
                        operacionAmigable = "Eliminó una tarea";
                        break;
                    default:
                        operacionAmigable = "Ejecutó: " + metodoOriginal;
                }
            }

            AuditoriaEntity audit = new AuditoriaEntity();
            audit.setFechaHora(LocalDateTime.now());
            audit.setOperacion(operacionAmigable);
            audit.setMilisegundos(ms);

            if (usuarioNombre != null && !usuarioNombre.trim().isEmpty()) {
                UsuarioEntity user = usuarioRepositorio.findByUsuario(usuarioNombre.trim());
                if (user != null) {
                    audit.setUsuario(user);
                }
            }

            auditoriaRepositorio.save(audit);
        } catch (Exception e) {
            logger.error("Error al auditar: " + e.getMessage());
        }
    }
}