# 📚 HƯỚNG DẪN SỬ DỤNG SWAGGER/OPENAPI

## 🚀 Cài đặt và Khởi động

### 1. Cài đặt Dependencies

Dependency đã được thêm vào `pom.xml`:

```xml
<dependency>
    <groupId>org.springdoc</groupId>
    <artifactId>springdoc-openapi-starter-webmvc-ui</artifactId>
    <version>2.3.0</version>
</dependency>
```

**Lưu ý:** Nếu gặp lỗi import, hãy:

1. Reload Maven project
2. Hoặc chạy: `mvn clean install`
3. Hoặc trong IDE: Right-click project → Maven → Reload Project

### 2. Truy cập Swagger UI

Sau khi khởi động ứng dụng, truy cập:

- **Swagger UI:** http://localhost:8080/swagger-ui.html
- **OpenAPI JSON:** http://localhost:8080/v3/api-docs
- **OpenAPI YAML:** http://localhost:8080/v3/api-docs.yaml

## 📋 Các API đã được document

### 1. **Admin Authentication** (`/api/auth/admin`)

- `POST /api/auth/admin/login` - Đăng nhập admin
- `POST /api/auth/admin/logout` - Đăng xuất (cần JWT token)
- `POST /api/auth/admin/refresh` - Refresh token

### 2. **Restaurants** (`/api/restaurants`)

- `POST /api/restaurants` - Tạo nhà hàng
- `GET /api/restaurants` - Lấy danh sách (có phân trang)
- `GET /api/restaurants/{id}` - Lấy theo ID
- `PUT /api/restaurants/{id}` - Cập nhật
- `DELETE /api/restaurants/{id}` - Xóa (soft delete)

### 3. **Ingredients** (`/api/ingredients`)

- `POST /api/ingredients` - Tạo nguyên liệu
- `GET /api/ingredients` - Lấy danh sách (có phân trang)
- `GET /api/ingredients/{id}` - Lấy theo ID
- `PUT /api/ingredients/{id}` - Cập nhật
- `DELETE /api/ingredients/{id}` - Xóa (soft delete)

### 4. **Users** (`/api/users`)

- `POST /api/users` - Tạo user
- `GET /api/users` - Lấy danh sách (có phân trang)
- `GET /api/users/restaurant/{restaurantId}` - Lấy users theo restaurant
- `GET /api/users/{id}` - Lấy theo ID
- `PUT /api/users/{id}` - Cập nhật
- `DELETE /api/users/{id}` - Xóa (soft delete)

## 🔐 Sử dụng JWT Authentication trong Swagger

### Bước 1: Đăng nhập để lấy token

1. Mở Swagger UI: http://localhost:8080/swagger-ui.html
2. Tìm endpoint `POST /api/auth/admin/login`
3. Click "Try it out"
4. Nhập username và password:
   ```json
   {
     "username": "admin",
     "password": "password"
   }
   ```
5. Click "Execute"
6. Copy `accessToken` từ response

### Bước 2: Authorize trong Swagger

1. Click nút **"Authorize"** ở góc trên bên phải Swagger UI
2. Trong popup, tìm **"Bearer Authentication"**
3. Nhập token (chỉ cần token, không cần "Bearer "):
   ```
   eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...
   ```
4. Click **"Authorize"**
5. Click **"Close"**

### Bước 3: Test các API cần authentication

Bây giờ bạn có thể test tất cả các API cần authentication. Swagger sẽ tự động thêm header:

```
Authorization: Bearer <your-token>
```

## 🎯 Tính năng Swagger

### ✅ Đã cấu hình:

1. **SwaggerConfig** - Cấu hình OpenAPI với:

   - Title: "Portal API Documentation"
   - Version: "1.0.0"
   - JWT Bearer Authentication scheme
   - Contact và License info

2. **SecurityConfig** - Cho phép truy cập:

   - `/swagger-ui/**`
   - `/v3/api-docs/**`
   - `/swagger-ui.html`

3. **Annotations trên Controllers:**
   - `@Tag` - Nhóm các API
   - `@Operation` - Mô tả từng endpoint
   - `@ApiResponses` - Mô tả các response codes
   - `@Parameter` - Mô tả parameters
   - `@SecurityRequirement` - Yêu cầu JWT token

## 📝 Ví dụ sử dụng

### Test tạo Restaurant:

1. Authorize với JWT token (như hướng dẫn trên)
2. Tìm `POST /api/restaurants`
3. Click "Try it out"
4. Nhập request body:
   ```json
   {
     "code": "REST001",
     "name": "Nhà hàng ABC",
     "address": "123 Đường XYZ"
   }
   ```
5. Click "Execute"
6. Xem response

### Test lấy danh sách với phân trang:

1. Tìm `GET /api/restaurants`
2. Click "Try it out"
3. Nhập parameters:
   - `page`: 0
   - `size`: 10
4. Click "Execute"
5. Xem response với pagination info

## 🔧 Troubleshooting

### Lỗi: "Cannot resolve io.swagger"

**Giải pháp:**

1. Reload Maven project
2. Chạy: `mvn clean install`
3. Đảm bảo internet connection để download dependency

### Lỗi: 401 Unauthorized khi test API

**Giải pháp:**

1. Đảm bảo đã login và lấy token
2. Đảm bảo đã authorize trong Swagger UI
3. Kiểm tra token chưa hết hạn

### Swagger UI không load

**Giải pháp:**

1. Kiểm tra server đã chạy: http://localhost:8080
2. Kiểm tra SecurityConfig đã cho phép `/swagger-ui/**`
3. Thử truy cập: http://localhost:8080/swagger-ui/index.html

## 📚 Tài liệu thêm

- SpringDoc OpenAPI: https://springdoc.org/
- OpenAPI Specification: https://swagger.io/specification/

---

**Lưu ý:** Tất cả API (trừ login/refresh) đều yêu cầu JWT token. Hãy đảm bảo authorize trước khi test!
