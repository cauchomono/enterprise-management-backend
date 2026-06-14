package com.portafolio.enterprise_management_backend.repositories;

import com.portafolio.enterprise_management_backend.models.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface RoleRepository extends JpaRepository<Role, Long> {
}
