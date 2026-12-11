async function apiRequest(path, options = {}) {
    const baseUrl = window.APP_CONFIG.API_BASE_URL.replace(/\/$/, "");
    const url = `${baseUrl}${path}`;

    const headers = {
        "Content-Type": "application/json",
        ...(options.headers || {})
    };

    const session = getSession();
    if (session && session.token) {
        headers["Authorization"] = `Bearer ${session.token}`;
    }

    const response = await fetch(url, {
        ...options,
        headers
    });

    if (response.status === 401 && !options.skipAuthRedirect) {
        clearSession();
        window.location.replace("login.html?expired=true");
        throw new Error("Session expired. Please log in again.");
    }

    if (response.status === 204) {
        return null;
    }

    const contentType = response.headers.get("content-type") || "";
    const data = contentType.includes("application/json")
        ? await response.json()
        : null;

    if (!response.ok) {
        let message = (data && data.message) || `Request failed with status ${response.status}`;
        if (data && data.validationErrors) {
            const details = Object.values(data.validationErrors).join(" ");
            if (details) message = details;
        }
        const error = new Error(message);
        error.status = response.status;
        error.data = data;
        throw error;
    }

    return data;
}
