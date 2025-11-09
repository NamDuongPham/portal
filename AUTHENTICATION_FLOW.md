# 🔐 HƯỚNG DẪN LUỒNG XỬ LÝ AUTHENTICATION VÀ JWT

## 📋 TỔNG QUAN

Hệ thống sử dụng **Spring Security** với **JWT (JSON Web Token)** để xác thực người dùng. Đây là kiến trúc stateless authentication, không lưu session trên server. Hệ thống sử dụng **Access Token** và **Refresh Token** với secret keys khác nhau để tăng cường bảo mật.

---

## 🔄 LUỒNG XỬ LÝ LOGIN

### **Bước 1: Client gửi request login**

```http
POST /api/auth/admin/login
Content-Type: application/json

{
  "username": "admin",
  "password": "password123"
}
```

### **Bước 2: Controller nhận request**

**File:** `AdminAuthController.java`

- Nhận request từ client
- Validate dữ liệu (`@Valid`)
- Gọi `AdminAuthService.login()`

### **Bước 3: Service xử lý authentication**

**File:** `AdminAuthService.java`

- Tạo `UsernamePasswordAuthenticationToken` với username và password
- Gọi `AuthenticationManager.authenticate()` để xác thực
- `AuthenticationManager` sẽ:
  1. Gọi `AdminUserDetailsService.loadUserByUsername()` để lấy thông tin user
  2. So sánh password với `PasswordEncoder` (BCrypt)
  3. Trả về `Authentication` nếu thành công

### **Bước 4: Tạo Access Token và Refresh Token**

**File:** `JwtService.java`

- **Access Token:**

  - Subject: username
  - JTI: UUID (ví dụ: `abc-123-def`)
  - Expiration: 3600 giây (1 giờ)
  - Secret: `app.jwt.secret`
  - Signature: HS256

- **Refresh Token:**
  - Subject: username
  - JTI: UUID (ví dụ: `xyz-789-ghi`)
  - Expiration: 86400 giây (24 giờ)
  - Secret: `app.jwt.refresh-secret` (khác với access token)
  - Signature: HS256

### **Bước 5: Lưu Refresh Token vào Redis**

**File:** `RefreshTokenService.java`

- Lưu refresh token vào Redis:
  - Key: `refresh_token:{token_string}`
  - Value: username
  - TTL: thời gian còn lại của token (24 giờ)

### **Bước 6: Trả về response**

**File:** `AuthResponse.java`

```json
{
  "message": "Login success",
  "result": {
    "access_token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
    "refresh_token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."
  }
}
```

---

## 🔒 LUỒNG XỬ LÝ REQUEST CÓ JWT

### **Bước 1: Client gửi request với token**

```http
GET /api/admin/users
Headers: {
  "Authorization": "Bearer eyJhbGc..."
}
```

### **Bước 2: JwtAuthenticationFilter xử lý**

**File:** `JwtAuthenticationFilter.java`

- Lọc mọi request trước khi vào controller
- Kiểm tra header `Authorization` có chứa "Bearer " không
- Nếu có:
  1. Trích xuất token (bỏ "Bearer ")
  2. Parse token bằng `JwtService.parseToken()`
  3. Kiểm tra token có trong blacklist không (Redis)
  4. Lấy username từ token (subject)
  5. Load `UserDetails` từ database
  6. Tạo `Authentication` và set vào `SecurityContext`

### **Bước 3: SecurityConfig kiểm tra quyền**

**File:** `SecurityConfig.java`

- Kiểm tra endpoint có cần authentication không
- Nếu cần và chưa có authentication → trả về 401 Unauthorized
- Nếu có authentication → cho phép truy cập

---

## 🚪 LUỒNG XỬ LÝ LOGOUT

### **Bước 1: Client gửi request logout**

```http
POST /api/auth/admin/logout
Authorization: Bearer {access_token}
Content-Type: application/json

{
  "refreshToken": "{refresh_token}"
}
```

### **Bước 2: Controller nhận request**

**File:** `AdminAuthController.java`

- Nhận access token từ header `Authorization`
- Nhận refresh token từ body request
- Validate input với `@Valid`

