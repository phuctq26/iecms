/* =============================================================
   IECMS WMS — Manager Inventory Check Create Script (manager-check-create.js)
   ============================================================= */

document.addEventListener("DOMContentLoaded", function () {
    // 1. Initialize Custom Searchable Autocomplete Dropdowns (No separate button triggers)
    initSearchableDropdown("skuDropdownContainer", "skuSearchInput", "skuOptionsList", "skuHiddenInput", onSkuSelected);
    initSearchableDropdown("staffDropdownContainer", "staffSearchInput", "staffOptionsList", "staffHiddenInput");

    const systemQtyInput = document.getElementById("systemQty");
    const storageZoneInput = document.getElementById("storageZone");

    /**
     * Callback helper for when a Sku is selected to fetch system quantity
     * @param {string} skuId 
     */
    function onSkuSelected(skuId) {
        if (!systemQtyInput) return;

        if (!skuId) {
            systemQtyInput.value = "";
            if (storageZoneInput) storageZoneInput.value = "";
            return;
        }

        systemQtyInput.value = "Đang tải...";
        if (storageZoneInput) storageZoneInput.value = "Đang tải...";

        // Fetch System Qty via AJAX
        fetch(`/manager/inventorycheck/get-system-qty?skuId=${skuId}`)
            .then(response => {
                if (!response.ok) {
                    throw new Error("Không thể tải thông tin tồn kho hệ thống");
                }
                return response.json();
            })
            .then(data => {
                systemQtyInput.value = data.systemQty !== undefined ? data.systemQty : 0;
                if (storageZoneInput) {
                    storageZoneInput.value = data.storageZoneName !== undefined ? data.storageZoneName : "Chưa gắn kệ";
                }
            })
            .catch(error => {
                console.error("Lỗi khi lấy dữ liệu SKU:", error);
                systemQtyInput.value = "Lỗi!";
                if (storageZoneInput) storageZoneInput.value = "Lỗi!";
                alert("Đã xảy ra lỗi khi cố gắng lấy thông tin của SKU này.");
            });
    }

    /**
     * General function to initialize searchable autocomplete dropdown functionality
     */
    function initSearchableDropdown(containerId, inputId, optionsListId, hiddenInputId, onSelectCallback) {
        const container = document.getElementById(containerId);
        const input = document.getElementById(inputId);
        const optionsList = document.getElementById(optionsListId);
        const hiddenInput = document.getElementById(hiddenInputId);

        if (!container || !input || !optionsList || !hiddenInput) return;

        const optionItems = optionsList.querySelectorAll(".custom-select-option:not(.no-results)");
        const noResultsItem = optionsList.querySelector(".no-results");

        // Keep track of the currently selected display text
        let selectedText = "";



        // Filter list items based on text input
        input.addEventListener("input", function () {
            const query = this.value.trim().toLowerCase();
            let matchesCount = 0;

            // Open dropdown as they type
            const dropdownInstance = bootstrap.Dropdown.getOrCreateInstance(input);
            dropdownInstance.show();

            optionItems.forEach(item => {
                const searchData = item.getAttribute("data-search").toLowerCase();
                const text = item.textContent.toLowerCase();

                if (searchData.includes(query) || text.includes(query)) {
                    item.classList.remove("d-none");
                    matchesCount++;
                } else {
                    item.classList.add("d-none");
                }
            });

            // Toggle no results item visibility
            if (matchesCount === 0) {
                noResultsItem.classList.remove("d-none");
            } else {
                noResultsItem.classList.add("d-none");
            }
        });

        // Handle option click
        optionItems.forEach(item => {
            item.addEventListener("click", function () {
                const val = this.getAttribute("data-value");
                const text = this.textContent.trim();

                // 1. Set values
                hiddenInput.value = val;
                input.value = text;
                selectedText = text;

                // Remove invalid state when selected
                input.classList.remove("is-invalid");

                // 2. Mark active status visually
                optionItems.forEach(opt => opt.classList.remove("selected"));
                this.classList.add("selected");

                // 3. Close the dropdown menu programmatically
                const dropdownInstance = bootstrap.Dropdown.getInstance(input);
                if (dropdownInstance) {
                    dropdownInstance.hide();
                }

                // 4. Trigger Callback if provided
                if (onSelectCallback) {
                    onSelectCallback(val);
                }

                // Reset search box text filters
                optionItems.forEach(opt => opt.classList.remove("d-none"));
                noResultsItem.classList.add("d-none");
            });
        });

        // Close/restore when input loses focus or clicks outside
        input.addEventListener("blur", function () {
            // Wait slightly for option click to register before blur logic runs
            setTimeout(() => {
                const currentVal = input.value.trim();
                if (currentVal === "") {
                    // Clear selection
                    hiddenInput.value = "";
                    selectedText = "";
                    optionItems.forEach(opt => opt.classList.remove("selected"));
                    if (onSelectCallback) {
                        onSelectCallback("");
                    }
                } else if (currentVal !== selectedText) {
                    // Restore previously selected text if they typed something invalid
                    input.value = selectedText;
                }
            }, 250);
        });
    }

    // Bootstrap Form Validation Check
    const form = document.getElementById("checkCreateForm");
    if (form) {
        form.addEventListener("submit", function (e) {
            let customValid = true;

            const skuHidden = document.getElementById("skuHiddenInput");
            const skuInput = document.getElementById("skuSearchInput");
            const staffHidden = document.getElementById("staffHiddenInput");
            const staffInput = document.getElementById("staffSearchInput");

            if (skuHidden && skuInput) {
                if (!skuHidden.value) {
                    skuInput.classList.add("is-invalid");
                    customValid = false;
                } else {
                    skuInput.classList.remove("is-invalid");
                }
            }

            if (staffHidden && staffInput) {
                if (!staffHidden.value) {
                    staffInput.classList.add("is-invalid");
                    customValid = false;
                } else {
                    staffInput.classList.remove("is-invalid");
                }
            }

            if (!form.checkValidity() || !customValid) {
                e.preventDefault();
                e.stopPropagation();
            }
            form.classList.add("was-validated");
        });
    }
});
