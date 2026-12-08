package com.company.accessauditor.user.controller;

import com.company.accessauditor.common.domain.EntityStatus;
import com.company.accessauditor.common.domain.StatusChangeRequest;
import com.company.accessauditor.common.response.PageResponse;
import com.company.accessauditor.common.security.Authorities;
import com.company.accessauditor.user.dto.CreateUserRequest;
import com.company.accessauditor.user.dto.UpdateUserRolesRequest;
import com.company.accessauditor.user.dto.UserResponse;
import com.company.accessauditor.user.entity.SystemRoleName;
import com.company.accessauditor.user.service.UserService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
@PreAuthorize(Authorities.ADMIN)
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public PageResponse<UserResponse> search(
            @RequestParam(required = false) String email,
            @RequestParam(required = false) EntityStatus status,
            @RequestParam(required = false) SystemRoleName role,
            @PageableDefault(sort = "email") Pageable pageable) {
        return PageResponse.from(userService.search(email, status, role, pageable));
    }

    @PostMapping
    public ResponseEntity<UserResponse> create(@Valid @RequestBody CreateUserRequest request) {
        UserResponse created = userService.create(request);
        return ResponseEntity.created(URI.create("/api/v1/users/" + created.id())).body(created);
    }

    @GetMapping("/{id}")
    public UserResponse get(@PathVariable UUID id) {
        return userService.get(id);
    }

    @PatchMapping("/{id}/status")
    public UserResponse changeStatus(@PathVariable UUID id, @Valid @RequestBody StatusChangeRequest request) {
        return userService.changeStatus(id, request.status());
    }

    @PutMapping("/{id}/system-roles")
    public UserResponse replaceSystemRoles(@PathVariable UUID id, @Valid @RequestBody UpdateUserRolesRequest request) {
        return userService.replaceSystemRoles(id, request.systemRoles());
    }
}
