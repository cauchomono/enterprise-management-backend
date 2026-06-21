package com.portafolio.enterprise_management_backend.department.service;

import com.portafolio.enterprise_management_backend.department.dto.DepartmentRequest;
import com.portafolio.enterprise_management_backend.department.dto.DepartmentResponse;
import com.portafolio.enterprise_management_backend.department.model.Department;
import com.portafolio.enterprise_management_backend.department.repository.DepartmentRepository;
import com.portafolio.enterprise_management_backend.employee.repository.EmployeeRepository;
import com.portafolio.enterprise_management_backend.exception.DepartmentHasActiveEmployeesException;
import com.portafolio.enterprise_management_backend.exception.DepartmentNotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@Transactional(readOnly = true)
public class DepartmentService {

    private final DepartmentRepository departmentRepository;
    private final EmployeeRepository employeeRepository;

    public DepartmentService(DepartmentRepository departmentRepository,
                             EmployeeRepository employeeRepository) {
        this.departmentRepository = departmentRepository;
        this.employeeRepository = employeeRepository;
    }

    public List<DepartmentResponse> getAllDepartments() {
        return departmentRepository.findByIsActiveTrue().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public DepartmentResponse createDepartment(DepartmentRequest request) {
        Department department = new Department();
        department.setName(request.getName());
        department.setDescription(request.getDescription());
        department.setIsActive(true);

        Department saved = departmentRepository.save(department);
        log.info("Department created with id {}", saved.getId());
        return toResponse(saved);
    }

    @Transactional
    public DepartmentResponse updateDepartment(Long id, DepartmentRequest request) {
        Department department = departmentRepository.findById(id)
                .orElseThrow(() -> {
                    log.warn("Department not found with id {} on update", id);
                    return new DepartmentNotFoundException(id);
                });

        department.setName(request.getName());
        department.setDescription(request.getDescription());

        log.info("Department {} updated", id);
        return toResponse(departmentRepository.save(department));
    }

    @Transactional
    public void deactivateDepartment(Long id) {
        Department department = departmentRepository.findById(id)
                .orElseThrow(() -> {
                    log.warn("Department not found with id {} on deactivate", id);
                    return new DepartmentNotFoundException(id);
                });

        if (employeeRepository.existsByDepartmentIdAndIsActiveTrue(id)) {
            log.warn("Deactivation blocked for department {} — active employees exist", id);
            throw new DepartmentHasActiveEmployeesException(id);
        }

        department.setIsActive(false);
        departmentRepository.save(department);
        log.info("Department {} deactivated", id);
    }

    @Transactional
    public DepartmentResponse activateDepartment(Long id) {
        Department department = departmentRepository.findByIdIgnoringActive(id)
                .orElseThrow(() -> {
                    log.warn("Department not found with id {} on activate", id);
                    return new DepartmentNotFoundException(id);
                });

        department.setIsActive(true);
        log.info("Department {} activated", id);
        return toResponse(departmentRepository.save(department));
    }

    private DepartmentResponse toResponse(Department department) {
        return DepartmentResponse.builder()
                .id(department.getId())
                .name(department.getName())
                .description(department.getDescription())
                .isActive(department.getIsActive())
                .createdAt(department.getCreatedAt())
                .updatedAt(department.getUpdatedAt())
                .build();
    }
}