### **Bước 3: Revoke Access Token**

- Parse access token để lấy `jti` và `expiration`
- Gọi `TokenBlacklistService.revoke()`:
  - Key: `blacklist:{access_jti}`
  - Value: `"revoked"`
  - TTL: thời gian còn lại của token

### **Bước 4: Revoke và Xóa Refresh Token**

- Parse refresh token (dùng refresh secret)
- Revoke refresh token:
  - Key: `blacklist:{refresh_jti}`
  - Value: `"revoked"`
  - TTL: thời gian còn lại của token
- Xóa refresh token khỏi Redis:
  - `RefreshTokenService.deleteRefreshToken()`
  - Xóa key: `refresh_token:{token_string}`

### **Bước 5: Xử lý Exception (nếu có)**

**File:** `GlobalExceptionHandler.java`

- Nếu có lỗi (token không hợp lệ, đã hết hạn):
  - Throw `BadRequestException`
  - `GlobalExceptionHandler` bắt exception
  - Trả về `ErrorResponse` JSON:

```json
{
  "message": "Refresh token is invalid",
  "status": 400,
  "error": "Bad Request"
}
```

### **Bước 6: Trả về response**

- Thành công: `204 No Content`
- Lỗi: `400 Bad Request` với `ErrorResponse` JSON

---

## 📁 CẤU TRÚC CÁC FILE VÀ CHỨC NĂNG

### **1. Controller Layer**

#### `AdminAuthController.java`

**Vị trí:** `src/main/java/com/portal/portal/controller/`
**Chức năng:**

- Nhận HTTP request từ client
- Endpoint `/api/auth/admin/login`: Xử lý đăng nhập
- Endpoint `/api/auth/admin/logout`: Xử lý đăng xuất
  - Revoke access token (thêm vào blacklist)
  - Revoke refresh token (thêm vào blacklist)
  - Xóa refresh token khỏi Redis
- Validate input với `@Valid`
- Xử lý exception với custom exceptions

**Dependencies:**

- `AdminAuthService`: Xử lý logic đăng nhập
- `JwtService`: Parse token khi logout
- `TokenBlacklistService`: Thêm token vào blacklist khi logout
- `RefreshTokenService`: Xóa refresh token khỏi Redis

---

### **2. Service Layer**

#### `AdminAuthService.java`

**Vị trí:** `src/main/java/com/portal/portal/service/`
**Chức năng:**

- Xử lý logic đăng nhập
- Sử dụng `AuthenticationManager` để xác thực username/password
- Tạo Access Token và Refresh Token sau khi xác thực thành công
- Lưu refresh token vào Redis
- Trả về `AuthResponse` chứa cả 2 tokens

**Dependencies:**

- `AuthenticationManager`: Xác thực user (Spring Security)
- `JwtService`: Tạo JWT tokens
- `RefreshTokenService`: Lưu refresh token vào Redis
- `AdminRepository`: (có thể dùng để kiểm tra thêm thông tin)

**Luồng xử lý:**

```
1. Nhận AdminLoginRequest (username, password)
2. Tạo UsernamePasswordAuthenticationToken
3. Gọi authenticationManager.authenticate()
   → Spring Security tự động:
     - Gọi AdminUserDetailsService.loadUserByUsername()
     - So sánh password với BCrypt
4. Nếu thành công:
   - Tạo access token với claims (role: ADMIN)
   - Tạo refresh token
   - Lưu refresh token vào Redis
5. Trả về AuthResponse chứa cả 2 tokens
```

---

### **3. Security Configuration**

#### `SecurityConfig.java`

**Vị trí:** `src/main/java/com/portal/portal/security/`
**Chức năng:**

- Cấu hình Spring Security
- Định nghĩa endpoints nào cần authentication
- Đăng ký `JwtAuthenticationFilter` vào filter chain
- Cấu hình `PasswordEncoder` (BCrypt)
- Cấu hình `DaoAuthenticationProvider` để xác thực user

**Các Bean quan trọng:**

