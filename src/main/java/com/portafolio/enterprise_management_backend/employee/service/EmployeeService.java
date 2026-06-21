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
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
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
                .orElseThrow(() -> {
                    log.warn("Employee not found with id {}", id);
                    return new EmployeeNotFoundException(id);
                });
    }

    public List<EmployeeResponse> getAllEmployees() {
        return employeeRepository.findByIsActiveTrue().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public EmployeeResponse createEmployee(EmployeeRequest request) {
        Department department = departmentRepository.findById(request.getDeptId())
                .orElseThrow(() -> {
                    log.warn("Department not found with id {} on create", request.getDeptId());
                    return new DepartmentNotFoundException(request.getDeptId());
                });

        Employee employee = new Employee();
        employee.setName(request.getName());
        employee.setPosition(request.getPosition());
        employee.setDepartment(department);
        employee.setIsActive(true);

        Employee saved = employeeRepository.save(employee);
        log.info("Employee created with id {}", saved.getId());
        return toResponse(saved);
    }

    @Transactional
    public EmployeeResponse updateEmployee(Long id, EmployeeRequest request) {
        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> {
                    log.warn("Employee not found with id {} on update", id);
                    return new EmployeeNotFoundException(id);
                });

        Department department = departmentRepository.findById(request.getDeptId())
                .orElseThrow(() -> {
                    log.warn("Department not found with id {} on update employee {}", request.getDeptId(), id);
                    return new DepartmentNotFoundException(request.getDeptId());
                });

        employee.setName(request.getName());
        employee.setPosition(request.getPosition());
        employee.setDepartment(department);

        log.info("Employee {} updated", id);
        return toResponse(employeeRepository.save(employee));
    }

    @Transactional
    public void deactivateEmployee(Long id) {
        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> {
                    log.warn("Employee not found with id {} on deactivate", id);
                    return new EmployeeNotFoundException(id);
                });

        employee.setIsActive(false);
        employeeRepository.save(employee);

        userRepository.findByEmployeeId(id).ifPresent(user -> {
            user.setIsActive(false);
            userRepository.save(user);
            log.info("User account deactivated for employee {}", id);
        });

        log.info("Employee {} deactivated", id);
    }

    @Transactional
    public EmployeeResponse activateEmployee(Long id) {
        Employee employee = employeeRepository.findByIdIgnoringActive(id)
                .orElseThrow(() -> {
                    log.warn("Employee not found with id {} on activate", id);
                    return new EmployeeNotFoundException(id);
                });

        employee.setIsActive(true);
        log.info("Employee {} activated", id);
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
