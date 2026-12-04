package com.documind.platform.tenant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.documind.platform.common.EmailAlreadyUsedException;
import com.documind.platform.user.AppUser;
import com.documind.platform.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Unit tests: business rules only, all collaborators mocked. */
@ExtendWith(MockitoExtension.class)
class TenantServiceTest {

    @Mock TenantRepository tenantRepository;
    @Mock UserRepository userRepository;
    @Mock PasswordEncoder passwordEncoder;
    @InjectMocks TenantService tenantService;

    private final RegisterTenantRequest request =
            new RegisterTenantRequest("Acme", "Admin@Acme.com", "a-long-password");

    @Test
    void storesLowerCaseEmailAndHashedPassword() {
        when(tenantRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        when(userRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        when(passwordEncoder.encode("a-long-password")).thenReturn("hashed");

        tenantService.register(request);

        ArgumentCaptor<AppUser> saved = ArgumentCaptor.forClass(AppUser.class);
        verify(userRepository).save(saved.capture());
        assertEquals("admin@acme.com", saved.getValue().getEmail());
        assertEquals("hashed", saved.getValue().getPasswordHash());
    }

    @Test
    void rejectsDuplicateEmail() {
        when(userRepository.existsByEmail("admin@acme.com")).thenReturn(true);

        assertThrows(EmailAlreadyUsedException.class, () -> tenantService.register(request));

        verify(tenantRepository, never()).save(any());
    }
}