- `SecurityFilterChain`: Cấu hình bảo mật HTTP
- `AuthenticationManager`: Quản lý authentication
- `PasswordEncoder`: Mã hóa password (BCrypt)
- `DaoAuthenticationProvider`: Provider xác thực với database

**Cấu hình:**

- CSRF: Disabled (vì dùng JWT stateless)
- Session: STATELESS (không lưu session)
- Public endpoints: `/api/auth/admin/login`, `/actuator/health`
- Các endpoint khác: Cần authentication

---

### **4. JWT Service**

#### `JwtService.java`

**Vị trí:** `src/main/java/com/portal/portal/security/jwt/`
**Chức năng:**

- Tạo JWT token (access token và refresh token)
- Parse và validate JWT token
- Trích xuất thông tin từ token (username, jti, expiration)
- **Quan trọng:** Access token và refresh token sử dụng **secret keys khác nhau**

**Các method:**

- `generateToken(subject, claims)`: Tạo access token

  - Subject: username
  - Claims: role, và các thông tin khác
  - JTI: UUID để quản lý token (dùng cho blacklist)
  - Issuer: "portal"
  - Expiration: 3600 giây (từ config)
  - Signature: HS256 với `app.jwt.secret`

- `generateRefreshToken(subject)`: Tạo refresh token

  - Subject: username
  - JTI: UUID
  - Issuer: "portal"
  - Expiration: 86400 giây (từ config)
  - Signature: HS256 với `app.jwt.refresh-secret` (khác với access token)

- `parseToken(token)`: Parse và validate access token

  - Kiểm tra signature với access secret
  - Kiểm tra expiration
  - Trả về Claims nếu hợp lệ

- `parseRefreshToken(token)`: Parse và validate refresh token

  - Kiểm tra signature với refresh secret
  - Kiểm tra expiration
  - Trả về Claims nếu hợp lệ

- `extractJti(token)`: Lấy JWT ID (dùng cho blacklist)
- `extractSubject(token)`: Lấy username
- `extractExpiration(token)`: Lấy thời gian hết hạn

**Config từ `application.properties`:**

```properties
app.jwt.secret=Namduong2003 (Access token secret)
app.jwt.refresh-secret=Namduong0606 (Refresh token secret - khác với access token)
app.jwt.issuer=portal
app.jwt.expiration-seconds=3600 (Access token: 1 giờ)
app.jwt.refresh-expiration-seconds=86400 (Refresh token: 24 giờ)
```

**Lưu ý:** Secret keys được hash bằng SHA-256 để đảm bảo đủ 256 bits cho JWT HMAC-SHA256.

---

### **5. JWT Authentication Filter**

#### `JwtAuthenticationFilter.java`

**Vị trí:** `src/main/java/com/portal/portal/security/jwt/`
**Chức năng:**

- Lọc mọi HTTP request
- Trích xuất JWT token từ header `Authorization`
- Validate token
- Tạo `Authentication` và set vào `SecurityContext`

**Luồng xử lý:**

```
1. Kiểm tra header "Authorization" có tồn tại và bắt đầu bằng "Bearer "?
   → Nếu không: Cho request đi tiếp (có thể là public endpoint)

2. Trích xuất token (bỏ "Bearer ")

3. Parse token bằng JwtService.parseToken()
   → Nếu lỗi: Cho request đi tiếp (sẽ bị SecurityConfig chặn)

4. Kiểm tra token có trong blacklist không?
   → Nếu có: Cho request đi tiếp (token đã bị revoke)

5. Lấy username từ token (subject)

6. Load UserDetails từ database bằng AdminUserDetailsService

7. Tạo UsernamePasswordAuthenticationToken với UserDetails

8. Set vào SecurityContext

9. Cho request đi tiếp đến controller
```

**Dependencies:**

- `JwtService`: Parse token
- `UserDetailsService`: Load user từ database
- `TokenBlacklistService`: Kiểm tra token đã bị revoke chưa

---

### **6. User Details Service**

#### `AdminUserDetailsService.java`

**Vị trí:** `src/main/java/com/portal/portal/security/`
**Chức năng:**

