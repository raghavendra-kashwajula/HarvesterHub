package com.harvesterhub.repository;

import com.harvesterhub.entity.Role;
import com.harvesterhub.entity.enums.RoleName;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface RoleRepository extends JpaRepository<Role, Long> {
    Optional<Role> findByName(RoleName name);
}
