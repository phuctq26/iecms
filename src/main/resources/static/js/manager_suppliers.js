// --- src/main/resources/static/js/manager_suppliers.js ---
document.addEventListener("DOMContentLoaded", function () {
    // Show/hide contact details based on type selection
    const typeSelect = document.getElementById("type");
    const contactFields = document.getElementById("externalContactFields");
    
    if (typeSelect && contactFields) {
        function toggleContactFields() {
            if (typeSelect.value === "INTERNAL") {
                contactFields.style.display = "none";
            } else {
                contactFields.style.display = "block";
            }
        }
        
        typeSelect.addEventListener("change", toggleContactFields);
        toggleContactFields(); // run initially
    }

    // Bootstrap form validation
    const forms = document.querySelectorAll('.needs-validation');
    Array.from(forms).forEach(form => {
        form.addEventListener('submit', event => {
            if (!form.checkValidity()) {
                event.preventDefault();
                event.stopPropagation();
            }
            form.classList.add('was-validated');
        }, false);
    });
});
