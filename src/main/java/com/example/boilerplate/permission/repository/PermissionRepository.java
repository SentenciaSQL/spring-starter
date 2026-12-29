package com.example.boilerplate.permission.repository;

import com.example.boilerplate.permission.entity.Permission;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface PermissionRepository extends JpaRepository<Permission, UUID>, JpaSpecificationExecutor<Permission> {

    List<Permission> findAllByCodeIn(Collection<String> codes);
}
