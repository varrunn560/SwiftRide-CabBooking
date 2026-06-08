// DOM Element Caching - Prevents querying the DOM repeatedly
const cachedElements = {};

function getDOMElement(id) {
    if (!cachedElements[id]) {
        cachedElements[id] = document.getElementById(id);
    }
    return cachedElements[id];
}

// OOP API Class for Support Operations
class SupportAPI {
    static async fetchComplaints() {
        const res = await fetch("api/complaints");
        return await res.json();
    }

    static async closeComplaint(fd) {
        const res = await fetch("api/complaints/close", { method: "POST", body: fd });
        return await res.json();
    }

    static async fetchRides() {
        const res = await fetch("api/bookings");
        return await res.json();
    }
}

// Tab switching logic
function showTab(name) {
    document.querySelectorAll(".tab-content").forEach(t => t.classList.remove("active"));
    document.querySelectorAll(".nav-item").forEach(n => n.classList.remove("active"));
    
    getDOMElement("tab-" + name).classList.add("active");
    getDOMElement("nav-" + name).classList.add("active");

    if (name === "complaints") loadComplaints();
    if (name === "rides") loadRides();
}

// Initializer called by auth.js
function initPage(user) {
    const av = getDOMElement("avatarInitial");
    if (av) av.textContent = user.name.charAt(0).toUpperCase();
    loadComplaints();
}

// Load complaints from the database
async function loadComplaints() {
    const el = getDOMElement("complaintsList");
    el.innerHTML = "<div class='loading-text'><span class='spinner'></span><br>Loading...</div>";
    try {
        const list = await SupportAPI.fetchComplaints();
        if (!list.length) {
            el.innerHTML = "<div class='empty-state'><p>No complaints! All is well.</p></div>";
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
                            <button class="btn btn-success btn-sm" onclick="closeComplaint(${c.id})">Mark Resolved</button>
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

// Close a customer complaint
async function closeComplaint(id) {
    const fd = new FormData();
    fd.append("complaintId", id);
    try {
        const d = await SupportAPI.closeComplaint(fd);
        if (d.success) { 
            showToast("Complaint resolved!", "success"); 
            loadComplaints(); 
        } else {
            showToast(d.error || "Failed.", "error");
        }
    } catch (e) {
        console.error("Error closing complaint:", e);
        showToast("Error closing complaint.", "error");
    }
}

// Load all rides in the system
async function loadRides() {
    const tbody = getDOMElement("ridesBody");
    tbody.innerHTML = "<tr><td colspan='9' class='loading-text'><span class='spinner'></span></td></tr>";
    try {
        const rides = await SupportAPI.fetchRides();
        if (!rides.length) { 
            tbody.innerHTML = "<tr><td colspan='9' style='text-align:center;color:var(--muted);padding:2rem;'>No rides found.</td></tr>"; 
            return; 
        }
        tbody.innerHTML = rides.map(r => {
            const bc = "badge-" + r.status.toLowerCase();
            return `
                <tr>
                    <td>${r.id}</td>
                    <td>${r.userEmail || ""}</td>
                    <td>${r.source}</td>
                    <td>${r.destination}</td>
                    <td>${r.rideType}</td>
                    <td>Rs ${r.fare.toFixed(2)}</td>
                    <td><span class="badge ${bc}">${r.status}</span></td>
                    <td>${r.driverEmail || ""}</td>
                    <td>${r.time}</td>
                </tr>
            `;
        }).join("");
    } catch (e) {
        console.error("Error loading rides:", e);
        tbody.innerHTML = "<tr><td colspan='9' style='text-align:center;color:var(--error);padding:2rem;'>Error loading rides.</td></tr>";
    }
}
