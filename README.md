# UniPrint Backend - Java/Spring Boot

A print management system backend converted from Node.js/TypeScript to Java/Spring Boot.

## Features

- User authentication (Register, Login, Logout)
- Google OAuth integration
- Print job management
- PDF file upload and processing
- Payment integration with Razorpay
- JWT token authentication
- Cookie-based session management

## Tech Stack

- **Java 17**
- **Spring Boot 3.2.0**
- **Spring Security** (JWT authentication)
- **Spring Data MongoDB** (NoSQL database)
- **Razorpay SDK** (Payment processing)
- **PDFBox** (PDF processing)
- **Maven** (Build tool)

## Prerequisites

- Java 17 or higher
- Maven 3.6+
- MongoDB 4.4+
- Node.js 18+ (for running the frontend)

## Installation

### 1. Clone the Repository

```bash
git clone <repository-url>
cd uniprint-java
```

### 2. Configure Environment Variables

Create a `.env` file in the `src/main/resources` directory or set environment variables:

```bash
# Server Configuration
PORT=5000
NODE_ENV=development

# MongoDB Configuration
MONGODB_URI=mongodb://localhost:27017/uniprint

# JWT Configuration
JWT_SECRET=your-super-secret-jwt-key-change-in-production

# Cookie Configuration
COOKIES_SECRET=cookie-secret-key

# Client URL (for CORS and OAuth redirects)
CLIENT_URL=http://localhost:5173

# Base URL
BASE_URL=http://localhost:5000

# Razorpay Configuration (Optional for payments)
RZP_KEY_ID=your_razorpay_key_id
RZP_KEY_SECRET=your_razorpay_key_secret
RZP_WEBHOOK_SECRET=your_razorpay_webhook_secret

# Google OAuth Configuration (Optional for Google login)
GOOGLE_CLIENT_ID=your_google_client_id
GOOGLE_CLIENT_SECRET=your_google_client_secret

# Database Configuration (for MySQL backup)
DB_USERNAME=root
DB_PASSWORD=
```

### 3. Build and Run

```bash
# Build the project
mvn clean install

# Run the application
mvn spring-boot:run
```

Or with environment variables:

```bash
mvn spring-boot:run \
  -Dspring-boot.run.arguments="--MONGODB_URI=mongodb://localhost:27017/uniprint --JWT_SECRET=your-secret"
```

### 4. Using JAR

```bash
# Build
mvn clean package -DskipTests

# Run
java -jar target/uniprint-backend-1.0.0.jar
```

## API Endpoints

### Authentication

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/auth/register` | Register a new user |
| POST | `/api/auth/login` | Login user |
| POST | `/api/auth/logout` | Logout user |
| GET | `/api/auth/me` | Get current user |

### Print Jobs

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/print/upload` | Upload a file (PDF/PNG/JPEG) |
| POST | `/api/print` | Create a print job |
| GET | `/api/print` | Get user's print jobs |
| GET | `/api/print/{id}` | Get print job by ID |
| POST | `/api/print/order` | Create Razorpay order |
| POST | `/api/print/verify-payment` | Verify payment webhook |
| GET | `/api/print/page-count` | Get PDF page count |

### Public

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/` | Health check |
| GET | `/uploads/{file}` | Access uploaded files |

## Project Structure

```
uniprint-java/
├── pom.xml
├── src/
│   └── main/
│       ├── java/
│       │   └── com/
│       │       └── uniprint/
│       │           ├── UniPrintApplication.java      # Main application
│       │           ├── config/
│       │           │   └── WebConfig.java            # Web configuration
│       │           ├── controller/
│       │           │   ├── AuthController.java       # Authentication endpoints
│       │           │   ├── PrintController.java       # Print job endpoints
│       │           │   └── HomeController.java       # Home/health endpoints
│       │           ├── dto/
│       │           │   ├── RegisterRequest.java
│       │           │   ├── LoginRequest.java
│       │           │   ├── UserResponse.java
│       │           │   ├── PrintJobRequest.java
│       │           │   ├── PrintJobResponse.java
│       │           │   ├── FileUploadResponse.java
│       │           │   └── RazorpayOrderRequest.java
│       │           ├── entity/
│       │           │   ├── User.java                 # User entity (MongoDB)
│       │           │   └── PrintJob.java             # Print job entity
│       │           ├── exception/
│       │           │   ├── ApiException.java          # Custom API exception
│       │           │   └── GlobalExceptionHandler.java
│       │           ├── repository/
│       │           │   ├── UserRepository.java
│       │           │   └── PrintJobRepository.java
│       │           ├── security/
│       │           │   ├── JwtTokenProvider.java      # JWT token handling
│       │           │   ├── JwtAuthenticationFilter.java
│       │           │   ├── SecurityConfig.java        # Spring Security config
│       │           │   └── UserPrincipal.java
│       │           ├── service/
│       │           │   ├── AuthService.java           # Authentication logic
│       │           │   ├── PrintService.java          # Print job logic
│       │           │   └── FileUploadService.java     # File upload handling
│       │           └── util/
│       │               ├── ApiResponse.java            # Standard API response
│       │               ├── AmountCalculator.java      # Print cost calculation
│       │               └── PdfPageCountExtractor.java # PDF page counting
│       └── resources/
│           └── application.properties                 # Application configuration
└── README.md
```

## Conversion Notes

### From Node.js/TypeScript to Java/Spring Boot

| TypeScript | Java |
|------------|------|
| `import` | `import` |
| `export` | `public class` / `public interface` |
| `interface` | `interface` or `class` |
| `Request`, `Response` | `HttpServletRequest`, `HttpServletResponse` |
| Middleware | Filter / Interceptor |
| `asyncHandler` | `@RestController` with `@ExceptionHandler` |
| Mongoose Model | MongoDB Document / JPA Entity |
| `express-validator` | `jakarta.validation` |
| `passport-jwt` | `spring-security-jwt` |
| `multer` | `MultipartFile` |
| `cookie-parser` | `HttpServletRequest.getCookies()` |
| `cors` | `WebMvcConfigurer` with CORS config |

## Database

This application uses MongoDB by default. You can also switch to MySQL by:

1. Adding MySQL dependency to `pom.xml`
2. Configuring `application.properties` with MySQL settings
3. Converting entities to JPA annotations

## Docker Support

Build Docker image:

```bash
docker build -t uniprint-backend .
```

Run Docker container:

```bash
docker run -p 5000:5000 \
  -e MONGODB_URI=mongodb://host.docker.internal:27017/uniprint \
  -e JWT_SECRET=your-secret \
  uniprint-backend
```

## Troubleshooting

### Common Issues

1. **MongoDB Connection Error**: Ensure MongoDB is running and `MONGODB_URI` is correct
2. **JWT Secret Not Set**: Set a strong secret in `JWT_SECRET` environment variable
3. **File Upload Fails**: Ensure the `uploads` directory exists and is writable
4. **Google OAuth Not Working**: Verify `GOOGLE_CLIENT_ID` and `GOOGLE_CLIENT_SECRET`

### Logs

Check application logs for debugging. Enable debug logging in `application.properties`:

```properties
logging.level.com.uniprint=DEBUG
```

## License

ISC
