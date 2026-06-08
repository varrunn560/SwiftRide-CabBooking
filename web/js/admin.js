// DOM Element Caching - Prevents querying the DOM repeatedly
const cachedElements = {};

function getDOMElement(id) {
    if (!cachedElements[id]) {
        cachedElements[id] = document.getElementById(id);
    }
    return cachedElements[id];
}

// OOP API Class for Admin Operations
class AdminAPI {
    static async fetchUsers() {
        const res = await fetch("api/admin/users");
        return await res.json();
    }

    static async updateRole(fd) {
        const res = await fetch("api/admin/users/update-role", { method: "POST", body: fd });
        return await res.json();
    }

    static async deleteUser(fd) {
        const res = await fetch("api/admin/users/delete", { method: "POST", body: fd });
        return await res.json();
    }

    static async fetchRides() {
        const res = await fetch("api/bookings");
        return await res.json();
    }

    static async fetchComplaints() {
        const res = await fetch("api/complaints");
        return await res.json();
    }

    static async closeComplaint(fd) {
        const res = await fetch("api/complaints/close", { method: "POST", body: fd });
        return await res.json();
    }
}

// Global variables
var currentAdminEmail = "";

// Tab switching logic
function showTab(name) {
    document.querySelectorAll(".tab-content").forEach(t => t.classList.remove("active"));
    document.querySelectorAll(".nav-item").forEach(n => n.classList.remove("active"));
    
    getDOMElement("tab-" + name).classList.add("active");
    getDOMElement("nav-" + name).classList.add("active");

    if (name === "users")      loadUsers();
    if (name === "rides")      loadRides();
    if (name === "complaints") loadComplaints();
    if (name === "overview")   loadOverview();
}

// Initializer called by auth.js
function initPage(user) {
    currentAdminEmail = user.email;
    const av = getDOMElement("avatarInitial");
    if (av) av.textContent = user.name.charAt(0).toUpperCase();
    loadOverview();
}

// Load stats and populate dashboard metrics
async function loadOverview() {
    try {
        const resUsers = AdminAPI.fetchUsers();
        const resBookings = AdminAPI.fetchRides();
        const resComplaints = AdminAPI.fetchComplaints();
        
        const [rU, rB, rC] = await Promise.all([resUsers, resBookings, resComplaints]);
        
        getDOMElement("stat-users").textContent = rU.length;
        getDOMElement("stat-rides").textContent = rB.length;
        getDOMElement("stat-complaints").textContent = rC.length;
    } catch (e) {
        console.error("Error loading overview stats:", e);
    }
}

// Load all users registered in the application database
async function loadUsers() {
    const tbody = getDOMElement("usersBody");
    tbody.innerHTML = "<tr><td colspan='6' class='loading-text'><span class='spinner'></span></td></tr>";
    try {
        const users = await AdminAPI.fetchUsers();
        if (!users.length) { 
            tbody.innerHTML = "<tr><td colspan='6' style='text-align:center;color:var(--muted);'>No users found.</td></tr>"; 
            return; 
        }
        tbody.innerHTML = users.map(u => {
            const bc = "badge-" + u.role.toLowerCase();
            const isSelf = (u.email === currentAdminEmail);
            return `
                <tr>
                    <td>${u.name}</td>
                    <td style="color:var(--muted);font-size:0.82rem;">${u.email}</td>
                    <td><span class="badge ${bc}">${u.role}</span></td>
                    <td>${u.phone || ""}</td>
                    <td style="font-size:0.8rem;color:var(--muted);">${u.time}</td>
                    <td>
                        ${!isSelf ? `
                            <div style="display:flex;gap:0.4rem;align-items:center;">
                                <select id="role-${u.id}" style="background:var(--card);color:var(--text);border:1px solid var(--border);border-radius:6px;padding:0.3rem 0.5rem;font-size:0.78rem;">
                                    <option value="USER" ${u.role === 'USER' ? 'selected' : ''}>USER</option>
                                    <option value="DRIVER" ${u.role === 'DRIVER' ? 'selected' : ''}>DRIVER</option>
                                    <option value="SUPPORT" ${u.role === 'SUPPORT' ? 'selected' : ''}>SUPPORT</option>
                                    <option value="ADMIN" ${u.role === 'ADMIN' ? 'selected' : ''}>ADMIN</option>
                                </select>
                                <button class="btn btn-secondary btn-sm" onclick="changeRole('${u.email}','${u.id}')">Save</button>
                                <button class="btn btn-danger btn-sm" onclick="deleteUser('${u.email}')">Delete</button>
                            </div>
                        ` : `<span style="color:var(--muted);font-size:0.78rem;">(you)</span>`}
                    </td>
                </tr>
            `;
        }).join("");
    } catch (e) {
        console.error("Error loading users:", e);
        tbody.innerHTML = "<tr><td colspan='6' style='text-align:center;color:var(--error);'>Error loading users.</td></tr>";
    }
}

