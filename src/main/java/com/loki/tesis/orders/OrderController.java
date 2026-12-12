package com.loki.tesis.orders;

import com.loki.tesis.auth.credential.entity.Credential;
import com.loki.tesis.orders.dtos.OrderResponseDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @PostMapping("/checkout/cart/{cartCode}")
    public ResponseEntity<OrderResponseDTO> checkoutCart(@PathVariable UUID cartCode,
                                                         @AuthenticationPrincipal Credential credential) {
        return ResponseEntity.ok(orderService.checkoutCart(cartCode, credential));
    }

    @PostMapping("/checkout/offer/{offerCode}")
    public ResponseEntity<OrderResponseDTO> checkoutOffer(@PathVariable UUID offerCode,
                                                          @AuthenticationPrincipal Credential credential) {
        return ResponseEntity.ok(orderService.checkoutOffer(offerCode, credential));
    }
}