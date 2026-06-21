package com.portafolio.enterprise_management_backend.employee.repository;

import com.portafolio.enterprise_management_backend.employee.model.Employee;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EmployeeRepository extends JpaRepository<Employee, Long> {

    List<Employee> findByIsActiveTrue();

    @Query(value = "SELECT * FROM employees WHERE id = :id", nativeQuery = true)
    Optional<Employee> findByIdIgnoringActive(@Param("id") Long id);

    boolean existsByDepartmentIdAndIsActiveTrue(Long departmentId);
}
