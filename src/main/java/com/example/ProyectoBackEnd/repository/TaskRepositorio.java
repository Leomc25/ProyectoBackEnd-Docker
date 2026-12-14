/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package com.example.ProyectoBackEnd.repository;

import com.example.ProyectoBackEnd.dao.entity.TaskEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.query.Param;
import org.springframework.data.rest.core.annotation.RepositoryRestResource;
import org.springframework.data.rest.core.annotation.RestResource;
import org.springframework.security.access.prepost.PostAuthorize;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.CrossOrigin;

@RepositoryRestResource(path = "tareas-rest")
@CrossOrigin(origins = "http://localhost:3000")
public interface TaskRepositorio extends JpaRepository<TaskEntity, Integer>{
    
    @RestResource(path = "porUsuario")
    Page<TaskEntity> findByUsuario_IdUsuario(@Param("id") Integer idUsuario, Pageable pageable); 
    
    // 1. Bloquea lectura directa por ID (GET /api/tareas-rest/{id}) si no es dueño ni ADMIN
    @Override
    @PostAuthorize("hasRole('ADMIN') or (returnObject.isPresent() and returnObject.get().usuario.usuario == authentication.name)")
    Optional<TaskEntity> findById(Integer id);

    // 2. Bloquea edición (PUT/PATCH) si la tarea no pertenece al usuario autenticado ni es ADMIN
    @Override
    @PreAuthorize("hasRole('ADMIN') or #entity.idTarea == null or @taskRepositorio.existsByIdTareaAndUsuario_Usuario(#entity.idTarea, authentication.name)")
    <S extends TaskEntity> S save(@Param("entity") S entity);

    // 3. Bloquea eliminación directa por ID (DELETE /api/tareas-rest/{id})
    @Override
    @PreAuthorize("hasRole('ADMIN') or @taskRepositorio.existsByIdTareaAndUsuario_Usuario(#id, authentication.name)")
    void deleteById(@Param("id") Integer id);

    // Consulta derivada de Spring Data JPA para validar propiedad
    boolean existsByIdTareaAndUsuario_Usuario(Integer idTarea, String usuario);
}