- Implement `UserDetailsService` của Spring Security
- Load thông tin user từ database khi cần xác thực
- Được gọi bởi:
  1. `AuthenticationManager` khi login (để so sánh password)
  2. `JwtAuthenticationFilter` khi validate token (để lấy authorities)

**Method:**

- `loadUserByUsername(username)`:
  - Tìm Admin trong database
  - Trả về `UserDetails` (Spring Security User object)
  - Chứa: username, password (hashed), authorities (roles)

**Dependencies:**

- `AdminRepository`: Truy vấn database

---

### **7. Token Blacklist Service**

#### `TokenBlacklistService.java`

**Vị trí:** `src/main/java/com/portal/portal/redis/`
**Chức năng:**

- Quản lý danh sách token đã bị revoke (logout)
- Sử dụng Redis để lưu trữ
- Key format: `blacklist:{jti}`
- TTL: Tự động expire khi token hết hạn

**Methods:**

- `revoke(jti, expiresAt)`: Thêm token vào blacklist

  - Lưu vào Redis với key `blacklist:{jti}`
  - Set TTL = thời gian còn lại của token
  - Value: `"revoked"`

- `isRevoked(jti)`: Kiểm tra token có bị revoke không
  - Kiểm tra key có tồn tại trong Redis không

**Dependencies:**

- `StringRedisTemplate`: Redis client

---

### **8. Refresh Token Service**

#### `RefreshTokenService.java`

**Vị trí:** `src/main/java/com/portal/portal/redis/`
**Chức năng:**

- Quản lý refresh token trong Redis
- Lưu refresh token khi login
- Xóa refresh token khi logout
- Key format: `refresh_token:{token_string}`

**Methods:**

- `saveRefreshToken(token, username, expiresAt)`: Lưu refresh token

  - Key: `refresh_token:{token_string}`
  - Value: username
  - TTL: thời gian còn lại của token

- `exists(token)`: Kiểm tra refresh token có tồn tại không

  - Kiểm tra key có tồn tại trong Redis không

- `deleteRefreshToken(token)`: Xóa refresh token
  - Xóa key `refresh_token:{token_string}` khỏi Redis

**Dependencies:**

- `StringRedisTemplate`: Redis client

---

### **9. Exception Handling**

#### `GlobalExceptionHandler.java`

**Vị trí:** `src/main/java/com/portal/portal/exception/`
**Chức năng:**

- Xử lý exception tập trung cho toàn bộ application
- Tự động bắt và trả về response JSON đẹp
- Sử dụng `@RestControllerAdvice` để áp dụng cho tất cả controllers

**Các exception handlers:**

- `BadRequestException`: Trả về 400 Bad Request
- `UnauthorizedException`: Trả về 401 Unauthorized
- `MethodArgumentNotValidException`: Validation errors → 400 Bad Request
- `Exception`: Generic exception → 500 Internal Server Error

**Response format:**

```json
{
  "message": "Error message",
  "status": 400,
  "error": "Bad Request"
}
```

#### `BadRequestException.java`

**Vị trí:** `src/main/java/com/portal/portal/exception/`
**Chức năng:**

- Custom exception cho các lỗi 400 Bad Request
- Được throw khi:
  - Token không hợp lệ
  - Refresh token đã hết hạn
  - Validation failed

#### `UnauthorizedException.java`

**Vị trí:** `src/main/java/com/portal/portal/exception/`
**Chức năng:**

- Custom exception cho các lỗi 401 Unauthorized
- Được throw khi:
  - User chưa đăng nhập
  - Token không hợp lệ

---

### **10. Model & Repository**

#### `Admin.java` (Entity)

**Vị trí:** `src/main/java/com/portal/portal/models/persistence/`
**Chức năng:**

- Entity JPA đại diện cho bảng `admin` trong database
- Chứa: id, username, password (hashed), timestamps

#### `AdminRepository.java`

**Vị trí:** `src/main/java/com/portal/portal/repository/`
**Chức năng:**

- JPA Repository để truy vấn Admin
- Method: `findByUsername(String username)`

#### `AdminLoginRequest.java`

**Vị trí:** `src/main/java/com/portal/portal/models/request/`
**Chức năng:**

