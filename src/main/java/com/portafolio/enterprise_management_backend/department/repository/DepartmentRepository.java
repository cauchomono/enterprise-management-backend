package com.portafolio.enterprise_management_backend.department.repository;

import com.portafolio.enterprise_management_backend.department.model.Department;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DepartmentRepository extends JpaRepository<Department, Long> {
    List<Department> findByIsActiveTrue();

    @Query(value = "SELECT * FROM departments WHERE id = :id", nativeQuery = true)
    Optional<Department> findByIdIgnoringActive(@Param("id") Long id);
}