// Adjust account role
async function changeRole(email, uid) {
    const newRole = getDOMElement("role-" + uid).value;
    const fd = new FormData();
    fd.append("email", email);
    fd.append("role", newRole);
    try {
        const d = await AdminAPI.updateRole(fd);
        if (d.success) { 
            showToast("Role updated to " + newRole, "success"); 
            loadUsers(); 
        } else {
            showToast(d.error || "Failed to update role.", "error");
        }
    } catch (e) {
        console.error("Error updating role:", e);
        showToast("Error updating role.", "error");
    }
}

// Remove an account from the system
async function deleteUser(email) {
    if (!confirm("Delete user " + email + "? This cannot be undone.")) return;
    const fd = new FormData();
    fd.append("email", email);
    try {
        const d = await AdminAPI.deleteUser(fd);
        if (d.success) { 
            showToast("User deleted.", "success"); 
            loadUsers(); 
        } else {
            showToast(d.error || "Failed to delete user.", "error");
        }
    } catch (e) {
        console.error("Error deleting user:", e);
        showToast("Error deleting user.", "error");
    }
}

// Load all rides in the system
async function loadRides() {
    const tbody = getDOMElement("ridesBody");
    tbody.innerHTML = "<tr><td colspan='9' class='loading-text'><span class='spinner'></span></td></tr>";
    try {
        const rides = await AdminAPI.fetchRides();
        if (!rides.length) { 
            tbody.innerHTML = "<tr><td colspan='9' style='text-align:center;color:var(--muted);padding:2rem;'>No rides.</td></tr>"; 
            return; 
        }
        tbody.innerHTML = rides.map(r => {
            const bc = "badge-" + r.status.toLowerCase();
            return `
                <tr>
                    <td>${r.id}</td>
                    <td style="font-size:0.82rem;color:var(--muted);">${r.userEmail || ""}</td>
                    <td>${r.source}</td>
                    <td>${r.destination}</td>
                    <td>${r.rideType}</td>
                    <td>Rs ${r.fare.toFixed(2)}</td>
                    <td><span class="badge ${bc}">${r.status}</span></td>
                    <td style="font-size:0.82rem;color:var(--muted);">${r.driverEmail || ""}</td>
                    <td style="font-size:0.78rem;color:var(--muted);">${r.time}</td>
                </tr>
            `;
        }).join("");
    } catch (e) {
        console.error("Error loading rides:", e);
        tbody.innerHTML = "<tr><td colspan='9' style='text-align:center;color:var(--error);padding:2rem;'>Error loading rides.</td></tr>";
    }
}

// Load complaints for administrative review
async function loadComplaints() {
    const el = getDOMElement("complaintsList");
    el.innerHTML = "<div class='loading-text'><span class='spinner'></span><br>Loading...</div>";
    try {
        const list = await AdminAPI.fetchComplaints();
        if (!list.length) { 
            el.innerHTML = "<div class='empty-state'><p>No complaints!</p></div>"; 
            return; 
        }
        let html = "";
        list.forEach(c => {
            const bc = c.status === "CLOSED" ? "badge-closed" : "badge-open";
            html += `
                <div class="ride-card fade-up">
                    <div class="ride-header">
                        <div>
                            <div class="ride-route">${c.description}</div>
                            <div class="ride-meta">From: ${c.userEmail || ""} | ${c.time}</div>
                        </div>
                        <span class="badge ${bc}">${c.status}</span>
                    </div>
                    ${c.status === 'OPEN' ? `
                        <div class="ride-actions">
                            <button class="btn btn-success btn-sm" onclick="closeComplaint(${c.id})">Resolve</button>
                        </div>
                    ` : ''}
                </div>
            `;
        });
        el.innerHTML = html;
    } catch (e) {
        console.error("Error loading complaints:", e);
        el.innerHTML = "<div class='empty-state'><p>Error loading complaints.</p></div>";
    }
}

// Resolve customer complaint
async function closeComplaint(id) {
    const fd = new FormData();
    fd.append("complaintId", id);
    try {
        const d = await AdminAPI.closeComplaint(fd);
        if (d.success) { 
            showToast("Resolved!", "success"); 
            loadComplaints(); 
        } else {
            showToast(d.error || "Failed.", "error");
        }
    } catch (e) {
        console.error("Error closing complaint:", e);
        showToast("Error closing complaint.", "error");
    }
}
