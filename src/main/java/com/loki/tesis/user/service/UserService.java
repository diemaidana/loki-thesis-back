package com.loki.tesis.user.service;

import com.loki.tesis.auth.credential.entity.Credential;
import com.loki.tesis.auth.credential.service.CredentialService;
import com.loki.tesis.auth.dto.response.AccountResponseDTO;
import com.loki.tesis.auth.mapper.AuthMapper;
import com.loki.tesis.user.dto.UserResponseDTO;
import com.loki.tesis.user.dto.UserUpdateDTO;
import com.loki.tesis.user.entity.User;
import com.loki.tesis.user.enums.AccountStatus;
import com.loki.tesis.user.exception.UserAlreadyInactiveException;
import com.loki.tesis.user.exception.UserNotFoundException;
import com.loki.tesis.user.mapper.UserMapper;
import com.loki.tesis.user.repository.UserRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true) // Esto hace que por defecto todos los metodos sean de solo lectura, a menos que se especifique lo contrario.
public class UserService {
    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final CredentialService credentialService;
    private final AuthMapper authMapper;

    @PersistenceContext
    private EntityManager entityManager;


    public UserResponseDTO getUserByUuid(UUID uuid) {
        User user = findUserEntityByUuid(uuid);
        return userMapper.toUserResponseDTO(user);
    }

    // Creo un nuevo usuario
    @Transactional
    public User createUser(User user) {
        return userRepository.save(user);
    }

    /* hago un Update del Usuario */
    @Transactional
    public AccountResponseDTO updateUser(UserUpdateDTO  userUpdateDTO, Credential credential) {
        User user = findUserEntityByUuid(credential.getUser().getUuid());
        userMapper.updateUserFromDTO(userUpdateDTO, user);
        userRepository.save(user);

        return authMapper.toAccountResponseDTO(user, credential);
    }

    @Transactional
    public void deleteUser(UUID uuid) {
        User user = findUserEntityByUuid(uuid);

        if (user.getStatus() == AccountStatus.INACTIVE) {
            throw new UserAlreadyInactiveException("El usuario ya esta inactivo");
        }
        user.setStatus(AccountStatus.INACTIVE); // Aca hacemos la baja logica.

        Credential credential = credentialService.findByUuid(uuid);
        credential.setTokenVersion(credential.getTokenVersion() + 1);

        userRepository.save(user);
    }

    /* Funciones privadas */

    public User findUserEntityByUuid(UUID uuid) {
        return userRepository.findByUuid(uuid)
                .orElseThrow(() -> new UserNotFoundException("El usuario con UUID " + uuid + " no fue encontrado"));
    }
}
