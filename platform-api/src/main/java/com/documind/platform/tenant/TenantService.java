package com.documind.platform.tenant;

import com.documind.platform.common.EmailAlreadyUsedException;
import com.documind.platform.user.AppUser;
import com.documind.platform.user.Role;
import com.documind.platform.user.UserRepository;
import java.util.Locale;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Business logic for tenant management. */
@Service
public class TenantService {

    private final TenantRepository tenantRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public TenantService(TenantRepository tenantRepository,
                         UserRepository userRepository,
                         PasswordEncoder passwordEncoder) {
        this.tenantRepository = tenantRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Creates a tenant and its first administrator in one transaction.
     *
     * @throws EmailAlreadyUsedException if the email is already registered
     */
    @Transactional
    public RegisterTenantResponse register(RegisterTenantRequest request) {
        String email = request.adminEmail().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmail(email)) {
            throw new EmailAlreadyUsedException();
        }

        Tenant tenant = tenantRepository.save(new Tenant(request.tenantName().strip()));
        AppUser admin = userRepository.save(new AppUser(
                tenant.getId(), email, passwordEncoder.encode(request.adminPassword()), Role.ADMIN));

        return new RegisterTenantResponse(tenant.getId(), admin.getId());
    }
}
