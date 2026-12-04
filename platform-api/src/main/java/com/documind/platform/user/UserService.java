package com.documind.platform.user;

import com.documind.platform.common.EmailAlreadyUsedException;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Business logic for managing users inside a tenant. */
@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Adds a user to the given tenant.
     *
     * @throws EmailAlreadyUsedException if the email is already registered
     */
    @Transactional
    public UserResponse create(UUID tenantId, CreateUserRequest request) {
        String email = request.email().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmail(email)) {
            throw new EmailAlreadyUsedException();
        }
        AppUser user = userRepository.save(new AppUser(
                tenantId, email, passwordEncoder.encode(request.password()), request.role()));
        return UserResponse.from(user);
    }

    /** Returns all users of the given tenant. */
    @Transactional(readOnly = true)
    public List<UserResponse> list(UUID tenantId) {
        return userRepository.findAllByTenantIdOrderByEmail(tenantId).stream()
                .map(UserResponse::from)
                .toList();
    }
}
