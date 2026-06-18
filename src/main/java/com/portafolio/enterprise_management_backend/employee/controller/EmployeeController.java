package com.portafolio.enterprise_management_backend.employee.controller;

import com.portafolio.enterprise_management_backend.employee.dto.EmployeeDto;
import com.portafolio.enterprise_management_backend.employee.model.Employee;
import com.portafolio.enterprise_management_backend.employee.service.EmployeeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/employees")
@Tag(name = "Employees", description = "Endpoints de gestión de empleados")
public class EmployeeController {

    private final EmployeeService employeeService;

    public EmployeeController(EmployeeService employeeService) {
        this.employeeService = employeeService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('MANAGE_EMPLOYEES')")
    @Operation(summary = "Obtener todos los empleados", 
               description = "Obtiene la lista de todos los empleados activos")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", 
                        description = "Lista de empleados obtenida exitosamente"),
            @ApiResponse(responseCode = "403", 
                        description = "Acceso denegado - se requiere permiso MANAGE_EMPLOYEES")
    })
    public ResponseEntity<List<Employee>> getAllEmployees() {
        List<Employee> employees = employeeService.getAllEmployees();
        return ResponseEntity.ok(employees);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('MANAGE_EMPLOYEES')")
    @Operation(summary = "Obtener empleado por ID", 
               description = "Obtiene los detalles de un empleado específico")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", 
                        description = "Empleado encontrado", 
                        content = @Content(mediaType = "application/json", 
                                          schema = @Schema(implementation = Employee.class))),
            @ApiResponse(responseCode = "404", 
                        description = "Empleado no encontrado"),
            @ApiResponse(responseCode = "403", 
                        description = "Acceso denegado - se requiere permiso MANAGE_EMPLOYEES")
    })
    public ResponseEntity<Employee> getEmployeeById(@PathVariable Long id) {
        try {
            Employee employee = employeeService.getEmployeeById(id);
            return ResponseEntity.ok(employee);
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
    }

    @PostMapping
    @PreAuthorize("hasAuthority('MANAGE_EMPLOYEES')")
    @Operation(summary = "Crear nuevo empleado", 
               description = "Crea un nuevo registro de empleado con los datos proporcionados")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", 
                        description = "Empleado creado exitosamente", 
                        content = @Content(mediaType = "application/json", 
                                          schema = @Schema(implementation = Employee.class))),
            @ApiResponse(responseCode = "400", 
                        description = "Datos inválidos"),
            @ApiResponse(responseCode = "403", 
                        description = "Acceso denegado - se requiere permiso MANAGE_EMPLOYEES")
    })
    public ResponseEntity<Employee> createEmployee(@RequestBody EmployeeDto dto) {
        try {
            Employee employee = employeeService.createEmployee(dto);
            return ResponseEntity.status(HttpStatus.CREATED).body(employee);
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        }
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('MANAGE_EMPLOYEES')")
    @Operation(summary = "Actualizar empleado", 
               description = "Actualiza los datos de un empleado existente")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", 
                        description = "Empleado actualizado exitosamente", 
                        content = @Content(mediaType = "application/json", 
                                          schema = @Schema(implementation = Employee.class))),
            @ApiResponse(responseCode = "404", 
                        description = "Empleado no encontrado"),
            @ApiResponse(responseCode = "400", 
                        description = "Datos inválidos"),
            @ApiResponse(responseCode = "403", 
                        description = "Acceso denegado - se requiere permiso MANAGE_EMPLOYEES")
    })
    public ResponseEntity<Employee> updateEmployee(@PathVariable Long id, 
                                                    @RequestBody EmployeeDto dto) {
        try {
            Employee employee = employeeService.updateEmployee(id, dto);
            return ResponseEntity.ok(employee);
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('MANAGE_EMPLOYEES')")
    @Operation(summary = "Desactivar empleado", 
               description = "Desactiva un empleado (soft delete) estableciendo is_active = false")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", 
                        description = "Empleado desactivado exitosamente"),
            @ApiResponse(responseCode = "404", 
                        description = "Empleado no encontrado"),
            @ApiResponse(responseCode = "403", 
                        description = "Acceso denegado - se requiere permiso MANAGE_EMPLOYEES")
    })
    public ResponseEntity<Void> deactivateEmployee(@PathVariable Long id) {
        try {
            employeeService.deactivateEmployee(id);
            return ResponseEntity.noContent().build();
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
    }
}
