package com.example.ProyectoBackEnd;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import org.junit.jupiter.api.Test;

public class Test_AzureDevOps {

    @Test
void validarFiltroDeSeguridad() {
    assertDoesNotThrow(() -> {
        Class<?> filterClass = Class.forName("com.example.ProyectoBackEnd.config.JwtAuthenticationFilter");
        assertNotNull(filterClass);

        Class<?> configClass = Class.forName("com.example.ProyectoBackEnd.config.SecurityConfig");
        assertNotNull(configClass);

        Class<?> utilClass = Class.forName("com.example.ProyectoBackEnd.config.JwtUtil");
        assertNotNull(utilClass);
    });
}
}