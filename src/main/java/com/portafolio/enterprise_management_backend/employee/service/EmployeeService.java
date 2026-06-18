package com.portafolio.enterprise_management_backend.employee.service;

import com.portafolio.enterprise_management_backend.department.model.Department;
import com.portafolio.enterprise_management_backend.department.repository.DepartmentRepository;
import com.portafolio.enterprise_management_backend.employee.dto.EmployeeRequest;
import com.portafolio.enterprise_management_backend.employee.dto.EmployeeResponse;
import com.portafolio.enterprise_management_backend.employee.model.Employee;
import com.portafolio.enterprise_management_backend.employee.repository.EmployeeRepository;
import com.portafolio.enterprise_management_backend.exception.DepartmentNotFoundException;
import com.portafolio.enterprise_management_backend.exception.EmployeeNotFoundException;
import com.portafolio.enterprise_management_backend.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final UserRepository userRepository;

    public EmployeeService(EmployeeRepository employeeRepository,
                           DepartmentRepository departmentRepository,
                           UserRepository userRepository) {
        this.employeeRepository = employeeRepository;
        this.departmentRepository = departmentRepository;
        this.userRepository = userRepository;
    }

    public EmployeeResponse getEmployeeById(Long id) {
        return employeeRepository.findById(id)
                .map(this::toResponse)
                .orElseThrow(() -> new EmployeeNotFoundException(id));
    }

    public List<EmployeeResponse> getAllEmployees() {
        return employeeRepository.findByIsActiveTrue().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public EmployeeResponse createEmployee(EmployeeRequest request) {
        Department department = departmentRepository.findById(request.getDeptId())
                .orElseThrow(() -> new DepartmentNotFoundException(request.getDeptId()));

        Employee employee = new Employee();
        employee.setName(request.getName());
        employee.setPosition(request.getPosition());
        employee.setDepartment(department);
        employee.setIsActive(true);

        return toResponse(employeeRepository.save(employee));
    }

    @Transactional
    public EmployeeResponse updateEmployee(Long id, EmployeeRequest request) {
        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new EmployeeNotFoundException(id));

        Department department = departmentRepository.findById(request.getDeptId())
                .orElseThrow(() -> new DepartmentNotFoundException(request.getDeptId()));

        employee.setName(request.getName());
        employee.setPosition(request.getPosition());
        employee.setDepartment(department);

        return toResponse(employeeRepository.save(employee));
    }

    @Transactional
    public void deactivateEmployee(Long id) {
        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new EmployeeNotFoundException(id));

        employee.setIsActive(false);
        employeeRepository.save(employee);

        // Opción B: si el empleado tiene cuenta activa, se suspende automáticamente.
        // UserRepository filtra is_active = true por @SQLRestriction, así que si ya
        // está inactivo, findByEmployeeId devuelve empty y no hacemos nada.
        userRepository.findByEmployeeId(id).ifPresent(user -> {
            user.setIsActive(false);
            userRepository.save(user);
        });
    }

    @Transactional
    public EmployeeResponse activateEmployee(Long id) {
        // findByIdIgnoringActive bypasea el @SQLRestriction para encontrar inactivos.
        Employee employee = employeeRepository.findByIdIgnoringActive(id)
                .orElseThrow(() -> new EmployeeNotFoundException(id));

        employee.setIsActive(true);
        return toResponse(employeeRepository.save(employee));
    }

    private EmployeeResponse toResponse(Employee employee) {
        return EmployeeResponse.builder()
                .id(employee.getId())
                .name(employee.getName())
                .position(employee.getPosition())
                .isActive(employee.getIsActive())
                .deptId(employee.getDepartment().getId())
                .deptName(employee.getDepartment().getName())
                .createdAt(employee.getCreatedAt())
                .updatedAt(employee.getUpdatedAt())
                .build();
    }
}
