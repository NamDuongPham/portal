# 🍽️ LUỒNG CRUD NHÀ HÀNG (RESTAURANT)

## 📋 TỔNG QUAN

API CRUD nhà hàng với các tính năng:

- ✅ Phân trang (Pagination) cho danh sách
- ✅ Xác thực JWT (bắt buộc đăng nhập)
- ✅ Soft Delete (xóa mềm)
- ✅ Validation dữ liệu đầu vào
- ✅ Kiểm tra code trùng lặp

---

## 🔐 BƯỚC 1: XÁC THỰC (AUTHENTICATION)

**Trước khi sử dụng CRUD, cần đăng nhập để lấy JWT token:**

### 1.1. Đăng nhập

```http
POST /api/auth/admin/login
Content-Type: application/json

{
  "username": "admin",
  "password": "password123"
}
```

**Response:**

```json
{
  "message": "Login successful",
  "accessToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "refreshToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."
}
```

### 1.2. Sử dụng Token

Tất cả các request CRUD cần gửi token trong header:

```http
Authorization: Bearer <accessToken>
```

---

## 📝 LUỒNG CRUD CHI TIẾT

### **1. CREATE - Tạo nhà hàng mới**

#### Request:

```http
POST /api/restaurants
Authorization: Bearer <accessToken>
Content-Type: application/json

{
  "code": "REST001",
  "name": "Nhà hàng ABC",
  "address": "123 Đường XYZ, Quận 1, TP.HCM"
}
```

#### Luồng xử lý:

```
1. Client → POST /api/restaurants
   ↓
2. RestaurantController.create()
   ↓
3. @Valid validation (code, name bắt buộc)
   ↓
4. RestaurantService.create()
   ├─> Kiểm tra code đã tồn tại?
   │   └─> RestaurantRepository.existsByCode(code)
   │       └─> Database: SELECT EXISTS(...)
   │
   ├─> Nếu code trùng → BadRequestException
   │
   └─> Nếu OK:
       ├─> Tạo Restaurant entity mới
       ├─> Set code, name, address
       ├─> RestaurantRepository.save()
       │   └─> Database: INSERT INTO restaurants (...)
       │   └─> Hibernate tự động set created_at, updated_at
       │
       └─> mapToResponse() → RestaurantResponse
           └─> Return 201 CREATED
```

#### Response (201 Created):

```json
{
  "id": 1,
  "code": "REST001",
  "name": "Nhà hàng ABC",
  "address": "123 Đường XYZ, Quận 1, TP.HCM",
  "createdAt": "2024-01-15T10:30:00+07:00",
  "updatedAt": "2024-01-15T10:30:00+07:00",
  "deletedAt": null
}
```

#### Lỗi có thể xảy ra:

- **400 Bad Request**: Code đã tồn tại
- **400 Bad Request**: Validation failed (code/name rỗng)
- **401 Unauthorized**: Thiếu hoặc token không hợp lệ

---

### **2. READ - Lấy danh sách nhà hàng (CÓ PHÂN TRANG)**

#### Request:

```http
GET /api/restaurants?page=0&size=10
Authorization: Bearer <accessToken>
```

**Query Parameters:**

- `page` (default: 0) - Số trang (bắt đầu từ 0)
- `size` (default: 10) - Số lượng mỗi trang

#### Luồng xử lý:

```
1. Client → GET /api/restaurants?page=0&size=10
   ↓
2. RestaurantController.getAll(page, size)
   ↓
3. RestaurantService.getAll(page, size)
   ├─> Tạo Pageable: PageRequest.of(page, size)
   │
   ├─> RestaurantRepository.findByDeletedAtIsNull(pageable)
   │   └─> Database: SELECT * FROM restaurants
   │       WHERE deleted_at IS NULL
   │       LIMIT size OFFSET page*size
   │
   ├─> Đếm tổng số: SELECT COUNT(*) FROM restaurants
   │   WHERE deleted_at IS NULL
   │
   └─> Map từ Restaurant → RestaurantResponse
       └─> Tạo PageResponse với metadata
           └─> Return 200 OK
```

#### Response (200 OK):

```json
{
  "content": [
    {
      "id": 1,
      "code": "REST001",
      "name": "Nhà hàng ABC",
      "address": "123 Đường XYZ",
      "createdAt": "2024-01-15T10:30:00+07:00",
      "updatedAt": "2024-01-15T10:30:00+07:00",
      "deletedAt": null
    },
    {
      "id": 2,
      "code": "REST002",
      "name": "Nhà hàng DEF",
      "address": "456 Đường ABC",
      "createdAt": "2024-01-15T11:00:00+07:00",
      "updatedAt": "2024-01-15T11:00:00+07:00",
      "deletedAt": null
    }
  ],
  "page": 0,
  "size": 10,
  "totalElements": 25,
  "totalPages": 3,
  "first": true,
  "last": false
}
```