- DTO nhận dữ liệu từ client khi login
- Validation: `@NotBlank` cho username và password

#### `LogoutRequest.java`

**Vị trí:** `src/main/java/com/portal/portal/models/request/`
**Chức năng:**

- DTO nhận dữ liệu từ client khi logout
- Validation: `@NotBlank` cho refreshToken

#### `AuthResponse.java`

**Vị trí:** `src/main/java/com/portal/portal/models/response/`
**Chức năng:**

- DTO trả về cho client khi login thành công
- Format:
  ```json
  {
    "message": "Login success",
    "result": {
      "access_token": "...",
      "refresh_token": "..."
    }
  }
  ```

#### `ErrorResponse.java`

**Vị trí:** `src/main/java/com/portal/portal/models/response/`
**Chức năng:**

- DTO trả về khi có lỗi
- Format:
  ```json
  {
    "message": "Error message",
    "status": 400,
    "error": "Bad Request"
  }
  ```

---

## 🔗 SƠ ĐỒ LIÊN KẾT CÁC FILE

```
┌─────────────────────────────────────────────────────────────┐
│                    CLIENT REQUEST                            │
└──────────────────────┬──────────────────────────────────────┘
                       │
                       ▼
┌─────────────────────────────────────────────────────────────┐
│              SecurityConfig (SecurityFilterChain)            │
│  - Kiểm tra endpoint có cần auth không                      │
│  - Đăng ký JwtAuthenticationFilter                           │
└──────────────────────┬──────────────────────────────────────┘
                       │
                       ▼
┌─────────────────────────────────────────────────────────────┐
│            JwtAuthenticationFilter (Filter)                  │
│  - Trích xuất token từ header                                │
│  - Validate token (JwtService)                               │
│  - Kiểm tra blacklist (TokenBlacklistService)                │
│  - Load user (AdminUserDetailsService)                       │
│  - Set Authentication vào SecurityContext                    │
└──────────────────────┬──────────────────────────────────────┘
                       │
                       ▼
┌─────────────────────────────────────────────────────────────┐
│              AdminAuthController (Controller)                │
│  POST /api/auth/admin/login                                  │
│  POST /api/auth/admin/logout                                 │
└──────────────────────┬──────────────────────────────────────┘
                       │
                       ▼
┌─────────────────────────────────────────────────────────────┐
│              AdminAuthService (Service)                      │
│  - Xác thực user (AuthenticationManager)                     │
│  - Tạo JWT tokens (JwtService)                              │
│  - Lưu refresh token (RefreshTokenService)                   │
└──────────────────────┬──────────────────────────────────────┘
                       │
        ┌──────────────┴──────────────┐
        │                             │
        ▼                             ▼
┌──────────────────┐        ┌──────────────────┐
│ AuthenticationManager     │   JwtService      │
│  - authenticate()          │   - generateToken│
│    └─> AdminUserDetails   │   - generateRefreshToken│
│        Service             │   - parseToken   │
│        └─> AdminRepository │   - parseRefreshToken│
└──────────────────┘        └──────────────────┘
        │                             │
        └──────────────┬──────────────┘
                       │
        ┌──────────────┴──────────────┐
        │                             │
        ▼                             ▼
┌──────────────────┐        ┌──────────────────┐
│ TokenBlacklistService      │ RefreshTokenService│
│  - revoke()                │   - saveRefreshToken│
│  - isRevoked()             │   - deleteRefreshToken│
└──────────────────┘        └──────────────────┘
```

---

## 🔧 CÁCH SETUP TỪNG FILE

### **1. Dependencies (pom.xml)**

Cần có các dependency:

- `spring-boot-starter-security`
- `spring-boot-starter-data-redis`
- `jjwt-api`, `jjwt-impl`, `jjwt-jackson`
- `spring-boot-starter-data-jpa`
- `postgresql` driver

### **2. Configuration (application.properties)**

