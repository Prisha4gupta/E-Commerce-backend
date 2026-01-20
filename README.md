# E-Commerce Backend API

A minimal e-commerce backend system built with Spring Boot and MongoDB.

## Features

- ✅ Product management (create, list, search)
- ✅ Shopping cart (add, view, clear)
- ✅ Order creation from cart with stock validation
- ✅ Payment processing with mock payment service
- ✅ Webhook handling for payment status updates

## Prerequisites

- Java 17+
- Maven 3.x (install with `brew install maven`)
- MongoDB running on localhost:27017

### Install Maven (if not installed)
```bash
brew install maven
```

### Install MongoDB (if not installed)
```bash
brew tap mongodb/brew
brew install mongodb-community
brew services start mongodb-community
```

## Project Structure

```
e commerce/
├── ecommerce-api/           # Main API (port 8080)
└── mock-payment-service/    # Mock Payment (port 8081)
```

## Quick Start

### 1. Start MongoDB
```bash
mongod
```

### 2. Start Mock Payment Service
```bash
cd mock-payment-service
./mvnw spring-boot:run
```

### 3. Start E-Commerce API
```bash
cd ecommerce-api
./mvnw spring-boot:run
```

## API Endpoints

### Products
| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | /api/products | Create product |
| GET | /api/products | List all products |
| GET | /api/products/{id} | Get product by ID |
| GET | /api/products/search?q= | Search products |

### Cart
| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | /api/cart/add | Add to cart |
| GET | /api/cart/{userId} | Get user's cart |
| DELETE | /api/cart/{userId}/clear | Clear cart |

### Orders
| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | /api/orders | Create order from cart |
| GET | /api/orders/{orderId} | Get order details |
| GET | /api/orders/user/{userId} | Get user's orders |

### Payments
| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | /api/payments/create | Initiate payment |
| POST | /api/webhooks/payment | Payment webhook |

## Complete Order Flow

1. **Create Products**
   ```bash
   curl -X POST http://localhost:8080/api/products \
     -H "Content-Type: application/json" \
     -d '{"name":"Laptop","price":50000,"stock":10}'
   ```

2. **Add to Cart**
   ```bash
   curl -X POST http://localhost:8080/api/cart/add \
     -H "Content-Type: application/json" \
     -d '{"userId":"user123","productId":"<PRODUCT_ID>","quantity":2}'
   ```

3. **Create Order**
   ```bash
   curl -X POST http://localhost:8080/api/orders \
     -H "Content-Type: application/json" \
     -d '{"userId":"user123"}'
   ```

4. **Create Payment**
   ```bash
   curl -X POST http://localhost:8080/api/payments/create \
     -H "Content-Type: application/json" \
     -d '{"orderId":"<ORDER_ID>","amount":100000}'
   ```

5. **Check Order Status** (after ~3 seconds)
   ```bash
   curl http://localhost:8080/api/orders/<ORDER_ID>
   ```

## Error Handling

| Status | Scenario |
|--------|----------|
| 400 | Empty cart, insufficient stock, invalid request |
| 404 | Product/Order/Payment not found |
| 409 | Stock conflict during order creation |

## Testing

Import the Postman collection from `postman/ECommerce-API.postman_collection.json`
