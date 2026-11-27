package com.example.ProyectoBackEnd.controller;

import com.example.ProyectoBackEnd.dao.entity.TaskEntity;
import com.example.ProyectoBackEnd.service.TaskService;
import java.util.List;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/tareas")
@CrossOrigin(
    origins = "http://localhost:3000",
    allowedHeaders = "*",
    exposedHeaders = "X-Usuario-Logueado",
    methods = {RequestMethod.GET, RequestMethod.POST, RequestMethod.PUT, RequestMethod.DELETE, RequestMethod.OPTIONS}
)
public class TaskController {

    @Autowired
    private TaskService taskService;

    @GetMapping("/usuario/{id}")
    @ResponseStatus(HttpStatus.OK)
    public CollectionModel<EntityModel<TaskEntity>> listarPorUsuario(@PathVariable(value = "id") int codigo) {
        log.info("API: Consultando tareas del usuario: {}", codigo);

        List<TaskEntity> lista = taskService.listarTareasPorUsuario(codigo).getContent();

        List<EntityModel<TaskEntity>> tareas = lista.stream()
                .map(t -> EntityModel.of(t,
                        linkTo(methodOn(TaskController.class).obtenerUno(t.getIdTarea())).withSelfRel()))
                .collect(Collectors.toList());

        return CollectionModel.of(tareas,
                linkTo(methodOn(TaskController.class).listarPorUsuario(codigo)).withSelfRel());
    }

    @GetMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public EntityModel<TaskEntity> obtenerUno(@PathVariable(value = "id") int codigo) {
        TaskEntity tarea = taskService.buscarPorId(codigo);
        return EntityModel.of(tarea,
                linkTo(methodOn(TaskController.class).obtenerUno(codigo)).withSelfRel());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EntityModel<TaskEntity> insertar(@RequestBody TaskEntity ce) {
        log.info("API: Insertando nueva tarea");
        taskService.guardarTarea(ce);

        return EntityModel.of(ce,
                linkTo(methodOn(TaskController.class).obtenerUno(ce.getIdTarea())).withSelfRel(),
                linkTo(methodOn(TaskController.class).listarPaginado(0, 5)).withRel("lista_completa")
        );
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public EntityModel<TaskEntity> modificar(@RequestBody TaskEntity ce, @PathVariable(value = "id") int codigo) {
        log.info("API: Modificando tarea codigo: {}", codigo);
        ce.setIdTarea(codigo);
        taskService.guardarTarea(ce);

        return EntityModel.of(ce,
                linkTo(methodOn(TaskController.class).obtenerUno(codigo)).withSelfRel());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable(value = "id") int codigo) {
        log.info("API: Eliminando tarea codigo: {}", codigo);
        taskService.eliminarTarea(codigo);
    }

    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public CollectionModel<EntityModel<TaskEntity>> listarPaginado(
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "5") int tamaño) {

        Page<TaskEntity> tareasPage = taskService.listarPaginado(pagina, tamaño);

        List<EntityModel<TaskEntity>> tareasResources = tareasPage.getContent().stream()
                .map(tarea -> EntityModel.of(tarea,
                        linkTo(methodOn(TaskController.class).obtenerUno(tarea.getIdTarea())).withSelfRel()))
                .collect(Collectors.toList());

        return CollectionModel.of(tareasResources,
                linkTo(methodOn(TaskController.class).listarPaginado(pagina, tamaño)).withSelfRel());
    }
}