/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.example.ProyectoBackEnd.dao.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Entity
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "auditoria")
@JsonIgnoreProperties(ignoreUnknown = true)
public class AuditoriaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int idauditoria;

    @Column(name = "fechahora")
    private LocalDateTime fechaHora;

    @ManyToOne
    @JoinColumn(name = "id_usuarios")
    private UsuarioEntity usuario;

    private String operacion;

    @Column(name = "milisegundos")
    private Long milisegundos;

    // Expone el nombre del usuario directamente en el JSON para React
    @JsonProperty("usuarioNombre")
    public String getUsuarioNombrePlano() {
        if (this.usuario != null) {
            return this.usuario.getUsuario();
        }
        return null;
    }

    // Expone también el ID del usuario plano por si se filtra en el frontend
    @JsonProperty("usuarioIdPlano")
    public Integer getUsuarioIdPlano() {
        if (this.usuario != null) {
            return this.usuario.getIdUsuario();
        }
        return null;
    }
}