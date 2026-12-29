package com.example.boilerplate.user.mapper;

import com.example.boilerplate.common.mapper.CentralMapperConfig;
import com.example.boilerplate.role.mapper.RoleMapper;
import com.example.boilerplate.user.dto.UserResponse;
import com.example.boilerplate.user.entity.User;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = RoleMapper.class)
public interface UserMapper {

    UserResponse toResponse(User user);
}
