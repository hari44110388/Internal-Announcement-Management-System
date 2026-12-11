const AUTH_STORAGE_KEY = "iams_auth_session";

function saveSession(authResponse) {
    const session = {
        token: authResponse.token,
        id: authResponse.id,
        fullName: authResponse.fullName,
        email: authResponse.email,
        role: authResponse.role
    };
    localStorage.setItem(AUTH_STORAGE_KEY, JSON.stringify(session));
}

function getSession() {
    const raw = localStorage.getItem(AUTH_STORAGE_KEY);
    if (!raw) return null;
    try {
        const session = JSON.parse(raw);
        if (!session || !session.token || isTokenExpired(session.token)) {
            clearSession();
            return null;
        }
        return session;
    } catch {
        clearSession();
        return null;
    }
}

function clearSession() {
    localStorage.removeItem(AUTH_STORAGE_KEY);
}

function parseJwtPayload(token) {
    const parts = token.split(".");
    if (parts.length !== 3) return null;
    const base64 = parts[1].replace(/-/g, "+").replace(/_/g, "/");
    const jsonPayload = decodeURIComponent(
        atob(base64)
            .split("")
            .map((c) => "%" + ("00" + c.charCodeAt(0).toString(16)).slice(-2))
            .join("")
    );
    return JSON.parse(jsonPayload);
}

function isTokenExpired(token) {
    try {
        const payload = parseJwtPayload(token);
        if (!payload || !payload.exp) return true;
        return Date.now() >= payload.exp * 1000;
    } catch {
        return true;
    }
}

function redirectToDashboard(role) {
    if (role === "ADMIN") {
        window.location.replace("admin-dashboard.html");
    } else if (role === "EMPLOYEE") {
        window.location.replace("employee-dashboard.html");
    } else {
        clearSession();
        window.location.replace("login.html");
    }
}

function redirectIfAuthenticated() {
    const session = getSession();
    if (session) {
        redirectToDashboard(session.role);
        return true;
    }
    return false;
}

function requireRole(expectedRole) {
    const session = getSession();
    if (!session) {
        window.location.replace("login.html");
        return null;
    }
    if (expectedRole && session.role !== expectedRole) {
        redirectToDashboard(session.role);
        return null;
    }
    return session;
}

function logout() {
    clearSession();
    window.location.replace("login.html");
}
