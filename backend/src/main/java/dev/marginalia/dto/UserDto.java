package dev.marginalia.dto;

import dev.marginalia.domain.Role;

import java.util.UUID;

public record UserDto(UUID id, String name, String email, Role role) {
}
