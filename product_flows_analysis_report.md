# VERIFICATION & ALIGNMENT REPORT: PRODUCT & SKU FLOWS

This report evaluates sections **3.3.2**, **3.3.3**, and **3.3.4** of the Product Management functional requirements, as well as sections **3.4.3** and **3.4.4** of the SKU Management requirements, against the active Spring Boot controller logic (`ManagerProductController.java`, `SkuController.java`) and Thymeleaf/JS views.

---

## I. SUMMARY OF IDENTIFIED DISCREPANCIES

### 1. Section 3.3.2: Create Product + SKU Variants Page
* **Product Code Field in Step 1:** The draft lists a read-only field `Product code` displaying the expected code. In the actual code, there is **no** text input field for the Product Code in Step 1. Instead, the backend passes `nextProductCode` to the page context, which the frontend JS dynamically reads to automatically suffix and generate the SKU Codes (e.g., `PROD001-SKU001`) in Step 2.
* **Confirm Button Text:** The draft lists the button as `"Confirm&Create Sku"`. The actual button is labeled **`"Xác nhận & Thiết lập biến thể"`** in Vietnamese.
* **SKU Code Editable Status:** The draft states that the SKU Code in the variant table is *"Editable"*. In the code, this input is explicitly marked **`readonly`** and auto-generated as `{ProductCode}-SKU001`, `{ProductCode}-SKU002`, etc. It **cannot be edited** directly by the user to ensure sequence integrity.
* **SKU Image Obligation:** The draft describes `SKU Img` as *"Upload separate files for each SKU"*. In the code, this field has a strict HTML5 `required` attribute and is validated in the controller backend (returns binding errors if empty). It is **mandatory/obligatory**, not optional.
* **Save & Cancel Button Labels:** 
  * Save is labeled **`"Lưu danh sách SKU"`** (in Vietnamese) instead of `"Save Sku variants"`.
  * Cancel is labeled **`"Hủy bỏ"`** and redirects to `/manager/skus` (returns to SKU list, not SKU details since the product doesn't exist yet).

### 2. Section 3.3.3: Product Detail Page
* **Placeholder Image:** The draft specifies a "Placeholder icon if no image is available". The actual implementation displays the text and icon **`"Chưa có ảnh"`** (`<span class="text-muted d-block mb-2"><i class="bi bi-image"></i> Chưa có ảnh</span>`).
* **Status Badge:** The draft lists `"On Sale" / "Closed"`. The actual badges are displayed in Vietnamese as **`"Đang kinh doanh"`** (On Sale / Active) or **`"Ngừng kinh doanh"`** (Suspended / Inactive).
* **Return Action:** The draft lists a return action redirecting to the list. The actual button is labeled **`"Quay lại danh sách"`** (redirects to `/manager/products`).
* **Clean Detail Layout (No SKUs or Edit Button):** The actual code of `manager_product_detail.html` matches the user's correct observation: there is **no** SKU list or edit button directly on the details page (editing must be accessed via the main product list or direct URL mapping `/manager/products/{id}/update`).

### 3. Section 3.3.4: Edit Product Page
* **Category and Description Editable Status:** The draft table incorrectly marks `Category` and `Product Description` as *"Read-only"* under the `Field` column while describing them as editable in the details column. In the code, these fields are fully **editable** inputs (searchable dropdown for Category and textarea for Description).
* **Save & Cancel Buttons:** 
  * Save button is labeled **`"Lưu thay đổi"`** (Save Changes) and redirects to `/manager/products/{id}/detail` upon successful validation.
  * Return/Cancel button is labeled **`"Hủy bỏ"`** and redirects to `/manager/products/{id}/detail` without saving.

### 4. Section 3.4.3: Add SKU to Product Page
* **Product Selection Flow:** The draft specifies selecting a product from a simple dropdown. In reality, the system uses a `.searchable-select-wrapper` component. If a `productId` is pre-selected (via URL query param), the product select input is **disabled** and displays the selected product's information (Category, Description, Image thumbnail). If not pre-selected, selecting a product redirects the page to `/manager/skus/add?productId={id}` to fetch its existing SKUs.
* **Row Addition/Deletion:** The draft describes manual buttons: *"Add row"* (add blank row) and *"Delete row"*. In reality, new SKU rows are **automatically generated** as Color × Size combinations by selecting tags (Colors) and checkboxes (Sizes) in Step 2. Users **cannot add empty rows manually**. They can, however, delete generated rows using the trash icon.
* **SKU Code Editable Status:** The draft marks the SKU Code as *"SKU Code (manual)"*. In reality, the SKU Code input is **read-only** (`readonly` in HTML) and auto-generated based on the parent product code and a sequential index (e.g. `PROD001-SKU003` if 2 SKUs already exist).
* **Missing & Replaced Columns:** 
  * The draft has a *"Shelf life"* column. In reality, there is **no** shelf life tracking. It is replaced by **`Kệ kho`** (Storage Zone / Shelf dropdown select).
  * The draft does not state that `Image` is required. In reality, the SKU image upload input is **obligatory/required**.
* **Save Action:** The draft states the save action submits to `/manager/skus/create` and redirects to the SKU list. The button is labeled **`"Lưu danh sách SKU"`** and redirects to `/manager/skus` upon success.
* **Cancel Action:** Labeled **`"Hủy bỏ"`** (redirects to SKU List `/manager/skus`).

### 5. Section 3.4.4: Edit SKU Page
* **Left Column Field Alignments:** 
  * The draft lists `Name` and `Product Code` separately. In reality, the read-only section shows **`Sản phẩm`** (combining Product Name + Product Code in one row, e.g. `Tên SP (PROD001)`) and displays **`Kích cỡ`** (Size) as a read-only field (which is missing in the draft).
  * `Status` shows badge **`"Đang hoạt động"`** / **`"Tạm khóa"`** in Vietnamese.
* **Editable Fields (Optional Image):** The draft marks `Image Variant` upload file as *"Required"*. In the code, image file upload is **optional** during SKU editing. If no new file is uploaded, the existing Cloudinary image is preserved.
* **Save Action & Redirects:** The draft states the save action POSTs to `/manager/skus/create` and redirects to the SKU list. In reality, it POSTs to `/manager/skus/{id}/update` (GET/POST) and redirects to the **SKU Detail page** `/manager/skus/{id}` (NOT the list).
* **Cancel Action & Redirects:** Labeled **`"Hủy bỏ"`** and redirects to the **SKU Detail page** `/manager/skus/{id}` (NOT the list).

---

## II. CORRECTED FUNCTIONAL REQUIREMENTS TEMPLATES

### 3.3.2 Create Product + SKU Variants Page
* **Corresponds to flowchart:** Dashboard Manager → Product list → Create Product
* **URL Path:** `/manager/products/create` (GET/POST)

#### Step 1: Product Information
| Field | Description |
| :--- | :--- |
| **Product Name** | Obligatory. Unique. Verified real-time via AJAX API `/manager/products/check-name`. If duplicate is found, displays inline validation message and blocks step progression. |
| **Category** | Required. Searchable dropdown select. Includes a **"Thêm mới"** button to quickly create a new Category via an AJAX Modal (`#addCategoryModal`). |
| **Description** | Optional. Textarea input for detailed product description. |
| **Product Img** | Required. File upload. Formats: JPG, PNG, WEBP. Max size: 5MB. Uploaded to Cloudinary on form submission. |
| **“Xác nhận & Thiết lập biến thể”** *(Button)* | Validates Step 1 information and checks name uniqueness via AJAX. Upon success, reveals Step 2 attribute configuration container and scrolls down. |

#### Step 2: Create SKU Variants
| Field | Description |
| :--- | :--- |
| **Select Color** | Searchable input with autocomplete list. Includes a **"Thêm mới"** button via AJAX Modal (`#addColorModal`). Selected colors are rendered as tags below, and can be removed individually. |
| **Select Size** | Displays size options categorized into: Letter Sizes (S, M, L...) and Number Sizes (28, 29, 30...). Each category has a toggle switch to show/hide. Includes a **"Thêm mới"** button via AJAX Modal (`#addSizeModal`). |
| **Storage zone default** | Searchable dropdown to choose default zone. Includes a **"Thêm mới"** button via AJAX Modal (`#addZoneModal`). |
| **Minimum inventory** | Integer input for safety stock threshold. Default: `10`. |
| **Status** | Toggle switch. Default: Checked (**Đang hoạt động**). Unchecked shows **Tạm khóa**. |

#### SKU Variation Table (Auto-generated Matrix)
Automatically generates Color × Size combinations based on selections.
| Field | Description |
| :--- | :--- |
| **Variants** | Color × Size combination tag (read-only, auto-generated, e.g. `Đen / M`). |
| **SKU Code** | Auto-generated read-only input in format: `{ProductCode}-SKU{001, 002...}` (e.g. `PROD001-SKU001`). **Non-editable**. |
| **Storage Zone** | Searchable select input per SKU. Pre-filled with the default zone from Step 2. Editable. |
| **SKU Img** | Required. Individual image upload input for each SKU variant. |
| **Minimum inventory** | Integer input. Pre-filled with default minimum threshold from Step 2. Editable. |
| **Delete** *(Icon)* | Deletes the specific SKU variant row from the generation list. |

#### Action Buttons
| Button | Action |
| :--- | :--- |
| **Lưu danh sách SKU** *(Save SKU list)* | Submits the form (`POST`). Validates fields and saves both Product and generated SKUs in a single transaction. Uploads images to Cloudinary, then redirects to Product List `/manager/products` with success toast. |
| **Hủy bỏ** *(Cancel)* | Discards all inputs and redirects to Product List `/manager/products`. |

---

### 3.3.3 Product Detail Page
* **Corresponds to flowchart:** Dashboard Manager → Product list → Product detail
* **URL Path:** `/manager/products/{id}/detail` (GET)

| Field | Description |
| :--- | :--- |
| **Featured Image** | Displays the main product image retrieved from Cloudinary. Displays a default `"Chưa có ảnh"` text and icon badge if no image was uploaded. |
| **Product Code** | Read-only. Displays unique code (e.g., `PROD001`). |
| **Product Name** | Read-only. Displays product name. |
| **Category** | Read-only. Displays category name or `"Chưa phân loại danh mục"` if unassigned. |
| **Status Badge** | Read-only. Green badge displays **`"Đang kinh doanh"`** (Active) / Red badge displays **`"Ngừng kinh doanh"`** (Inactive). |
| **Date Created** | Read-only. Format: `dd/MM/yyyy HH:mm` (e.g., `19/06/2026 14:30`). |
| **Product Description** | Read-only. Renders text with formatted newlines (`white-space: pre-line`). Displays `"Không có mô tả chi tiết."` if blank. |

#### Action Buttons
| Button | Action |
| :--- | :--- |
| **Quay lại danh sách** *(Return to list)* | Redirects to Product List `/manager/products`. |

---

### 3.3.4 Edit Product Page
* **Corresponds to flowchart:** Dashboard Manager → Product list → Edit Product
* **URL Path:** `/manager/products/{id}/update` (GET/POST)

| Field | Description |
| :--- | :--- |
| **Current Image** | Displays the existing product image thumbnail. Displays `"Chưa có ảnh"` if no image currently exists. |
| **Replace Image** | Optional. File upload for a new product image (JPG, PNG, WEBP). If empty, the existing image is preserved. |
| **Product Name** | Editable. Required. Must be unique (checked in backend excluding current product ID). |
| **Product Description** | Editable. Textarea input for updating the description. |
| **Category** | Editable. Searchable dropdown select input showing categories ordered alphabetically. |

#### Action Buttons
| Button | Action |
| :--- | :--- |
| **Lưu thay đổi** *(Save changes)* | Submits form (`POST`). Validates name uniqueness and fields. Saves modifications, uploads image (if selected), and redirects back to Product Detail page `/manager/products/{id}/detail` with a success toast. |
| **Hủy bỏ** *(Cancel)* | Discards changes and redirects back to Product Detail page `/manager/products/{id}/detail`. |

---

### 3.4.3 Add SKU to Product Page
* **Corresponds to flowchart:** Dashboard Manager → SKU list → Add SKU
* **URL Path:** `/manager/skus/add` or `/manager/skus/add?productId={id}` (GET) | `/manager/skus/create` (POST)

#### Left column — Product Specification:
| Field | Description |
| :--- | :--- |
| **Select product** | Searchable select input component. If a product is already selected (via query param), input is disabled and displays Category, Description, and Image. If no product is pre-selected, selecting one dynamically redirects to `/manager/skus/add?productId={id}` to load its details and existing variants. |
| **List of existing SKUs** | Displays read-only rows for already saved SKUs of this product, showing SKU Code, storage shelf, image, and minimum threshold. Delete buttons for these rows are disabled. |

#### Right column — Attribute Configuration (Auto-generated SKU Matrix):
Generates SKU variants automatically based on color & size tags selected in Step 2:
| Field | Description |
| :--- | :--- |
| **Variants** | Color × Size combination badge (read-only, auto, e.g. `Đen / M`). |
| **SKU Code** | Auto-generated input in format: `{ProductCode}-SKU{indexStr}` (e.g. `PROD001-SKU003` sequential based on existing SKU count). **Read-only** and non-editable. |
| **Storage Zone** | Searchable select dropdown for shelf location. Pre-filled from default shelf value. Editable. |
| **SKU Img** | Required. Individual image file upload input for the variant. |
| **Minimum inventory** | Integer input. Pre-filled from default safety stock value. Editable. |
| **Delete** *(Icon)* | Deletes the generated variant row from the list. |

#### Action Buttons
| Button | Action |
| :--- | :--- |
| **Lưu danh sách SKU** *(Save SKU list)* | Submits the form (`POST` to `/manager/skus/create`). Validates that at least 1 new SKU is present, checks for duplicate codes, uploads images to Cloudinary, and redirects to SKU List `/manager/skus` with success toast. |
| **Hủy bỏ** *(Cancel)* | Discards all changes and redirects to SKU List `/manager/skus`. |

---

### 3.4.4 Edit SKU Page
* **Corresponds to flowchart:** Dashboard Manager → SKU list → Edit SKU
* **URL Path:** `/manager/skus/{id}/update` (GET/POST)

#### Left column — Read-only attributes:
| Field | Description |
| :--- | :--- |
| **Mã SKU** *(SKU Code)* | Read-only text display of SKU code. |
| **Sản phẩm** *(Product)* | Read-only text display showing Product Name and Product Code: `{ProductName} ({ProductCode})`. |
| **Màu sắc** *(Color)* | Read-only text display of SKU color. |
| **Kích cỡ** *(Size)* | Read-only text display of SKU size. |
| **Tồn kho hiện tại** *(Current Stock)* | Read-only text display of current physical stock level. |
| **Trạng thái** *(Status)* | Read-only. Green badge displays **`"Đang hoạt động"`** (Active) / Grey badge displays **`"Tạm khóa"`** (Locked). |

#### Right column — Editable attributes:
| Field | Description |
| :--- | :--- |
| **Image Variant** | Displays the current image. Optional file upload input (JPG, PNG, WEBP, Max 5MB) to replace the image. If empty, the existing image remains unchanged. |
| **Kệ kho** *(Storage zone)* | Searchable select dropdown to change storage zone. Required. |
| **Ngưỡng tồn kho tối thiểu** *(Min threshold)* | Integer number input (Min `0`). Required. |

#### Action Buttons
| Button | Action |
| :--- | :--- |
| **Lưu thay đổi** *(Save changes)* | Submits form (`POST` to `/manager/skus/{id}/update`). Saves modifications, uploads image to Cloudinary (if changed), and redirects to the **SKU Detail page** `/manager/skus/{id}` with success toast. |
| **Hủy bỏ** *(Cancel)* | Discards modifications and redirects back to the **SKU Detail page** `/manager/skus/{id}`. |
