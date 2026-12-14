package com.example.ProyectoBackEnd.service.impl;

import com.example.ProyectoBackEnd.dao.entity.TaskEntity;
import com.example.ProyectoBackEnd.repository.TaskRepositorio;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TaskServiceImplTest {

    @Mock
    private TaskRepositorio tareaRepositorio;

    @InjectMocks
    private TaskServiceImpl taskService;

    @Test
    @DisplayName("PU-01: Guardar tarea debe invocar tareaRepositorio.save con la entidad recibida")
    void guardarTarea_DebeLlamarSaveEnRepositorio() {
        TaskEntity tarea = new TaskEntity();

        taskService.guardarTarea(tarea);

        verify(tareaRepositorio, times(1)).save(tarea);
    }

    @Test
    @DisplayName("PU-02: Eliminar tarea debe invocar deleteById con el ID correspondiente")
    void eliminarTarea_DebeLlamarDeleteById() {
        int idTarea = 15;

        taskService.eliminarTarea(idTarea);

        verify(tareaRepositorio, times(1)).deleteById(idTarea);
    }

    @Test
    @DisplayName("PU-03: Buscar por ID existente debe retornar la tarea y si no existe retornar null")
    void buscarPorId_DebeRetornarEntidadONull() {
        TaskEntity existente = new TaskEntity();
        when(tareaRepositorio.findById(10)).thenReturn(Optional.of(existente));
        when(tareaRepositorio.findById(999)).thenReturn(Optional.empty());

        TaskEntity encontrada = taskService.buscarPorId(10);
        TaskEntity noEncontrada = taskService.buscarPorId(999);

        assertSame(existente, encontrada);
        assertNull(noEncontrada);
    }

    @Test
    @DisplayName("PU-04: Listar tareas paginadas debe solicitar orden descendente por idTarea")
    void listarTareasPaginadas_DebeConstruirPageableDescendentePorIdTarea() {
        Page<TaskEntity> paginaSimulada = new PageImpl<>(List.of(new TaskEntity(), new TaskEntity()));
        when(tareaRepositorio.findByUsuario_IdUsuario(eq(5), any(Pageable.class)))
                .thenReturn(paginaSimulada);

        Page<TaskEntity> resultado = taskService.listarTareasPaginadas(5, 0, 10);

        assertEquals(2, resultado.getContent().size());

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(tareaRepositorio).findByUsuario_IdUsuario(eq(5), pageableCaptor.capture());

        Pageable usado = pageableCaptor.getValue();
        assertEquals(0, usado.getPageNumber());
        assertEquals(10, usado.getPageSize());
        assertEquals(Sort.Direction.DESC, usado.getSort().getOrderFor("idTarea").getDirection());
    }

    @Test
    @DisplayName("PU-05: Listar tareas por usuario sin paginación explícita debe usar página 0, tamaño 100 y orden DESC")
    void listarTareasPorUsuario_DebeUsarTamano100PorDefecto() {
        Page<TaskEntity> paginaSimulada = new PageImpl<>(List.of(new TaskEntity()));
        when(tareaRepositorio.findByUsuario_IdUsuario(eq(3), any(Pageable.class)))
                .thenReturn(paginaSimulada);

        Page<TaskEntity> resultado = taskService.listarTareasPorUsuario(3);

        assertEquals(1, resultado.getContent().size());

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(tareaRepositorio).findByUsuario_IdUsuario(eq(3), pageableCaptor.capture());

        Pageable usado = pageableCaptor.getValue();
        assertEquals(0, usado.getPageNumber());
        assertEquals(100, usado.getPageSize());
        assertEquals(Sort.Direction.DESC, usado.getSort().getOrderFor("idTarea").getDirection());
    }
}