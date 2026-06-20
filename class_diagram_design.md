# SYSTEM DESIGN DOCUMENT: CLASS DIAGRAM

This document provides a professional, object-oriented design representation of your internal inventory system (IECMS WMS), focusing on the three demoed modules:
1. **Module 1 (User Management):** List Account, Active/Inactive Toggle, and System Audit Logs.
2. **Module 2 (Product Catalog):** Product CRUD Operations.
3. **Module 3 (SKU & Master Attributes):** SKU Variant Generation, Storage Zones, Colors, Sizes, and Categories.

---

## 1. ARCHITECTURAL OVERVIEW (MVC & 3-TIER LAYER)

The system adheres to a standard 3-Tier Layered Architecture combined with the MVC (Model-View-Controller) design pattern:

```mermaid
graph TD
    UI[Thymeleaf HTML Views + JS] <--> Controller[Controller Layer - Controllers & DTOs]
    Controller <--> Service[Service Layer - Business Logic]
    Service <--> Repo[Data Access Layer - Spring Data JPA Repositories]
    Repo <--> DB[(Database - PostgreSQL / MySQL)]
```

* **Presentation Layer (View):** Thymeleaf templates (`.html`) rendering static components and using AJAX Modals to query APIs.
* **Controller Layer:** Handlers (`@Controller` / `@RestController`) parsing HTTP requests and performing validation using DTOs (Data Transfer Objects).
* **Service Layer:** Transaction-bound business logic (`@Service` / `@Transactional`) executing validations, complex computations, and logs.
* **Repository Layer:** Spring Data JPA Repositories (`@Repository`) querying database records without writing SQL.
* **Domain Layer (Entities):** Normalized tables mapped to Java classes via Hibernate/JPA.

---

## 2. CLASS DIAGRAM (MERMAID SPECIFICATION)

Below is the Class Diagram representing the entities, repositories, services, and controllers for the three demoed sections.

```mermaid
classDiagram
    %% --- RELATIONSHIPS ---
    User "1" --> "1" Role : Has
    SystemLog "1" --> "1" User : PerformedBy
    SystemLog "1" --> "1" SystemAction : HasAction
    
    Product "1" --> "1" Category : BelongsTo
    Sku "1" --> "1" Product : ParentProduct
    Sku "1" --> "1" Size : SizeAttribute
    Sku "1" --> "1" Color : ColorAttribute
    Sku "1" --> "1" StorageZone : AssignedZone
    Size "1" --> "1" SizeType : HasType

    UserManagerController ..> UserService : Uses
    UserManagerController ..> SystemLogService : Uses
    UserFormController ..> UserService : Uses
    ManagerProductController ..> ProductService : Uses
    SkuController ..> SkuService : Uses

    UserService ..> UserRepository : Uses
    ProductService ..> ProductRepository : Uses
    SkuService ..> SkuRepository : Uses

    %% --- ENUM ---
    class SizeType {
        <<enumeration>>
        LETTER
        NUMBER
    }

    %% --- ENTITIES ---
    class User {
        -int id
        -String email
        -String passwordHash
        -String fullName
        -String phone
        -Role role
        -boolean isActive
        -boolean forcePasswordChange
        -LocalDateTime createdAt
    }

    class Role {
        -int id
        -String name
    }

    class SystemLog {
        -int id
        -User performedBy
        -SystemAction action
        -String targetUser
        -String detail
        -boolean isSuccess
        -LocalDateTime createdAt
    }

    class SystemAction {
        -int id
        -String name
    }

    class Product {
        -int id
        -String code
        -String name
        -Category category
        -String description
        -String imageUrl
        -boolean isActive
        -LocalDateTime createdAt
    }

    class Category {
        -int id
        -String name
    }

    class Sku {
        -int id
        -String code
        -Product product
        -Size size
        -Color color
        -int stockQuantity
        -int minimumThreshold
        -StorageZone storageZone
        -String imageUrl
        -boolean isActive
        -VelocityLabel velocityLabel
        -int version
        -LocalDateTime createdAt
    }

    class Color {
        -int id
        -String name
    }

    class Size {
        -int id
        -String name
        -SizeType type
    }

    class StorageZone {
        -int id
        -String name
        -String description
    }

    %% --- CONTROLLERS ---
    class UserManagerController {
        +userList(keyword, role, status, page, size) String
        +userDetail(id, model) String
        +toggleUserStatus(id, auth) String
        +updateUser(id, userDTO, result) String
    }

    class UserFormController {
        +showCreateForm(model) String
        +processCreateUser(userDTO, result) String
    }

    class ManagerProductController {
        +productsPage(query, status, page) String
        +toggleProductStatus(productId) String
        +showCreateForm(model) String
        +createProduct(form, result) String
        +showProductUpdate(id, model) String
        +updateProduct(id, productName, categoryId, description, imageFile) String
        +addCategory(name) ResponseEntity
    }

    class SkuController {
        +listSkus(query, zone, stockStatus, active, velocity, page) String
        +skuDetail(id, model) String
        +showAddSkuToProductForm(productId, model) String
        +createSkus(form, redirectAttrs) String
        +showSkuUpdate(id, model) String
        +updateSku(id, minimumThreshold, zoneCode, imageFile) String
    }

    %% --- SERVICES ---
    class UserService {
        +findFilteredUsers(keyword, role, isActive, page, size) Page~User~
        +createNewInternalAccount(userDTO) void
        +existsByEmail(email) boolean
        +save(user) void
    }

    class ProductService {
        +getProducts(query, isActive, page, size) Page~Product~
        +existsByName(name) boolean
        +saveProductWithSkus(product, skus) void
        +save(product) void
    }

    class SkuService {
        +findSkusFiltered(query, zone, stockStatus, active, velocity, pageable) Page~SkuListDTO~
        +getSkuDetail(id) SkuDetailDTO
        +saveAllSkus(skus) void
    }
