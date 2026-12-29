package com.example.boilerplate.role.mapper;

import com.example.boilerplate.common.mapper.CentralMapperConfig;
import com.example.boilerplate.role.dto.RoleResponse;
import com.example.boilerplate.role.dto.RoleSummary;
import com.example.boilerplate.role.entity.Role;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class)
public interface RoleMapper {

    RoleResponse toResponse(Role role);

    RoleSummary toSummary(Role role);

    default List<RoleSummary> toSortedSummaries(Collection<Role> roles) {
        return roles.stream().sorted(Comparator.comparing(Role::getCode)).map(this::toSummary).toList();
    }
}
