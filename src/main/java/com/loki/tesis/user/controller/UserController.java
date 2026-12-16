package com.loki.tesis.user.controller;

import com.loki.tesis.auth.credential.entity.Credential;
import com.loki.tesis.auth.dto.response.AccountResponseDTO;
import com.loki.tesis.user.dto.UserUpdateDTO;
import com.loki.tesis.user.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/users")
@Validated
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    //El GET /users/me lo traemos desde auth. El endpoint esta funcionando ahi.

    @PatchMapping("/me")
    public ResponseEntity<AccountResponseDTO> updateUser(@AuthenticationPrincipal Credential credential,
                                                         @Valid @RequestBody UserUpdateDTO userUpdateDTO) {
        AccountResponseDTO updatedUser = userService.updateUser(userUpdateDTO, credential);
        return ResponseEntity.ok(updatedUser);
    }

    @DeleteMapping("/me")
    public ResponseEntity<Void> deleteUser(@AuthenticationPrincipal Credential credential) {
        userService.deleteUser(credential.getUser().getUuid());
        return ResponseEntity.noContent().build();
    }
}