```properties
# JWT Configuration
app.jwt.secret=Namduong2003 (Access token secret - sẽ được hash SHA-256)
app.jwt.refresh-secret=Namduong0606 (Refresh token secret - khác với access token)
app.jwt.issuer=portal
app.jwt.expiration-seconds=3600 (Access token: 1 giờ)
app.jwt.refresh-expiration-seconds=86400 (Refresh token: 24 giờ)

# Redis Configuration
spring.data.redis.host=localhost
spring.data.redis.port=6379

# Database Configuration
spring.datasource.url=jdbc:postgresql://localhost:5432/portal
spring.datasource.username=postgres
spring.datasource.password=123
```

**Lưu ý:** Secret keys sẽ được hash bằng SHA-256 trong `JwtService` để đảm bảo đủ 256 bits cho JWT HMAC-SHA256.

### **3. Thứ tự khởi tạo Spring Beans:**

1. `SecurityConfig` được load đầu tiên
2. `JwtService` được inject vào `SecurityConfig`
3. `AdminUserDetailsService` được inject vào `SecurityConfig`
4. `JwtAuthenticationFilter` được đăng ký vào filter chain
5. `GlobalExceptionHandler` được đăng ký tự động
6. Các service khác được inject khi cần

---

## 🔐 LUỒNG XỬ LÝ CHI TIẾT

### **LOGIN FLOW:**

```
1. Client → POST /api/auth/admin/login
   Body: { username, password }

2. AdminAuthController.login()
   ↓
3. AdminAuthService.login()
   ↓
4. AuthenticationManager.authenticate()
   ├─> AdminUserDetailsService.loadUserByUsername(username)
   │   └─> AdminRepository.findByUsername(username)
   │       └─> Database: SELECT * FROM admin WHERE username = ?
   │
   └─> DaoAuthenticationProvider
       └─> PasswordEncoder.matches(password, hashedPassword)
           └─> BCrypt so sánh password

5. Nếu thành công:
   ↓
6. JwtService.generateToken(username, {role: "ADMIN"})
   └─> Tạo Access Token với:
       - subject: username
       - claims: {role: "ADMIN"}
       - jti: UUID (abc-123)
       - expiration: now + 3600s
       - signature: HS256(access_secret)
   ↓
7. JwtService.generateRefreshToken(username)
   └─> Tạo Refresh Token với:
       - subject: username
       - jti: UUID (xyz-789)
       - expiration: now + 86400s
       - signature: HS256(refresh_secret)
   ↓
8. RefreshTokenService.saveRefreshToken()
   └─> Redis: SET refresh_token:{token} "username" EX 86400
   ↓
9. Trả về AuthResponse {
     message: "Login success",
     result: {
       access_token: "...",
       refresh_token: "..."
     }
   }
```

### **REQUEST WITH JWT FLOW:**

```
1. Client → GET /api/admin/users
   Headers: { Authorization: "Bearer eyJhbGc..." }

2. JwtAuthenticationFilter.doFilterInternal()
   ├─> Trích xuất token từ header
   ├─> JwtService.parseToken(token)
   │   └─> Validate signature với access_secret, expiration
   │
   ├─> TokenBlacklistService.isRevoked(jti)
   │   └─> Redis: EXISTS blacklist:{jti}
   │
   ├─> AdminUserDetailsService.loadUserByUsername(username)
   │   └─> Database: SELECT * FROM admin WHERE username = ?
   │
   └─> SecurityContextHolder.setAuthentication(authToken)

3. SecurityConfig.authorizeHttpRequests()
   └─> Kiểm tra endpoint có cần auth không
       └─> Nếu cần và có auth → Cho phép
           Nếu cần nhưng không có auth → 401

4. Controller xử lý request
```

### **LOGOUT FLOW:**

```
1. Client → POST /api/auth/admin/logout
   Headers: { Authorization: "Bearer {access_token}" }
   Body: { "refreshToken": "{refresh_token}" }

2. AdminAuthController.logout()
   ↓
3. Revoke Access Token:
   ├─> JwtService.parseToken(accessToken)
   │   └─> Lấy access_jti và expiration
   │
   └─> TokenBlacklistService.revoke(access_jti, expiration)
       └─> Redis: SET blacklist:{access_jti} "revoked" EX {ttl}
   ↓
4. Revoke và Xóa Refresh Token:
   ├─> JwtService.parseRefreshToken(refreshToken)
   │   └─> Lấy refresh_jti và expiration
   │
   ├─> TokenBlacklistService.revoke(refresh_jti, expiration)
   │   └─> Redis: SET blacklist:{refresh_jti} "revoked" EX {ttl}
   │
   └─> RefreshTokenService.deleteRefreshToken(refreshToken)
       └─> Redis: DELETE refresh_token:{token}
   ↓
5. Trả về 204 No Content
   (hoặc 400 Bad Request nếu có lỗi)
```

