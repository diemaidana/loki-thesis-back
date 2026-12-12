package com.loki.tesis.orders;

import com.loki.tesis.auth.credential.entity.Credential;
import com.loki.tesis.auth.exception.EmailNotVerifiedException;
import com.loki.tesis.auth.exception.ForbiddenException;
import com.loki.tesis.cart.entities.Cart;
import com.loki.tesis.cart.entities.CartIllegalException;
import com.loki.tesis.cart.entities.CartItem;
import com.loki.tesis.cart.repositories.CartRepository;
import com.loki.tesis.offers.OfferEntity;
import com.loki.tesis.offers.OfferRepository;
import com.loki.tesis.offers.OfferStatus;
import com.loki.tesis.orders.dtos.OrderItemInput;
import com.loki.tesis.orders.dtos.OrderResponseDTO;
import com.loki.tesis.products.entities.Product;
import com.loki.tesis.shared.mercadoPago.MercadoPagoItemDTO;
import com.loki.tesis.shared.mercadoPago.MercadoPagoService;
import com.loki.tesis.user.entity.User;
import com.loki.tesis.user.repository.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrderService {
    private final OrderRepository orderRepository;
    private final OrderMapper orderMapper;
    private final MercadoPagoService mercadoPagoService;
    private final UserRepository userRepository;
    private final CartRepository cartRepository;
    private final OfferRepository offerRepository;

    @Transactional
    public OrderResponseDTO createOrder(User buyer, List<OrderItemInput> items) {
        if(items == null || items.isEmpty())
            throw new IllegalArgumentException("La orden debe tener al menos un producto.");

        OrderEntity order = new OrderEntity();
        order.setBuyer(buyer);

        BigDecimal totalPrice = BigDecimal.ZERO;

        for(OrderItemInput item : items) {
            OrderItemEntity newItem = new OrderItemEntity();
            newItem.setProduct(item.product());
            newItem.setAmount(item.amount());
            newItem.setPrice(item.unitPrice());

            order.addItem(newItem);

            BigDecimal subtotal = item.unitPrice().multiply(BigDecimal.valueOf(item.amount()));
            totalPrice = totalPrice.add(subtotal);
        }

        order.setTotalPrice(totalPrice);

        order = orderRepository.save(order);

        List<MercadoPagoItemDTO> mpItems = order.getItems().stream()
                .map(i -> new MercadoPagoItemDTO(
                        i.getProduct().getTitle(),
                        i.getAmount(),
                        i.getPrice())
                )
                .toList();

        String paymentUrl = mercadoPagoService.createPreference(
                mpItems,
                order.getOrderId()
        );

        order.setPaymentUrl(paymentUrl);

        return orderMapper.toOrderResponseDTO(order);
    }

    @Transactional
    public OrderResponseDTO checkoutCart(UUID cartCode, Credential credential) {
        User buyer = credential.getUser();

        Cart cart = cartRepository.findByUserIdAndCartCode(buyer.getId(), cartCode)
                .orElseThrow(() -> new EntityNotFoundException("No existe el carrito."));

        if(cart.getCartItems().isEmpty())
            throw new CartIllegalException("El carrito no puede estar vacio.");

        if(cart.isStockValid())
            throw new CartIllegalException("No hay suficiente stock.");

        List<OrderItemInput> items = createOrderItems(cart.getCartItems());

        OrderResponseDTO order = createOrder(buyer, items);

        cart.clearItems();

        return order;
    }

    @Transactional
    public OrderResponseDTO checkoutOffer(UUID offerCode, Credential credential) {
        if(!credential.isEmailVerified())
            throw new EmailNotVerifiedException("El usuario no tiene email verificado.");

        OfferEntity offer = offerRepository.findByOfferCodeAndStatusIn(offerCode, List.of(OfferStatus.ACCEPTED))
                .orElseThrow(() -> new EntityNotFoundException("No se encontro la oferta."));

        User buyer = credential.getUser();

        if(!offer.isBuyerValid(buyer.getUuid()))
            throw new ForbiddenException("Solo el comprador puede pagar esta oferta.");

        Product product = offer.getProduct();

        if(!product.isPublished() && !product.isEnoughStock(offer.getAmount()))
            throw new IllegalStateException("El producto ya no se encuentra disponible.");

        offer.setStatus(OfferStatus.ORDERED);

        OrderItemInput item = new OrderItemInput(
                product,
                offer.getPrice(),
                offer.getAmount()
        );

        return createOrder(buyer, List.of(item));
    }

    private List<OrderItemInput> createOrderItems(List<CartItem> cartItems) {
        return cartItems.stream()
                .map(i -> new OrderItemInput(i.getProduct(), i.getUnitPrice(), i.getQuantity()))
                .toList();
    }

}
