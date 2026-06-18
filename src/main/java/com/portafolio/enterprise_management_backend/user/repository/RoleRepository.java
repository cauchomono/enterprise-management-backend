package com.portafolio.enterprise_management_backend.user.repository;

import com.portafolio.enterprise_management_backend.user.model.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface RoleRepository extends JpaRepository<Role, Long> {
}