---

## 📊 REDIS KEYS STRUCTURE

### **Sau Login:**

```
Redis:
├── refresh_token:{token_string} → "username" (TTL: 86400s = 24h)
└── (chưa có blacklist)
```

### **Sau Logout:**

```
Redis:
├── blacklist:{access_jti} → "revoked" (TTL: thời gian còn lại của access token)
├── blacklist:{refresh_jti} → "revoked" (TTL: thời gian còn lại của refresh token)
└── refresh_token:{token_string} → DELETED ✅
```

---

## ✅ CHECKLIST SETUP

- [ ] Thêm dependencies vào `pom.xml`
- [ ] Cấu hình `application.properties` (JWT secrets, Redis, Database)
- [ ] Tạo `Admin` entity với username và password
- [ ] Tạo `AdminRepository` với method `findByUsername()`
- [ ] Tạo `AdminUserDetailsService` implement `UserDetailsService`
- [ ] Tạo `JwtService` với methods generate/parse token (cả access và refresh)
- [ ] Tạo `TokenBlacklistService` với Redis
- [ ] Tạo `RefreshTokenService` với Redis
- [ ] Tạo `JwtAuthenticationFilter` extend `OncePerRequestFilter`
- [ ] Tạo `SecurityConfig` với `SecurityFilterChain`
- [ ] Tạo `AdminAuthService` với login logic (lưu refresh token)
- [ ] Tạo `AdminAuthController` với login/logout endpoints
- [ ] Tạo DTOs: `AdminLoginRequest`, `LogoutRequest`, `AuthResponse`, `ErrorResponse`
- [ ] Tạo custom exceptions: `BadRequestException`, `UnauthorizedException`
- [ ] Tạo `GlobalExceptionHandler` để xử lý exception
- [ ] Đảm bảo password được hash bằng BCrypt khi tạo user
- [ ] Test Redis connection
- [ ] Test login endpoint
- [ ] Test request với JWT token
- [ ] Test logout endpoint

---

## 🎯 TÓM TẮT

**Luồng chính:**

1. **Login**: Client gửi username/password → Xác thực → Tạo Access Token và Refresh Token → Lưu refresh token vào Redis → Trả về cả 2 tokens
2. **Request**: Client gửi request với Access Token → Filter validate → Set Authentication → Controller xử lý
3. **Logout**: Client gửi logout với cả 2 tokens → Revoke cả 2 tokens (blacklist) → Xóa refresh token khỏi Redis → Token không còn hợp lệ

**Các component chính:**

- **Controller**: Nhận HTTP request
- **Service**: Xử lý business logic
- **Filter**: Validate JWT cho mọi request
- **JWT Service**: Tạo và parse token (cả access và refresh với secret keys khác nhau)
- **UserDetailsService**: Load user từ database
- **SecurityConfig**: Cấu hình bảo mật
- **TokenBlacklistService**: Quản lý token đã revoke
- **RefreshTokenService**: Quản lý refresh token trong Redis
- **GlobalExceptionHandler**: Xử lý exception tập trung

**Điểm quan trọng:**

- JWT là stateless, không cần session
- Access Token và Refresh Token sử dụng **secret keys khác nhau** để tăng cường bảo mật
- Token được validate ở Filter trước khi vào Controller
- Token có thể bị revoke bằng blacklist (Redis)
- Refresh token được lưu trong Redis để quản lý và xóa khi logout
- Password phải được hash bằng BCrypt
- Secret keys được hash SHA-256 để đảm bảo đủ 256 bits
- Exception được xử lý tập trung với custom exceptions và GlobalExceptionHandler