**Lưu ý:** Chỉ trả về các nhà hàng chưa bị xóa (deleted_at IS NULL)

---

### **3. READ - Lấy nhà hàng theo ID**

#### Request:

```http
GET /api/restaurants/1
Authorization: Bearer <accessToken>
```

#### Luồng xử lý:

```
1. Client → GET /api/restaurants/1
   ↓
2. RestaurantController.getById(id)
   ↓
3. RestaurantService.getById(id)
   ├─> RestaurantRepository.findByIdAndDeletedAtIsNull(id)
   │   └─> Database: SELECT * FROM restaurants
   │       WHERE id = ? AND deleted_at IS NULL
   │
   ├─> Nếu không tìm thấy → BadRequestException
   │   "Restaurant with id '1' not found"
   │
   └─> Nếu tìm thấy:
       └─> mapToResponse() → RestaurantResponse
           └─> Return 200 OK
```

#### Response (200 OK):

```json
{
  "id": 1,
  "code": "REST001",
  "name": "Nhà hàng ABC",
  "address": "123 Đường XYZ, Quận 1, TP.HCM",
  "createdAt": "2024-01-15T10:30:00+07:00",
  "updatedAt": "2024-01-15T10:30:00+07:00",
  "deletedAt": null
}
```

#### Lỗi có thể xảy ra:

- **400 Bad Request**: Không tìm thấy nhà hàng với ID đó
- **401 Unauthorized**: Thiếu hoặc token không hợp lệ

---

### **4. UPDATE - Cập nhật nhà hàng**

#### Request:

```http
PUT /api/restaurants/1
Authorization: Bearer <accessToken>
Content-Type: application/json

{
  "code": "REST001_UPDATED",
  "name": "Nhà hàng ABC (Updated)",
  "address": "789 Đường Mới, Quận 2, TP.HCM"
}
```

#### Luồng xử lý:

```
1. Client → PUT /api/restaurants/1
   ↓
2. RestaurantController.update(id, request)
   ↓
3. @Valid validation (code, name bắt buộc)
   ↓
4. RestaurantService.update(id, request)
   ├─> RestaurantRepository.findByIdAndDeletedAtIsNull(id)
   │   └─> Database: SELECT * FROM restaurants
   │       WHERE id = ? AND deleted_at IS NULL
   │
   ├─> Nếu không tìm thấy → BadRequestException
   │
   ├─> Kiểm tra code trùng với nhà hàng khác?
   │   └─> RestaurantRepository.existsByCodeAndIdNot(code, id)
   │       └─> Database: SELECT EXISTS(...)
   │           WHERE code = ? AND id != ?
   │
   ├─> Nếu code trùng → BadRequestException
   │
   └─> Nếu OK:
       ├─> Cập nhật code, name, address
       ├─> RestaurantRepository.save()
       │   └─> Database: UPDATE restaurants SET ...
       │   └─> Hibernate tự động set updated_at
       │
       └─> mapToResponse() → RestaurantResponse
           └─> Return 200 OK
```

#### Response (200 OK):

```json
{
  "id": 1,
  "code": "REST001_UPDATED",
  "name": "Nhà hàng ABC (Updated)",
  "address": "789 Đường Mới, Quận 2, TP.HCM",
  "createdAt": "2024-01-15T10:30:00+07:00",
  "updatedAt": "2024-01-15T14:20:00+07:00",
  "deletedAt": null
}
```

#### Lỗi có thể xảy ra:

- **400 Bad Request**: Không tìm thấy nhà hàng
- **400 Bad Request**: Code đã tồn tại ở nhà hàng khác
- **400 Bad Request**: Validation failed
- **401 Unauthorized**: Thiếu hoặc token không hợp lệ

---

### **5. DELETE - Xóa nhà hàng (SOFT DELETE)**

#### Request:

```http
DELETE /api/restaurants/1
Authorization: Bearer <accessToken>
```

#### Luồng xử lý:

