document.addEventListener("DOMContentLoaded", () => {
    const session = requireRole("ADMIN");
    if (!session) return;

    document.getElementById("user-name").textContent = session.fullName;
    document.getElementById("logout-btn").addEventListener("click", logout);

    const alertBox = document.getElementById("admin-alert");
    const listEl = document.getElementById("admin-announcements-list");
    const refreshBtn = document.getElementById("refresh-btn");
    const createForm = document.getElementById("create-form");
    const createBtn = document.getElementById("create-btn");

    const statTotal = document.getElementById("stat-total");
    const statActive = document.getElementById("stat-active");
    const statHidden = document.getElementById("stat-hidden");
    const statExpired = document.getElementById("stat-expired");

    const editModal = document.getElementById("edit-modal");
    const editForm = document.getElementById("edit-form");
    const editAlert = document.getElementById("edit-alert");
    const saveEditBtn = document.getElementById("save-edit-btn");

    let announcementsCache = [];

    // Default expiry date input to 7 days from today for convenience
    const defaultDate = new Date();
    defaultDate.setDate(defaultDate.getDate() + 7);
    document.getElementById("create-expiry").value = defaultDate.toISOString().split("T")[0];

    async function loadAnnouncements() {
        hideAlert(alertBox);
        refreshBtn.disabled = true;
        refreshBtn.textContent = "Loading...";

        try {
            const announcements = await apiRequest("/announcements");
            announcementsCache = announcements || [];
            updateStats(announcementsCache);
            renderAnnouncements(announcementsCache);
        } catch (error) {
            showAlert(alertBox, error.message || "Failed to load announcements.", "error");
        } finally {
            refreshBtn.disabled = false;
            refreshBtn.textContent = "Refresh";
        }
    }

    function updateStats(items) {
        const total = items.length;
        const active = items.filter((a) => a.status === "ACTIVE").length;
        const hidden = items.filter((a) => a.status === "HIDDEN").length;
        const expired = items.filter((a) => a.status === "EXPIRED").length;

        statTotal.textContent = total;
        statActive.textContent = active;
        statHidden.textContent = hidden;
        statExpired.textContent = expired;
    }

    function getStatusBadgeClass(status) {
        if (status === "ACTIVE") return "status-active";
        if (status === "HIDDEN") return "status-hidden";
        return "status-expired";
    }

    function renderAnnouncements(items) {
        if (!items || items.length === 0) {
            listEl.innerHTML = `
                <div class="empty-state">
                    <h3>No announcements yet</h3>
                    <p>Use the form on the left to publish your first announcement.</p>
                </div>
            `;
            return;
        }

        listEl.innerHTML = items.map((item) => {
            const badgeClass = getStatusBadgeClass(item.status);
            const visibilityBtnText = item.visible ? "Hide" : "Make Visible";
            const visibilityBtnClass = item.visible ? "btn-warning" : "btn-success";

            return `
                <article class="admin-item" data-id="${item.id}">
                    <div class="admin-item-top">
                        <div class="admin-item-title-row">
                            <h4 class="admin-item-title">${escapeHtml(item.title)}</h4>
                            <span class="status-badge ${badgeClass}">${escapeHtml(item.status)}</span>
                            ${item.expired && !item.visible ? '<span class="status-badge status-hidden">HIDDEN</span>' : ""}
                        </div>
                        <div class="btn-row">
                            <button type="button" class="btn btn-sm ${visibilityBtnClass}" data-action="toggle-visibility" data-id="${item.id}" data-visible="${item.visible}">
                                ${visibilityBtnText}
                            </button>
                            <button type="button" class="btn btn-secondary btn-sm" data-action="edit" data-id="${item.id}">
                                Edit
                            </button>
                            <button type="button" class="btn btn-danger btn-sm" data-action="delete" data-id="${item.id}">
                                Delete
                            </button>
                        </div>
                    </div>
                    <p class="admin-item-desc">${escapeHtml(item.description)}</p>
                    <div class="admin-item-footer">
                        <span>Expires: <strong>${escapeHtml(formatDate(item.expiryDate))}</strong></span>
                        <span>Visible flag: <strong>${item.visible ? "Yes" : "No"}</strong></span>
                        <span>By ${escapeHtml(item.createdByName)} · Updated ${escapeHtml(formatDateTime(item.updatedAt))}</span>
                    </div>
                </article>
            `;
        }).join("");
    }

    createForm.addEventListener("submit", async (event) => {
        event.preventDefault();
        hideAlert(alertBox);

        const payload = {
            title: document.getElementById("create-title").value.trim(),
            description: document.getElementById("create-description").value.trim(),
            expiryDate: document.getElementById("create-expiry").value,
            visible: document.getElementById("create-visible").checked
        };

        createBtn.disabled = true;
        createBtn.textContent = "Publishing...";

        try {
            await apiRequest("/announcements", {
                method: "POST",
                body: JSON.stringify(payload)
            });
            createForm.reset();
            document.getElementById("create-visible").checked = true;
            document.getElementById("create-expiry").value = defaultDate.toISOString().split("T")[0];
            showAlert(alertBox, "Announcement created successfully.", "success");
            await loadAnnouncements();
        } catch (error) {
            showAlert(alertBox, error.message || "Failed to create announcement.", "error");
        } finally {
            createBtn.disabled = false;
            createBtn.textContent = "Publish Announcement";
        }
    });

    listEl.addEventListener("click", async (event) => {
        const button = event.target.closest("button[data-action]");
        if (!button) return;

        const action = button.dataset.action;
        const id = Number(button.dataset.id);

        if (action === "toggle-visibility") {
            const currentlyVisible = button.dataset.visible === "true";
            button.disabled = true;
            try {
                await apiRequest(`/announcements/${id}/visibility`, {
                    method: "PATCH",
                    body: JSON.stringify({ visible: !currentlyVisible })
                });
                showAlert(
                    alertBox,
                    `Announcement is now ${!currentlyVisible ? "visible" : "hidden"}.`,
                    "success"
                );
                await loadAnnouncements();
            } catch (error) {
                showAlert(alertBox, error.message || "Failed to update visibility.", "error");
            } finally {
                button.disabled = false;
            }
        } else if (action === "edit") {
            const item = announcementsCache.find((a) => a.id === id);
            if (!item) return;
            openEditModal(item);
        } else if (action === "delete") {
            if (!window.confirm("Are you sure you want to permanently delete this announcement?")) {
                return;
            }
            button.disabled = true;
            try {
                await apiRequest(`/announcements/${id}`, { method: "DELETE" });
                showAlert(alertBox, "Announcement deleted successfully.", "success");
                await loadAnnouncements();
            } catch (error) {
                showAlert(alertBox, error.message || "Failed to delete announcement.", "error");
            } finally {
                button.disabled = false;
            }
        }
    });

    function openEditModal(item) {
        hideAlert(editAlert);
        document.getElementById("edit-id").value = item.id;
        document.getElementById("edit-title").value = item.title;
        document.getElementById("edit-description").value = item.description;
        document.getElementById("edit-expiry").value = item.expiryDate;
        document.getElementById("edit-visible").checked = Boolean(item.visible);
        editModal.classList.remove("hidden");
    }

    function closeEditModal() {
        editModal.classList.add("hidden");
        hideAlert(editAlert);
    }

    document.getElementById("close-modal-btn").addEventListener("click", closeEditModal);
    document.getElementById("cancel-edit-btn").addEventListener("click", closeEditModal);

    editModal.addEventListener("click", (event) => {
        if (event.target === editModal) {
            closeEditModal();
        }
    });

    editForm.addEventListener("submit", async (event) => {
        event.preventDefault();
        hideAlert(editAlert);

        const id = Number(document.getElementById("edit-id").value);
        const payload = {
            title: document.getElementById("edit-title").value.trim(),
            description: document.getElementById("edit-description").value.trim(),
            expiryDate: document.getElementById("edit-expiry").value,
            visible: document.getElementById("edit-visible").checked
        };

        saveEditBtn.disabled = true;
        saveEditBtn.textContent = "Saving...";

        try {
            await apiRequest(`/announcements/${id}`, {
                method: "PUT",
                body: JSON.stringify(payload)
            });
            closeEditModal();
            showAlert(alertBox, "Announcement updated successfully.", "success");
            await loadAnnouncements();
        } catch (error) {
            showAlert(editAlert, error.message || "Failed to update announcement.", "error");
        } finally {
            saveEditBtn.disabled = false;
            saveEditBtn.textContent = "Save Changes";
        }
    });

    refreshBtn.addEventListener("click", loadAnnouncements);
    loadAnnouncements();
});
