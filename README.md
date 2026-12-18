# 🛍️ ECommerce Backend

![Java](https://img.shields.io/badge/Java-21-orange?logo=openjdk)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1.2-brightgreen?logo=springboot)
![MySQL](https://img.shields.io/badge/MySQL-8-blue?logo=mysql)
![Security](https://img.shields.io/badge/Security-JWT%20%7C%20RBAC-6f42c1)

A production-style, multi-vendor e-commerce REST API built with Java 21 and Spring Boot. The platform provides separate administrator, seller, and customer workflows—from account activation and catalogue management to cart, wishlist, checkout, delivery, returns, refunds, and product reviews.

The project is designed around a layered architecture, UUID-based entities, role-based access control, transactional service methods, and DTO-based API contracts.

**Quick navigation:** [Highlights](#features) · [Technology](#technology-stack) · [Architecture](#application-structure) · [Setup](#setup) · [API guide](#api-usage) · [Testing](#build-and-tests)

## 🚦 Project status

The core ecommerce workflows are implemented and documented. Use the `main` branch as the stable integration branch; phase branches contain the incremental development history.

> **Security note:** Never commit `.env` files, database passwords, SMTP credentials, JWT secrets, access tokens, or refresh tokens.

<a name="technology-stack"></a>

## 🛠️ Technology Stack

- Java 21
- Spring Boot 4.1.2
- Spring Web MVC and Jakarta Bean Validation
- Spring Security with BCrypt and JWT authentication
- Spring Data JPA and Hibernate
- MySQL 8
- Spring Mail with asynchronous email processing
- Spring Scheduling
- Springdoc OpenAPI / Swagger UI
- Maven Wrapper and Lombok

<a name="features"></a>

## ✨ Highlights

### 🔐 Authentication and Accounts

- Customer and seller registration with unique email addresses.
- Customer activation tokens and activation-link resending.
- Administrator approval of seller accounts.
- Login with access and refresh tokens, refresh-token rotation, and logout.
- Database-backed access-token validation and revocation.
- Failed-login tracking and account locking for non-admin accounts.
- Forgot-password, reset-password, and authenticated password changes.
- One role per account: `ROLE_ADMIN`, `ROLE_SELLER`, or `ROLE_CUSTOMER`.
- Role-based endpoint access and resource-ownership checks.
- Customer and seller profile management, address management, and profile images.

### 📦 Categories and Products

- Hierarchical categories with parent, child, and leaf relationships.
- Reusable metadata fields with category-specific allowed values.
- Seller product creation and administrator activation/deactivation.
- Product variations with metadata, price, quantity, and images.
- Variation validation against the product category's allowed metadata.
- Seller product updates, variation updates, and product soft deletion.
- Primary-image replacement and retrieval for sellers and administrators.
- Customer product details, category browsing across descendants, and similar products.
- Category filtering details: configured metadata, available brands, and price range.
- Paginated product lists with supported sorting and search options.

### 🛒 Cart and Wishlist

- Add variations to Cart and accumulate their requested quantities.
- View current prices, line totals, availability, and stock sufficiency.
- Replace quantities, remove individual items, or empty the Cart.
- Remove a Cart item by updating its quantity to zero.
- Save unavailable variations to a wishlist, view saved entries, and remove them.
- Move variations between Cart and wishlist using their shared storage model.
- Cart and wishlist operations do not reserve or deduct stock.

### 🧾 Orders

- Full-Cart, selected-Cart, and direct single-variation checkout.
- Cash on Delivery (`COD`) order placement.
- Server-calculated purchase totals and stored unit-price snapshots.
- Delivery-address snapshots that preserve the purchase-time address.
- Transactional order creation, stock deduction, and purchased Cart-item removal.
- Pessimistic variation locking during checkout and stock-changing operations.
- Customer order details and paginated order history.
- Seller listing restricted to purchases of that seller's products.
- Administrator order listing with an optional customer filter.
- Current item status and an append-only transition history.
- Customer cancellation and return requests with ownership and eligibility checks.
- Seller/admin confirmation, rejection, shipping, delivery, and return/pickup progression.
- Stock restoration on order rejection, eligible cancellation, and completed return pickup.

### ⚙️ Supporting Capabilities

- Configurable seller reminder emails for items awaiting confirmation or rejection.
- English, Hindi, and German message bundles selected through `Accept-Language`.
- JPA auditing for mapped entities, using the authenticated identity where available.
- Centralized handling for application, validation, upload, and media-type errors.
- Local filesystem image storage with image-format and size validation.
- OpenAPI documentation and Swagger UI.

### 🔄 Typical request flow

```text
Client (Postman / Frontend)
        ↓
JWT security filter + role authorization
        ↓
Controller validates request DTO
        ↓
Service applies business rules in a transaction
        ↓
Repository reads/writes MySQL
        ↓
DTO response returned to client
```

<a name="application-structure"></a>

## 🏗️ Application Structure

The base Java package is `com.zubair.ecommerce`.

- `controller`: HTTP endpoints and request validation.
- `dto`: request and response models.
- `service` / `service.impl`: business rules and transaction boundaries.
- `repository`: database access, projections, and locking queries.
- `entity`: JPA persistence mappings.
- `enums`: account roles, address labels, payment methods, and order statuses.
- `config`: security, auditing, async processing, internationalization, and scheduling.
- `filter` / `util`: JWT request authentication and token operations.
- `bootstrap`: role and administrator initialization.
- `scheduler`: pending-order reminder execution.
- `exception` / `handler`: application exceptions and response handling.

Requests pass through the security filter chain before reaching controllers. Controllers delegate to services, which apply business rules and use repositories to access MySQL. DTOs define the API representation.

## 📋 Prerequisites

- JDK 21 configured through `JAVA_HOME`.
- A running MySQL 8 server.
- An SMTP account or development SMTP server.
- Git and a terminal. The included Maven Wrapper downloads Maven when needed.
- Optional: Postman, DBeaver, and IntelliJ IDEA.

<a name="setup"></a>

## 🚀 Local Setup

### 1. Clone the application

```bash
git clone https://github.com/ZubairTTN/ecommerce-backend.git
cd ecommerce-backend
```

### 2. Create the database and user

Run the following with a MySQL account that can create users and grant privileges. Replace the sample password with your own value.

```sql
CREATE DATABASE IF NOT EXISTS Ecommerce
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_0900_ai_ci;

CREATE USER IF NOT EXISTS 'ecommerce_dev_user'@'localhost'
    IDENTIFIED BY 'replace-with-database-password';

GRANT ALL PRIVILEGES ON Ecommerce.*
    TO 'ecommerce_dev_user'@'localhost';
```

If the database user already exists, `CREATE USER IF NOT EXISTS` preserves its existing password. Use that password in your environment configuration, or update it explicitly through MySQL.

The checked-in datasource configuration uses:

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/Ecommerce
spring.datasource.username=ecommerce_dev_user
spring.jpa.hibernate.ddl-auto=update
```

Hibernate creates or updates mapped tables when the application starts. Match the database name's case to the JDBC URL.

### 3. Configure environment variables

Create a local `.env` file in the project root:

```dotenv
ECOMMERCE_DB_PASSWORD='replace-with-database-password'
ECOMMERCE_ADMIN_EMAIL='admin@example.com'
ECOMMERCE_ADMIN_PASSWORD='ChangeMe@123'

JWT_SECRET='replace-with-a-base64-encoded-signing-key'

SMTP_HOST='smtp.example.com'
SMTP_PORT=587
SMTP_USERNAME='your-smtp-username'
SMTP_PASSWORD='your-smtp-password'
SMTP_AUTH=true
SMTP_STARTTLS=true
MAIL_FROM='your-sender@example.com'
```

Generate a Base64 signing key with:

```bash
openssl rand -base64 32
```

Copy the generated value into `JWT_SECRET`. The application decodes this value and uses it to sign HS256 JWTs.

The `.env` file is ignored by Git. Load it into the shell before starting the application; merely creating it does not load the values automatically:

```bash
set -a
source .env
set +a
```

For IntelliJ, supply the same variables in the application's Run Configuration, or launch it from a shell that has exported them.

### 4. Configure seller reminders

For daily reminders at midnight, set these values in `src/main/resources/application.properties`:

```properties
app.order-reminder.enabled=true
app.order-reminder.cron=0 0 0 * * *
app.order-reminder.timezone=Asia/Kolkata
```

For local testing, `0 * * * * *` runs at the beginning of every minute. Restore the daily expression after testing.

The job finds `ORDER_PLACED` items and sends one asynchronous summary per seller. It runs while the application is running and leaves order states, stock, and payments unchanged.

Disable reminders for a local run with:

```bash
./mvnw spring-boot:run -Dspring-boot.run.arguments="--app.order-reminder.enabled=false"
```

### 5. Run the application

From the project root, with the environment variables loaded:

```bash
./mvnw spring-boot:run
```

On startup, the application creates missing roles and initializes the configured administrator when that email does not already exist. An existing administrator's password is preserved.

Default URLs:

- API base: `http://localhost:8080`
- Swagger UI: `http://localhost:8080/swagger-ui/index.html`
- OpenAPI document: `http://localhost:8080/v3/api-docs`

<a name="api-usage"></a>

## 🔌 Using the API

All protected endpoints require:

```http
Authorization: Bearer <accessToken>
```

Use the Swagger UI for the complete endpoint list and generated request schemas:

`http://localhost:8080/swagger-ui/index.html`

### Authenticate

```http
POST /api/auth/login
Content-Type: application/json
```

```json
{
  "email": "admin@example.com",
  "password": "your-configured-admin-password"
}
```

Login returns an access token, refresh token, token type, email, and role. Send the access token on protected requests:

```http
Authorization: Bearer <accessToken>
```

Use no inherited Bearer header on login and refresh requests. A supplied expired token is checked by the JWT filter before the controller runs.

Refresh tokens through:

```http
POST /api/auth/refresh
Content-Type: application/json
```

```json
{
  "refreshToken": "<refreshToken>"
}
```

The refresh operation rotates the token pair. Save both returned tokens for subsequent requests.

### Register a Customer

```http
POST /api/auth/register/customer
Content-Type: application/json
```

```json
{
  "email": "customer@example.com",
  "password": "Example@123",
  "confirmPassword": "Example@123",
  "firstName": "Demo",
  "lastName": "Customer",
  "phoneNumber": "9876543210"
}
```

Use the activation token sent by email with:

```http
PUT /api/auth/activate?token=<activationToken>
```

Seller registration uses `/api/auth/register/seller`; its request schema is available in Swagger UI. Sellers require administrator activation/approval before using seller features.

### Product Variation Uploads

Variation creation accepts multipart form-data:

```http
POST /api/seller/products/{productId}/variations
```

Supply:

- `data`: a text part with its own Content-Type set to `application/json`.
- `primaryImage`: an image file.
- `secondaryImages`: optional image files, using the same part name for multiple files.

Example `data` part:

```json
{
  "quantityAvailable": 10,
  "price": 599.00,
  "metadata": {
    "Color": "Black",
    "Size": "M"
  }
}
```

Metadata names and values must be configured for the product's category. Let Postman or your HTTP client generate the overall multipart Content-Type header and boundary.

Images are converted to PNG. Configuration permits 5 MB per file and 30 MB per multipart request. Files are stored beneath `uploads/profiles` and `uploads/products`, relative to the working directory.

### 🛒 Cart and Wishlist

Add to Cart:

```http
POST /api/customer/cart
Content-Type: application/json
```

```json
{
  "productVariationId": "<variation-uuid>",
  "quantity": 2
}
```

Adding the same variation again increases its Cart quantity. Updating a quantity replaces it:

```http
PUT /api/customer/cart/{variationId}
```

```json
{
  "quantity": 3
}
```

Setting the quantity to zero removes the Cart item.

Wishlist endpoints:

```http
POST /api/customer/wishlist/{variationId}
GET /api/customer/wishlist
DELETE /api/customer/wishlist/{variationId}
```

A customer/variation pair has one row in the shared Cart table. Saving a Cart item to the wishlist moves it there. Adding a wishlist item to Cart moves it back after availability and stock validation. Checkout and Cart clearing exclude wishlist entries.

### Place an Order

Full-Cart checkout:

```http
POST /api/customer/orders
Content-Type: application/json
```

```json
{
  "addressId": "<customer-address-uuid>",
  "paymentMethod": "COD"
}
```

Partial-Cart checkout uses `/api/customer/orders/partial` and adds:

```json
{
  "addressId": "<customer-address-uuid>",
  "paymentMethod": "COD",
  "productVariationIds": [
    "<first-variation-uuid>",
    "<second-variation-uuid>"
  ]
}
```

Direct checkout uses `/api/customer/orders/direct`:

```json
{
  "addressId": "<customer-address-uuid>",
  "paymentMethod": "COD",
  "productVariationId": "<variation-uuid>",
  "quantity": 1
}
```

Direct checkout leaves the Cart unchanged. Cart checkout removes only the purchased Cart rows.

Stock is checked and deducted during the order transaction. Unit prices and delivery addresses are copied into the purchase records. For COD placement, `amountPaid` starts at zero; `totalAmount` represents the order value.

### Change an Order Item's Status

The owning seller uses:

```http
PATCH /api/seller/orders/items/{itemId}/status
```

An administrator uses:

```http
PATCH /api/admin/orders/items/{itemId}/status
```

Example body:

```json
{
  "fromStatus": "ORDER_PLACED",
  "toStatus": "ORDER_CONFIRMED",
  "notes": "Order accepted"
}
```

`itemId` is the purchased item's UUID from `order_product`, rather than the overall order UUID or catalogue variation UUID. The server checks the actual current status, permitted transition, and actor's access rights before changing state and appending history.

Customers can request eligible cancellation or return through:

```http
PATCH /api/customer/orders/items/{itemId}/cancel
PATCH /api/customer/orders/items/{itemId}/return
```

Cancellation checks the product's cancellable flag and the item's state. Return requests require delivery and a returnable product. These operations use the product's current policy flags.

## 🧭 API Areas

- `/api/auth`: registration, activation, login, refresh, logout, passwords, and current account.
- `/api/admin`: account administration, categories, metadata, product approval, and orders.
- `/api/seller`: seller profile/address, category information, products, variations, images, and purchased-item processing.
- `/api/customer`: profile/addresses, catalogue browsing, category filter information, Cart, wishlist, and orders.
- `/api/users/me/image`: authenticated profile-image upload and retrieval.

Swagger UI provides the individual request schemas and endpoint definitions.

## 🌐 Pagination and Languages

List endpoints expose their supported query parameters in Swagger UI. Typical parameters are `pageNumber`, `pageSize`, `sort`, and `order`; pages start at zero. Product and order pagination validates page sizes from 1 to 100 and restricts sort fields to supported properties.

Example:

```http
GET /api/customer/orders?pageNumber=0&pageSize=10&sort=createdDate&order=DESC
```

Customer category-product browsing includes descendant categories. The administrator's category product filter matches the exact category UUID. Similar products use the current product's exact category and exclude that product.

The category filtering-details endpoint returns configured options: metadata directly assigned to the selected category, plus brands and prices from eligible products under that category and descendants.

Translated messages use the request header:

```http
Accept-Language: de
```

Supported locale codes are `en`, `hi`, and `de`, with English as the default. Database content such as product names is returned as stored.

<a name="build-and-tests"></a>

## 🧪 Build and Tests

With MySQL and the required environment variables available:

```bash
./mvnw test
./mvnw package
```

Run the packaged application from the project root:

```bash
java -jar target/ecommerce-0.0.1-SNAPSHOT.jar
```

The generated Spring context test loads the application configuration and requires its configured external services and environment. Postman can be used to exercise complete role-specific flows.

## 🌿 Development Workflow

Development is organized into phase branches. Changes are committed and pushed to the current phase branch, reviewed through a pull request, and merged into `main` before the next phase is based on it.

The application uses UUID identifiers, DTO-based API responses, service-layer transactions, and ownership-scoped repository queries. Catalogue entities use soft deletion where implemented; Cart and wishlist removal delete their rows directly.