```
1. Client → DELETE /api/restaurants/1
   ↓
2. RestaurantController.delete(id)
   ↓
3. RestaurantService.delete(id)
   ├─> RestaurantRepository.findByIdAndDeletedAtIsNull(id)
   │   └─> Database: SELECT * FROM restaurants
   │       WHERE id = ? AND deleted_at IS NULL
   │
   ├─> Nếu không tìm thấy → BadRequestException
   │
   └─> Nếu tìm thấy:
       ├─> Set deleted_at = OffsetDateTime.now()
       ├─> RestaurantRepository.save()
       │   └─> Database: UPDATE restaurants
       │       SET deleted_at = NOW()
       │       WHERE id = ?
       │   └─> Hibernate tự động set updated_at
       │
       └─> Return 204 NO CONTENT
```

#### Response (204 No Content):

```
(No body)
```

**Lưu ý:**

- Đây là **Soft Delete** - dữ liệu không bị xóa khỏi database
- Chỉ set `deleted_at = NOW()`
- Các query GET sẽ không trả về nhà hàng đã bị xóa
- Có thể khôi phục bằng cách set `deleted_at = NULL`

#### Lỗi có thể xảy ra:

- **400 Bad Request**: Không tìm thấy nhà hàng
- **401 Unauthorized**: Thiếu hoặc token không hợp lệ

---

## 🔒 BẢO MẬT

### SecurityConfig

Tất cả endpoint `/api/restaurants/**` **KHÔNG** nằm trong `PUBLIC_ENDPOINTS`, nên:

- ✅ **Yêu cầu authentication bắt buộc**
- ✅ JWT token phải hợp lệ
- ✅ Token phải chưa hết hạn
- ✅ Token không được nằm trong blacklist

### JwtAuthenticationFilter

Mỗi request sẽ được filter kiểm tra:

1. Extract token từ header `Authorization: Bearer <token>`
2. Validate token (signature, expiration)
3. Set authentication vào SecurityContext
4. Cho phép request tiếp tục nếu hợp lệ

---

## 📊 CẤU TRÚC DỮ LIỆU

### Restaurant Entity

```java
- id: Long (Auto-generated)
- code: String (Unique, Required, Max 50 chars)
- name: String (Required, Max 255 chars)
- address: String (Optional, Max 500 chars)
- createdAt: OffsetDateTime (Auto-set)
- updatedAt: OffsetDateTime (Auto-update)
- deletedAt: OffsetDateTime (Null = chưa xóa)
```

### Database Table: `restaurants`

```sql
CREATE TABLE restaurants (
    id BIGSERIAL PRIMARY KEY,
    code VARCHAR(50) UNIQUE NOT NULL,
    name VARCHAR(255) NOT NULL,
    address VARCHAR(500),
    created_at TIMESTAMP WITH TIME ZONE,
    updated_at TIMESTAMP WITH TIME ZONE,
    deleted_at TIMESTAMP WITH TIME ZONE
);
```

---

## 🧪 VÍ DỤ SỬ DỤNG

### 1. Tạo nhà hàng

```bash
curl -X POST http://localhost:8080/api/restaurants \
  -H "Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..." \
  -H "Content-Type: application/json" \
  -d '{
    "code": "REST001",
    "name": "Nhà hàng ABC",
    "address": "123 Đường XYZ"
  }'
```

### 2. Lấy danh sách (trang 0, 10 items)

```bash
curl -X GET "http://localhost:8080/api/restaurants?page=0&size=10" \
  -H "Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."
```

### 3. Lấy nhà hàng theo ID

```bash
curl -X GET http://localhost:8080/api/restaurants/1 \
  -H "Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."
```

### 4. Cập nhật nhà hàng

```bash
curl -X PUT http://localhost:8080/api/restaurants/1 \
  -H "Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..." \
  -H "Content-Type: application/json" \
  -d '{
    "code": "REST001_UPDATED",
    "name": "Nhà hàng ABC (Updated)",
    "address": "789 Đường Mới"
  }'
```

### 5. Xóa nhà hàng

```bash
curl -X DELETE http://localhost:8080/api/restaurants/1 \
  -H "Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."
```

---

## ✅ TÓM TẮT

| Endpoint                | Method | Mô tả         | Phân trang | Auth |
| ----------------------- | ------ | ------------- | ---------- | ---- |
| `/api/restaurants`      | POST   | Tạo nhà hàng  | ❌         | ✅   |
| `/api/restaurants`      | GET    | Lấy danh sách | ✅         | ✅   |
| `/api/restaurants/{id}` | GET    | Lấy theo ID   | ❌         | ✅   |
| `/api/restaurants/{id}` | PUT    | Cập nhật      | ❌         | ✅   |
| `/api/restaurants/{id}` | DELETE | Xóa (soft)    | ❌         | ✅   |

**Tất cả endpoint đều yêu cầu JWT token hợp lệ!**
