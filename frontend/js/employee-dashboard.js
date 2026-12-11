document.addEventListener("DOMContentLoaded", () => {
    const session = requireRole("EMPLOYEE");
    if (!session) return;

    document.getElementById("user-name").textContent = session.fullName;
    document.getElementById("logout-btn").addEventListener("click", logout);

    const container = document.getElementById("announcements-container");
    const alertBox = document.getElementById("employee-alert");
    const refreshBtn = document.getElementById("refresh-btn");

    async function loadActiveAnnouncements() {
        hideAlert(alertBox);
        refreshBtn.disabled = true;
        refreshBtn.textContent = "Loading...";

        try {
            const announcements = await apiRequest("/announcements/active");
            renderAnnouncements(announcements);
        } catch (error) {
            showAlert(alertBox, error.message || "Failed to load announcements.", "error");
        } finally {
            refreshBtn.disabled = false;
            refreshBtn.textContent = "Refresh";
        }
    }

    function renderAnnouncements(announcements) {
        if (!announcements || announcements.length === 0) {
            container.innerHTML = `
                <div class="empty-state" style="grid-column: 1 / -1;">
                    <h3>No active announcements</h3>
                    <p>There are currently no active announcements available for you.</p>
                </div>
            `;
            return;
        }

        container.innerHTML = announcements.map((item) => `
            <article class="announcement-card">
                <div>
                    <div class="announcement-card-header">
                        <h3 class="announcement-title">${escapeHtml(item.title)}</h3>
                        <span class="status-badge status-active">ACTIVE</span>
                    </div>
                    <p class="announcement-description" style="margin-top: 10px;">${escapeHtml(item.description)}</p>
                </div>
                <div class="announcement-meta">
                    <span>By ${escapeHtml(item.createdByName)}</span>
                    <span>Expires ${escapeHtml(formatDate(item.expiryDate))}</span>
                </div>
            </article>
        `).join("");
    }

    refreshBtn.addEventListener("click", loadActiveAnnouncements);
    loadActiveAnnouncements();
});
