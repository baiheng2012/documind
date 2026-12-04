package com.documind.platform.auth;

import com.documind.platform.common.InvalidCredentialsException;
import com.documind.platform.user.AppUser;
import com.documind.platform.user.UserRepository;
import java.util.Locale;
import java.util.Optional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/** Verifies credentials and issues tokens. */
@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final String dummyHash;

    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       TokenService tokenService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
        this.dummyHash = passwordEncoder.encode("placeholder-password");
    }

    /**
     * @throws InvalidCredentialsException for an unknown email or a wrong password
     */
    public LoginResponse login(LoginRequest request) {
        Optional<AppUser> user = userRepository.findByEmail(request.email().toLowerCase(Locale.ROOT));
        // Always run a hash comparison so response time does not reveal whether the email exists
        String hash = user.map(AppUser::getPasswordHash).orElse(dummyHash);
        boolean matches = passwordEncoder.matches(request.password(), hash);
        if (user.isEmpty() || !matches) {
            throw new InvalidCredentialsException();
        }
        return new LoginResponse(
                tokenService.issue(user.get()), "Bearer", TokenService.LIFETIME.toSeconds());
    }
}
