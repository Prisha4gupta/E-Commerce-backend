package com.example.ecommerce.service;

import com.example.ecommerce.dto.AddToCartRequest;
import com.example.ecommerce.dto.CartItemResponse;
import com.example.ecommerce.dto.ProductInfo;
import com.example.ecommerce.exception.BadRequestException;
import com.example.ecommerce.model.CartItem;
import com.example.ecommerce.model.Product;
import com.example.ecommerce.repository.CartItemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CartService {

    private final CartItemRepository cartItemRepository;
    private final ProductService productService;

    @Transactional
    public CartItem addToCart(AddToCartRequest request) {
        // Validate product exists
        Product product = productService.getProductById(request.getProductId());

        // Validate stock availability
        if (product.getStock() < request.getQuantity()) {
            throw new BadRequestException("Insufficient stock. Available: " + product.getStock());
        }

        // Check if item already in cart
        Optional<CartItem> existingItem = cartItemRepository
                .findByUserIdAndProductId(request.getUserId(), request.getProductId());

        if (existingItem.isPresent()) {
            // Update quantity
            CartItem cartItem = existingItem.get();
            int newQuantity = cartItem.getQuantity() + request.getQuantity();

            // Re-validate stock for total quantity
            if (product.getStock() < newQuantity) {
                throw new BadRequestException(
                        "Insufficient stock for total quantity. Available: " + product.getStock());
            }

            cartItem.setQuantity(newQuantity);
            return cartItemRepository.save(cartItem);
        } else {
            // Create new cart item
            CartItem cartItem = new CartItem();
            cartItem.setUserId(request.getUserId());
            cartItem.setProductId(request.getProductId());
            cartItem.setQuantity(request.getQuantity());
            return cartItemRepository.save(cartItem);
        }
    }

    public List<CartItemResponse> getCartByUserId(String userId) {
        List<CartItem> cartItems = cartItemRepository.findByUserId(userId);

        return cartItems.stream()
                .map(item -> {
                    Product product = productService.getProductById(item.getProductId());
                    return CartItemResponse.builder()
                            .id(item.getId())
                            .productId(item.getProductId())
                            .quantity(item.getQuantity())
                            .product(ProductInfo.builder()
                                    .id(product.getId())
                                    .name(product.getName())
                                    .price(product.getPrice())
                                    .build())
                            .build();
                })
                .collect(Collectors.toList());
    }

    public List<CartItem> getCartItemsByUserId(String userId) {
        return cartItemRepository.findByUserId(userId);
    }

    @Transactional
    public void clearCart(String userId) {
        cartItemRepository.deleteByUserId(userId);
    }
}
