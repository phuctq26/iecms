document.addEventListener("DOMContentLoaded", function () {
    const warehouseSelect = document.getElementById("warehouse");
    const locationSelect = document.getElementById("locationId");

    if (warehouseSelect && locationSelect) {
        warehouseSelect.addEventListener("change", function () {
            const whId = this.value;
            // Clear existing options
            locationSelect.innerHTML = '<option value="">-- Chọn Khu vực --</option>';

            if (!whId) {
                return;
            }

            // Fetch zones for this warehouse using existing children API
            fetch(`/manager/inventorycheck/api/locations/children?parentId=${whId}`)
                .then(res => res.json())
                .then(data => {
                    data.forEach(zone => {
                        const opt = document.createElement("option");
                        opt.value = zone.id;
                        opt.textContent = zone.name;
                        locationSelect.appendChild(opt);
                    });
                })
                .catch(err => {
                    console.error("Lỗi tải khu vực:", err);
                });
        });
    }

    // Form validation on submit
    const form = document.querySelector("form");
    if (form) {
        form.addEventListener("submit", function (e) {
            if (warehouseSelect && !warehouseSelect.value) {
                e.preventDefault();
                e.stopPropagation();
                warehouseSelect.classList.add("is-invalid");
            } else if (warehouseSelect) {
                warehouseSelect.classList.remove("is-invalid");
            }

            if (locationSelect && !locationSelect.value) {
                e.preventDefault();
                e.stopPropagation();
                locationSelect.classList.add("is-invalid");
            } else if (locationSelect) {
                locationSelect.classList.remove("is-invalid");
            }
        });
    }
});
