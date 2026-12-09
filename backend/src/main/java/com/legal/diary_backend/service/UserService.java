package com.legal.diary_backend.service;

import com.legal.diary_backend.dto.CreateUserRequest;
import com.legal.diary_backend.dto.UserResponse;
import com.legal.diary_backend.entity.Role;
import com.legal.diary_backend.entity.User;
import com.legal.diary_backend.exception.DuplicateUserException;
import com.legal.diary_backend.repository.RoleRepository;
import com.legal.diary_backend.repository.UserRepository;
import com.legal.diary_backend.security.AppRole;
import com.legal.diary_backend.security.AuthenticatedUser;
import java.util.List;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordService passwordService;

    public UserService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordService passwordService) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordService = passwordService;
    }

    @Transactional(readOnly = true)
    public List<UserResponse> listActiveUsers() {
        return userRepository.findByActiveTrueOrderByNameAsc().stream()
                .map(UserResponse::from)
                .toList();
    }

    @Transactional
    public UserResponse createUser(CreateUserRequest request, AuthenticatedUser currentUser) {
        if (currentUser.role() != AppRole.SENIOR_LAWYER) {
            throw new AccessDeniedException("Only a Senior Lawyer can create user accounts.");
        }

        String normalizedEmail = request.email().trim().toLowerCase();
        if (userRepository.findByEmailIgnoreCase(normalizedEmail).isPresent()) {
            throw new DuplicateUserException("A user with this email already exists.");
        }

        AppRole allowedRole = AppRole.fromRoleName(request.role().trim())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Role must be Senior Lawyer, Junior Lawyer, or Clerk."));

        String canonicalRoleName = switch (allowedRole) {
            case SENIOR_LAWYER -> "Senior Lawyer";
            case JUNIOR_LAWYER -> "Junior Lawyer";
            case CLERK -> "Clerk";
        };

        Role role = roleRepository.findByName(canonicalRoleName)
                .orElseGet(() -> roleRepository.save(new Role(canonicalRoleName)));

        String passwordHash = passwordService.hash(request.password());
        User user = new User(request.name().trim(), normalizedEmail, passwordHash, role);
        return UserResponse.from(userRepository.save(user));
    }
}
