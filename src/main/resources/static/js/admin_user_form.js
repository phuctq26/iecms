        const togglePasswordBtn = document.getElementById("togglePassword");
        const passwordInput = document.getElementById("password");

        if (togglePasswordBtn && passwordInput) {
            togglePasswordBtn.addEventListener("click", function () {
                const type = passwordInput.getAttribute("type") === "password" ? "text" : "password";
                passwordInput.setAttribute("type", type);

                const icon = this.querySelector("i");
                if (type === "text") {
                    icon.classList.remove("bi-eye");
                    icon.classList.add("bi-eye-slash");
                } else {
                    icon.classList.remove("bi-eye-slash");
                    icon.classList.add("bi-eye");
                }
            });
        }

        // Client-side bootstrap validation
        const form = document.getElementById('userForm');
        if (form) {
            form.addEventListener('submit', function (event) {
                if (!form.checkValidity()) {
                    event.preventDefault();
                    event.stopPropagation();
                }

                // Simple password check if it is active
                if (passwordInput && passwordInput.hasAttribute('required')) {
                    const passVal = passwordInput.value;
                    const regex = /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d).{8,}$/;
                    if (!regex.test(passVal)) {
                        passwordInput.setCustomValidity("Invalid password pattern");
                        event.preventDefault();
                        event.stopPropagation();
                    } else {
                        passwordInput.setCustomValidity("");
                    }
                }

                form.classList.add('was-validated');
            }, false);
        }

        function closeToast(toastId) {
            const toast = document.getElementById(toastId);
            if (toast) {
                toast.style.transition = "opacity 0.3s ease, transform 0.3s ease";
                toast.style.opacity = "0";
                toast.style.transform = "translateX(100px)";
                setTimeout(() => {
                    if (toast.parentNode) {
                        toast.parentNode.removeChild(toast);
                    }
                }, 300);
            }
        }

        // Tự động ẩn Toast sau 8 giây
        document.addEventListener("DOMContentLoaded", function () {
            const toasts = document.querySelectorAll(".toast-custom");
            toasts.forEach(toast => {
                setTimeout(() => {
                    if (document.getElementById(toast.id)) {
                        closeToast(toast.id);
                    }
                }, 8000);
            });
        });
