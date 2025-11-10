# 🛒 E-Commerce Backend – Spring Boot Microservices + Razorpay QR

Real online store backend that actually works.  
Scan QR → Pay via UPI → Order delivered. Done.


### What’s Inside
- 8 microservices (auth, product, cart, order, payment, gateway, eureka, config)
- JWT login (User + Admin roles)
- Razorpay QR Code payment (test mode – use success@razorpay)
- Auto stock reduce
- Cart clears after payment
- MongoDB
- Eureka dashboard
- Everything runs locally in 30 seconds

### Features
- Real payment gateway (not fake simulation)
- Proper microservices (not monolithic mess)
- Clean JWT + role security
- Full flow working end-to-end

### How to Run

```bash
# 1. Start in this order
./mvnw spring-boot:run -pl config-server
./mvnw spring-boot:run -pl eureka-server
./mvnw spring-boot:run -pl api-gateway
./mvnw spring-boot:run -pl auth-service
./mvnw spring-boot:run -pl product-service
./mvnw spring-boot:run -pl cart-service
./mvnw spring-boot:run -pl order-service
./mvnw spring-boot:run -pl payment-service

### Quick Test Flow
# Register admin
POST http://localhost:8080/auth/register
{"email":"admin@example.com","password":"admin123","role":"ADMIN"}

# Login → copy token
POST http://localhost:8080/auth/login
{"email":"admin@example.com","password":"admin123"}

# Add product
POST http://localhost:8080/products
Authorization: Bearer <token>
{"name":"iPhone 16","price":99999,"stock":5}

# Register normal user → login → add to cart → place order → scan QR → pay with success@razorpay

Webhook Setup (One Time)
bashngrok http 8080
Copy the https URL → paste in Razorpay dashboard → Events: qr_code.paid

Ports

Gateway: 8080
Eureka: 8761 (dashboard)
Config: 8888

Built by @Akshay_kubade_
November 2025
India 🇮🇳


