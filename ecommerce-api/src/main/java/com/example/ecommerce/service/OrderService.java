package com.example.ecommerce.service;

import com.example.ecommerce.dto.CreateOrderRequest;
import com.example.ecommerce.dto.OrderItemResponse;
import com.example.ecommerce.dto.OrderResponse;
import com.example.ecommerce.dto.PaymentInfo;
import com.example.ecommerce.exception.BadRequestException;
import com.example.ecommerce.exception.ConflictException;
import com.example.ecommerce.exception.ResourceNotFoundException;
import com.example.ecommerce.model.CartItem;
import com.example.ecommerce.model.Order;
import com.example.ecommerce.model.OrderItem;
import com.example.ecommerce.model.Payment;
import com.example.ecommerce.model.Product;
import com.example.ecommerce.repository.OrderItemRepository;
import com.example.ecommerce.repository.OrderRepository;
import com.example.ecommerce.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final PaymentRepository paymentRepository;
    private final CartService cartService;
    private final ProductService productService;

    @Transactional
    public OrderResponse createOrder(CreateOrderRequest request) {
        // Get cart items
        List<CartItem> cartItems = cartService.getCartItemsByUserId(request.getUserId());

        // Validate cart is not empty
        if (cartItems.isEmpty()) {
            throw new BadRequestException("Cart is empty");
        }

        // Re-validate stock and calculate total
        double totalAmount = 0;
        List<OrderItem> orderItems = new ArrayList<>();

        for (CartItem cartItem : cartItems) {
            Product product = productService.getProductById(cartItem.getProductId());

            // Re-validate stock during order creation
            if (product.getStock() < cartItem.getQuantity()) {
                throw new ConflictException("Stock unavailable for product: " + product.getName() +
                        ". Available: " + product.getStock() + ", Requested: " + cartItem.getQuantity());
            }

            totalAmount += product.getPrice() * cartItem.getQuantity();
        }

        // Create order
        Order order = new Order();
        order.setUserId(request.getUserId());
        order.setTotalAmount(totalAmount);
        order.setStatus("CREATED");
        order.setCreatedAt(Instant.now());
        order = orderRepository.save(order);

        // Create order items and deduct stock
        for (CartItem cartItem : cartItems) {
            Product product = productService.getProductById(cartItem.getProductId());

            OrderItem orderItem = new OrderItem();
            orderItem.setOrderId(order.getId());
            orderItem.setProductId(cartItem.getProductId());
            orderItem.setQuantity(cartItem.getQuantity());
            orderItem.setPrice(product.getPrice()); // Price at order time
            orderItemRepository.save(orderItem);
            orderItems.add(orderItem);

            // Deduct stock
            productService.updateStock(cartItem.getProductId(), cartItem.getQuantity());
        }

        // Clear cart
        cartService.clearCart(request.getUserId());

        // Build response
        return buildOrderResponse(order, orderItems, null);
    }

    public OrderResponse getOrderById(String orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));

        List<OrderItem> orderItems = orderItemRepository.findByOrderId(orderId);
        Payment payment = paymentRepository.findByOrderId(orderId).orElse(null);

        return buildOrderResponse(order, orderItems, payment);
    }

    public Order getOrderEntityById(String orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found"));
    }

    public void updateOrderStatus(String orderId, String status) {
        Order order = getOrderEntityById(orderId);
        order.setStatus(status);
        orderRepository.save(order);
    }

    public List<OrderResponse> getOrdersByUserId(String userId) {
        List<Order> orders = orderRepository.findByUserId(userId);
        return orders.stream()
                .map(order -> {
                    List<OrderItem> items = orderItemRepository.findByOrderId(order.getId());
                    Payment payment = paymentRepository.findByOrderId(order.getId()).orElse(null);
                    return buildOrderResponse(order, items, payment);
                })
                .collect(Collectors.toList());
    }

    private OrderResponse buildOrderResponse(Order order, List<OrderItem> items, Payment payment) {
        List<OrderItemResponse> itemResponses = items.stream()
                .map(item -> OrderItemResponse.builder()
                        .productId(item.getProductId())
                        .quantity(item.getQuantity())
                        .price(item.getPrice())
                        .build())
                .collect(Collectors.toList());

        PaymentInfo paymentInfo = null;
        if (payment != null) {
            paymentInfo = PaymentInfo.builder()
                    .id(payment.getId())
                    .status(payment.getStatus())
                    .amount(payment.getAmount())
                    .build();
        }

        return OrderResponse.builder()
                .id(order.getId())
                .userId(order.getUserId())
                .totalAmount(order.getTotalAmount())
                .status(order.getStatus())
                .items(itemResponses)
                .payment(paymentInfo)
                .build();
    }
}
