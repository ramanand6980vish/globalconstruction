
package com.globalconstruction.portal.auth.repository;

import com.globalconstruction.portal.auth.entity.AuthRole;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface AuthRoleRepository extends JpaRepository<AuthRole, Long> {

    Optional<AuthRole> findByRoleName(String roleName);
}
