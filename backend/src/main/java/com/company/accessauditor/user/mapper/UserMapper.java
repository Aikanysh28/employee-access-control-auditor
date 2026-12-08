package com.company.accessauditor.user.mapper;

import com.company.accessauditor.user.dto.UserResponse;
import com.company.accessauditor.user.entity.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface UserMapper {

    @Mapping(target = "systemRoles", source = "systemRoleNames")
    UserResponse toResponse(User user);
}
