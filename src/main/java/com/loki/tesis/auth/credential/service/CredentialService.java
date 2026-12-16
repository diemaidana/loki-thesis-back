package com.loki.tesis.auth.credential.service;

import com.loki.tesis.auth.credential.entity.Credential;
import com.loki.tesis.auth.credential.repository.CredentialRepository;
import com.loki.tesis.auth.exception.CredentialNotFoundException;
import com.loki.tesis.auth.exception.EmailAlreadyExistsException;
import com.loki.tesis.auth.exception.PasswordChangeLockedException;
import com.loki.tesis.user.exception.UserNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CredentialService {
    private final CredentialRepository credentialRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.auth.password-change-max-attempts}")
    private int passwordChangeMaxAttempts;

    @Value("${app.auth.password-change-window-hours}")
    private int passwordChangeWindowHours;

    @Transactional
    public Credential save(Credential credential) {
        validateEmailIsUnique(credential.getEmail());

        credential.setPassword(passwordEncoder.encode(credential.getPassword()));

        return credentialRepository.save(credential);
    }

    public Credential findByUuid(UUID uuid) {
        return credentialRepository.findByUser_Uuid(uuid)
                .orElseThrow(() -> new UserNotFoundException("No se encontro un usuario."));
    }
    public Credential findByEmail(String email) {
        return  credentialRepository.findByEmail(email)
                .orElseThrow(() -> new CredentialNotFoundException("No se encontro ningun email: " + email));
    }

    public boolean isEmailVerifiedForUser(Long id) {
        Credential credential = credentialRepository.findByUser_Id(id).orElseThrow(()  -> new CredentialNotFoundException("No se encontro ningun email verificado"));
        return credential.isEmailVerified();
    }

    // Cambio de contraseña: máximo N intentos fallidos dentro de una ventana
    // que arranca con el primer fallo. Pasada la ventana, se reinicia.
    @Transactional
    public void ensurePasswordChangeAllowed(Credential credential) {
        if (isPasswordChangeWindowExpired(credential)) {
            clearPasswordChangeAttempts(credential);
        }
        if (credential.getPasswordChangeAttempts() >= passwordChangeMaxAttempts) {
            throw new PasswordChangeLockedException("Superaste los intentos permitidos. Probá de nuevo más tarde.");
        }
    }

    @Transactional
    public void registerFailedPasswordChange(Credential credential) {
        if (credential.getPasswordChangeWindowStart() == null) {
            credential.setPasswordChangeWindowStart(Instant.now());
        }
        credential.setPasswordChangeAttempts(credential.getPasswordChangeAttempts() + 1);
    }

    @Transactional
    public void clearPasswordChangeAttempts(Credential credential) {
        credential.setPasswordChangeAttempts(0);
        credential.setPasswordChangeWindowStart(null);
    }

    // Funciones privadas o de uso interno.

    private boolean isPasswordChangeWindowExpired(Credential credential) {
        Instant windowStart = credential.getPasswordChangeWindowStart();
        return windowStart == null
                || windowStart.plus(Duration.ofHours(passwordChangeWindowHours)).isBefore(Instant.now());
    }

    private void validateEmailIsUnique(String email) {
        if(credentialRepository.existsByEmail(email)){
            throw new EmailAlreadyExistsException("El email ya esta registrado");
        }
    }

    @Transactional(readOnly = true)
    public Optional<Credential> findByEmailOptional(String email) {
        return credentialRepository.findByEmail(email);
    }

    public boolean existsByEmail(String email) {
        return credentialRepository.existsByEmail(email);
    }
}
