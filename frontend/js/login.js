document.addEventListener("DOMContentLoaded", () => {
    if (redirectIfAuthenticated()) return;

    const alertBox = document.getElementById("login-alert");
    const params = new URLSearchParams(window.location.search);
    if (params.get("registered") === "true") {
        showAlert(alertBox, "Registration successful. Please sign in with your new account.", "success");
    } else if (params.get("expired") === "true") {
        showAlert(alertBox, "Your session has expired. Please sign in again.", "info");
    }

    const form = document.getElementById("login-form");
    const submitBtn = document.getElementById("login-btn");

    form.addEventListener("submit", async (event) => {
        event.preventDefault();
        hideAlert(alertBox);

        const email = document.getElementById("email").value.trim();
        const password = document.getElementById("password").value;

        submitBtn.disabled = true;
        submitBtn.textContent = "Signing in...";

        try {
            const response = await apiRequest("/auth/login", {
                method: "POST",
                skipAuthRedirect: true,
                body: JSON.stringify({ email, password })
            });
            saveSession(response);
            redirectToDashboard(response.role);
        } catch (error) {
            showAlert(alertBox, error.message || "Invalid email or password.", "error");
        } finally {
            submitBtn.disabled = false;
            submitBtn.textContent = "Sign In";
        }
    });
});
