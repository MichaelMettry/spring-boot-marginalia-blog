package dev.marginalia.services;

import dev.marginalia.domain.Role;
import dev.marginalia.domain.entities.User;
import dev.marginalia.dto.UserDto;
import dev.marginalia.exception.ConflictException;
import dev.marginalia.exception.ResourceNotFoundException;
import dev.marginalia.repositories.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class UserService {

    private final UserRepository users;

    public UserService(UserRepository users) {
        this.users = users;
    }

    public static UserDto toDto(User user) {
        return new UserDto(user.getId(), user.getName(), user.getEmail(), user.getRole());
    }

    @Transactional(readOnly = true)
    public UserDto get(UUID id) {
        return toDto(find(id));
    }

    @Transactional(readOnly = true)
    public List<UserDto> list() {
        return users.findAllByOrderByNameAsc().stream().map(UserService::toDto).toList();
    }

    @Transactional
    public UserDto changeRole(UUID id, Role role) {
        User user = find(id);
        boolean demotingAnAdmin = user.getRole() == Role.ADMIN && role != Role.ADMIN;
        if (demotingAnAdmin && users.countByRole(Role.ADMIN) <= 1) {
            throw new ConflictException("There must always be at least one admin");
        }
        user.setRole(role);
        return toDto(users.saveAndFlush(user));
    }

    private User find(UUID id) {
        return users.findById(id).orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }
}
