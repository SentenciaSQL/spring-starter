package com.example.boilerplate.permission.mapper;

import com.example.boilerplate.common.mapper.CentralMapperConfig;
import com.example.boilerplate.permission.dto.PermissionResponse;
import com.example.boilerplate.permission.entity.Permission;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class)
public interface PermissionMapper {

    PermissionResponse toResponse(Permission permission);

    default List<PermissionResponse> toSortedResponses(Collection<Permission> permissions) {
        return permissions.stream()
                .sorted(Comparator.comparing(Permission::getModule).thenComparing(Permission::getCode))
                .map(this::toResponse)
                .toList();
    }
}
