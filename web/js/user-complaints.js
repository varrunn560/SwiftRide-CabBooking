// DOM Element Caching - Prevents querying the DOM repeatedly
const cachedElements = {};

function getDOMElement(id) {
    if (!cachedElements[id]) {
        cachedElements[id] = document.getElementById(id);
    }
    return cachedElements[id];
}

class UserAPI {
    static async fileComplaint(formData) {
        const res = await fetch("api/complaints/file", { method: "POST", body: formData });
        return await res.json();
    }

    static async fetchComplaints() {
        const res = await fetch("api/complaints");
        return await res.json();
    }
}

// Initializer called by auth.js
async function initPage(user) {
    const av = getDOMElement("avatarInitial");
    if (av) av.textContent = user.name.charAt(0).toUpperCase();
    if (user.balance !== undefined) {
        const balEl = getDOMElement("profileBalance");
        if (balEl) balEl.textContent = "Wallet: Rs " + user.balance.toFixed(2);
    }
    await loadComplaints();
}

// File a complaint form submission
async function handleFileComplaint(e) {
    e.preventDefault();
    
    const msg = getDOMElement("complaintMsg");
    const descInput = getDOMElement("complaintDesc");
    const desc = descInput.value.trim();
    msg.style.display = "none";

    const fd = new FormData();
    fd.append("description", desc);

    try {
        const d = await UserAPI.fileComplaint(fd);
        if (d.success) {
            msg.textContent = "Complaint filed successfully!";
            msg.className = "msg success";
            msg.style.display = "block";
            descInput.value = "";
            showToast("Complaint submitted!", "success");
            await loadComplaints();
        } else {
            msg.textContent = d.error || "Failed to submit complaint.";
            msg.className = "msg error";
            msg.style.display = "block";
        }
    } catch (err) {
        console.error("Error filing complaint:", err);
        msg.textContent = "Error filing complaint.";
        msg.className = "msg error";
        msg.style.display = "block";
    }
}

// Load complaint logs
async function loadComplaints() {
    const el = getDOMElement("complaintsList");
    el.innerHTML = "<div class='loading-text'><span class='spinner'></span> Loading...</div>";
    try {
        const list = await UserAPI.fetchComplaints();
        if (!list.length) {
            el.innerHTML = "<div class='empty-state'><p>No complaints filed yet.</p></div>";
            return;
        }
        let html = "";
        list.forEach(c => {
            const bc = c.status === "CLOSED" ? "badge-closed" : "badge-open";
            html += `
                <div class="ride-card fade-up">
                    <div class="ride-header">
                        <div class="ride-route">${c.description}</div>
                        <span class="badge ${bc}">${c.status}</span>
                    </div>
                    <div class="ride-meta">${c.time}</div>
                </div>
            `;
        });
        el.innerHTML = html;
    } catch (e) {
        console.error("Error loading complaints:", e);
        el.innerHTML = "<div class='empty-state'><p>Error loading complaints.</p></div>";
    }
}

document.addEventListener("DOMContentLoaded", () => {
    const complaintForm = getDOMElement("complaintForm");
    if (complaintForm) complaintForm.addEventListener("submit", handleFileComplaint);
});
