document.addEventListener("DOMContentLoaded", () => {
    if (redirectIfAuthenticated()) return;

    const form = document.getElementById("register-form");
    const alertBox = document.getElementById("register-alert");
    const submitBtn = document.getElementById("register-btn");

    form.addEventListener("submit", async (event) => {
        event.preventDefault();
        hideAlert(alertBox);

        const fullName = document.getElementById("fullName").value.trim();
        const email = document.getElementById("email").value.trim();
        const password = document.getElementById("password").value;
        const confirmPassword = document.getElementById("confirmPassword").value;

        if (password !== confirmPassword) {
            showAlert(alertBox, "Passwords do not match.", "error");
            return;
        }

        submitBtn.disabled = true;
        submitBtn.textContent = "Creating account...";

        try {
            await apiRequest("/auth/register", {
                method: "POST",
                skipAuthRedirect: true,
                body: JSON.stringify({ fullName, email, password })
            });
            window.location.replace("login.html?registered=true");
        } catch (error) {
            showAlert(alertBox, error.message || "Registration failed.", "error");
        } finally {
            submitBtn.disabled = false;
            submitBtn.textContent = "Register";
        }
    });
});
