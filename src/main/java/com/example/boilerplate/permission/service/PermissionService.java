package com.example.boilerplate.permission.service;

import com.example.boilerplate.common.api.PageResponse;
import com.example.boilerplate.common.persistence.PageRequests;
import com.example.boilerplate.common.persistence.Specifications;
import com.example.boilerplate.common.util.Texts;
import com.example.boilerplate.exception.BadRequestException;
import com.example.boilerplate.exception.ResourceNotFoundException;
import com.example.boilerplate.permission.dto.PermissionFilter;
import com.example.boilerplate.permission.dto.PermissionModuleResponse;
import com.example.boilerplate.permission.dto.PermissionResponse;
import com.example.boilerplate.permission.entity.Permission;
import com.example.boilerplate.permission.mapper.PermissionMapper;
import com.example.boilerplate.permission.repository.PermissionRepository;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PermissionService {

    private static final Set<String> SORTABLE = Set.of("name", "code", "module", "createdAt");

    private final PermissionRepository repository;
    private final PermissionMapper mapper;

    public PageResponse<PermissionResponse> search(PermissionFilter filter, Pageable pageable) {
        var specification = Specifications.<Permission>builder()
                .search(filter.search(), "name", "code", "description")
                .eq("module", Texts.hasText(filter.module()) ? filter.module().trim().toUpperCase(Locale.ROOT) : null)
                .build();
        return PageResponse.from(
                repository.findAll(specification, PageRequests.sanitize(pageable, SORTABLE)), mapper::toResponse);
    }

    public PermissionResponse get(UUID id) {
        return repository.findById(id)
                .map(mapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Permission", id));
    }

    public List<PermissionModuleResponse> listByModule() {
        return mapper.toSortedResponses(repository.findAll()).stream()
                .collect(Collectors.groupingBy(PermissionResponse::module, TreeMap::new, Collectors.toList()))
                .entrySet().stream()
                .map(entry -> new PermissionModuleResponse(entry.getKey(), entry.getValue()))
                .toList();
    }

    public List<Permission> findAll() {
        return repository.findAll();
    }

    public List<Permission> requireAllById(Set<UUID> ids) {
        List<Permission> found = repository.findAllById(ids);
        if (found.size() != ids.size()) {
            throw new BadRequestException("UNKNOWN_PERMISSION", "One or more permissions do not exist");
        }
        return found;
    }

    public List<Permission> requireAllByCode(Collection<String> codes) {
        Set<String> distinct = Set.copyOf(codes);
        List<Permission> found = repository.findAllByCodeIn(distinct);
        if (found.size() != distinct.size()) {
            Set<String> known = found.stream().map(Permission::getCode).collect(Collectors.toSet());
            List<String> unknown = distinct.stream().filter(code -> !known.contains(code)).sorted().toList();
            throw new BadRequestException("UNKNOWN_PERMISSION", "Unknown permissions: " + String.join(", ", unknown));
        }
        return found;
    }
}
