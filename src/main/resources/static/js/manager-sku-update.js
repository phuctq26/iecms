document.addEventListener("DOMContentLoaded", function () {
    const wrapper = document.querySelector(".searchable-select-wrapper");
    if (!wrapper) return;

    const input = wrapper.querySelector(".searchable-select-input");
    const hidden = wrapper.querySelector("input[type='hidden']");
    const dropdown = wrapper.querySelector(".searchable-select-dropdown");
    const options = Array.from(wrapper.querySelectorAll(".searchable-select-option"));

    let selectedText = input.value;

    input.addEventListener("focus", function () {
        dropdown.classList.remove("d-none");
        filterOptions(this.value.trim());
    });

    document.addEventListener("click", function (e) {
        if (!wrapper.contains(e.target)) {
            dropdown.classList.add("d-none");
            if (!hidden.value) {
                input.value = "";
            } else {
                input.value = selectedText;
            }
        }
    });

    input.addEventListener("input", function () {
        const query = this.value.trim();
        filterOptions(query);

        if (query === "") {
            hidden.value = "";
            selectedText = "";
            options.forEach(o => o.classList.remove("is-selected"));
        }
    });

    options.forEach(opt => {
        opt.addEventListener("click", function () {
            const val = this.dataset.value;
            const text = this.textContent.trim();

            hidden.value = val;
            input.value = text;
            selectedText = text;

            options.forEach(o => o.classList.remove("is-selected"));
            this.classList.add("is-selected");

            dropdown.classList.add("d-none");
            input.classList.remove("is-invalid");

            const changeEvent = new Event("change", { bubbles: true });
            hidden.dispatchEvent(changeEvent);
        });
    });

    function filterOptions(query) {
        const cleanQuery = query.toLowerCase()
            .normalize("NFD").replace(/[\u0300-\u036f]/g, ""); // Remove accents
        let matchCount = 0;

        options.forEach(opt => {
            const optText = opt.textContent.toLowerCase()
                .normalize("NFD").replace(/[\u0300-\u036f]/g, "");

            if (optText.includes(cleanQuery)) {
                opt.classList.remove("d-none");
                matchCount++;
            } else {
                opt.classList.add("d-none");
            }
        });

        let noResultsMsg = wrapper.querySelector(".no-results-msg");
        if (matchCount === 0) {
            if (!noResultsMsg) {
                noResultsMsg = document.createElement("div");
                noResultsMsg.className = "searchable-select-option no-results-msg no-results";
                noResultsMsg.textContent = "Không tìm thấy kết quả phù hợp.";
                dropdown.appendChild(noResultsMsg);
            }
        } else {
            if (noResultsMsg) noResultsMsg.remove();
        }
    }

    const form = wrapper.closest("form");
    if (form) {
        form.addEventListener("submit", function (e) {
            if (!hidden.value) {
                e.preventDefault();
                e.stopPropagation();
                input.classList.add("is-invalid");
            } else {
                input.classList.remove("is-invalid");
            }
        });
    }
});
