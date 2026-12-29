package com.example.boilerplate.authentication.mapper;

import com.example.boilerplate.authentication.dto.CurrentUserResponse;
import com.example.boilerplate.authentication.dto.SessionResponse;
import com.example.boilerplate.authentication.entity.UserSession;
import com.example.boilerplate.common.mapper.CentralMapperConfig;
import com.example.boilerplate.security.context.AuthenticatedUser;
import com.example.boilerplate.user.entity.User;
import java.util.List;
import java.util.Set;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = CentralMapperConfig.class)
public interface AuthMapper {

    @Mapping(target = "name", source = "user.name")
    @Mapping(target = "email", source = "user.email")
    @Mapping(target = "roles", source = "principal.roles")
    @Mapping(target = "permissions", source = "principal.permissions")
    CurrentUserResponse toCurrentUser(User user, AuthenticatedUser principal);

    SessionResponse toSession(UserSession session, boolean current);

    default List<String> sorted(Set<String> values) {
        return values.stream().sorted().toList();
    }
}
