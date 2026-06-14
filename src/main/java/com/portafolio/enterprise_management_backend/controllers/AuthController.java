package com.portafolio.enterprise_management_backend.controllers;

import com.portafolio.enterprise_management_backend.dtos.AuthResponse;
import com.portafolio.enterprise_management_backend.dtos.LoginRequest;
import com.portafolio.enterprise_management_backend.services.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication", description = "Endpoints de autenticación y gestión de tokens JWT")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    @Operation(summary = "Autenticación de usuario", 
               description = "Valida las credenciales del usuario y genera un token JWT")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", 
                        description = "Autenticación exitosa", 
                        content = @Content(mediaType = "application/json", 
                                          schema = @Schema(implementation = AuthResponse.class))),
            @ApiResponse(responseCode = "401", 
                        description = "Credenciales inválidas o usuario inactivo"),
            @ApiResponse(responseCode = "404", 
                        description = "Usuario no encontrado")
    })
    public ResponseEntity<AuthResponse> login(@RequestBody LoginRequest loginRequest) {
        try {
            AuthResponse response = authService.login(loginRequest);
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
    }
}
