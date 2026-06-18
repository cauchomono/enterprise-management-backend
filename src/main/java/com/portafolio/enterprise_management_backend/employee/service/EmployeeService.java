package com.portafolio.enterprise_management_backend.employee.service;

import com.portafolio.enterprise_management_backend.employee.dto.EmployeeDto;
import com.portafolio.enterprise_management_backend.department.model.Department;
import com.portafolio.enterprise_management_backend.employee.model.Employee;
import com.portafolio.enterprise_management_backend.department.repository.DepartmentRepository;
import com.portafolio.enterprise_management_backend.employee.repository.EmployeeRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;

    public EmployeeService(EmployeeRepository employeeRepository, 
                          DepartmentRepository departmentRepository) {
        this.employeeRepository = employeeRepository;
        this.departmentRepository = departmentRepository;
    }

    public Employee getEmployeeById(Long id) {
        return employeeRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Employee not found with id: " + id));
    }

    public List<Employee> getAllEmployees() {
        return employeeRepository.findByIsActiveTrue();
    }

    public Employee createEmployee(EmployeeDto dto) {
        Department department = departmentRepository.findById(dto.getDeptId())
                .orElseThrow(() -> new RuntimeException("Department not found with id: " + dto.getDeptId()));

        Employee employee = new Employee();
        employee.setName(dto.getName());
        employee.setPosition(dto.getPosition());
        employee.setDepartment(department);
        employee.setIsActive(true);

        return employeeRepository.save(employee);
    }

    public Employee updateEmployee(Long id, EmployeeDto dto) {
        Employee employee = getEmployeeById(id);

        Department department = departmentRepository.findById(dto.getDeptId())
                .orElseThrow(() -> new RuntimeException("Department not found with id: " + dto.getDeptId()));

        employee.setName(dto.getName());
        employee.setPosition(dto.getPosition());
        employee.setDepartment(department);

        return employeeRepository.save(employee);
    }

    public void deactivateEmployee(Long id) {
        Employee employee = getEmployeeById(id);
        employee.setIsActive(false);
        employeeRepository.save(employee);
    }
}
