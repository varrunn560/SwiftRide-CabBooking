// DOM Element Caching - Prevents querying the DOM repeatedly
const cachedElements = {};

function getDOMElement(id) {
    if (!cachedElements[id]) {
        cachedElements[id] = document.getElementById(id);
    }
    return cachedElements[id];
}

// OOP API Class for Passenger Operations
class UserAPI {
    static async fetchLocations() {
        const res = await fetch("api/locations");
        return await res.json();
    }

    static async fetchRoutes(src, dest) {
        const res = await fetch(`api/routes?src=${src}&dest=${dest}`);
        return await res.json();
    }

    static async bookRide(params) {
        const res = await fetch("api/bookings/book", { method: "POST", body: params });
        return await res.json();
    }

    static async fetchRides() {
        const res = await fetch("api/bookings");
        return await res.json();
    }

    static async fileComplaint(formData) {
        const res = await fetch("api/complaints/file", { method: "POST", body: formData });
        return await res.json();
    }

    static async fetchComplaints() {
        const res = await fetch("api/complaints");
        return await res.json();
    }

    static async fetchBalance() {
        const res = await fetch("api/wallet/balance");
        return await res.json();
    }

    static async addBalance(formData) {
        const res = await fetch("api/wallet/add", { method: "POST", body: formData });
        return await res.json();
    }
}

// Global Variables
let locations = [];
let currentUser = null;
let locationsLoaded = false;
const rideCapacities = {
    BIKE: 1,
    AUTO: 3,
    CAB: 4
};

// Tab switching logic
function showTab(name) {
    document.querySelectorAll(".tab-content").forEach(t => t.classList.remove("active"));
    document.querySelectorAll(".nav-item").forEach(n => n.classList.remove("active"));
    
    getDOMElement("tab-" + name).classList.add("active");
    getDOMElement("nav-" + name).classList.add("active");

    if (name === "rides") loadRides();
    if (name === "complaints") loadComplaints();
    if (name === "wallet") refreshBalance();
}

async function refreshBalance() {
    try {
        const d = await UserAPI.fetchBalance();
        if (d.success) {
            const el = getDOMElement("profileBalance");
            if (el) el.textContent = "Wallet: Rs " + d.balance.toFixed(2);
        }
    } catch (e) {
        console.error("Error refreshing balance:", e);
    }
}

// Initializer called by auth.js on verification
function initPage(user) {
    currentUser = user;
    const av = getDOMElement("avatarInitial");
    if (av) av.textContent = user.name.charAt(0).toUpperCase();
    
}

// Lazy loader for locations
async function lazyLoadLocations() {
    if (locationsLoaded) return;
    locationsLoaded = true;
    await loadLocations();
}

// Load locations from the API
async function loadLocations() {
    try {
        const data = await UserAPI.fetchLocations();

        const srcSel = getDOMElement("src");
        const destSel = getDOMElement("dest");
        
        srcSel.innerHTML = "<option value=''> Pick Pickup </option>";
        destSel.innerHTML = "<option value=''> Pick Drop </option>";
        
        data.forEach(loc => {
            const opt = `<option value="${loc.index}">${loc.name}</option>`;
            srcSel.innerHTML += opt;
            destSel.innerHTML += opt;
        });
    } catch (e) {
        console.error("Error loading locations:", e);
        locationsLoaded = false;
    }
}

// Reset book button state
function resetBookButton(btn) {
    btn.disabled = false;
    btn.textContent = "Book Now";
}

// Show error messages
function showBookError(msg, text) {
    msg.textContent = text;
    msg.className = "msg error";
    msg.style.display = "block";
}

// Synchronize passenger count dropdown with selected vehicle limits
function syncPassengerOptions() {
    const rideType = getDOMElement("rideType").value.toUpperCase();
    const passengerSelect = getDOMElement("passengers");
    const max = rideCapacities[rideType] || rideCapacities.CAB;
    const current = parseInt(passengerSelect.value, 10) || 1;

    passengerSelect.innerHTML = "";
    for (let i = 1; i <= max; i++) {
        const option = document.createElement("option");
        option.value = String(i);
        option.textContent = String(i);
        passengerSelect.appendChild(option);
    }
    passengerSelect.value = String(Math.min(current, max));
}

// Validate booking selections before server dispatch
function validateBookingSelection(msg) {
    const src = getDOMElement("src").value;
    const dest = getDOMElement("dest").value;
    const rideType = getDOMElement("rideType").value.toUpperCase();
    const passengers = parseInt(getDOMElement("passengers").value, 10);
    const max = rideCapacities[rideType] || rideCapacities.CAB;

    if (!src || !dest) {
        showBookError(msg, "Please select locations.");
        return false;
    }
    if (src === dest) {
        showBookError(msg, "Pickup and drop cannot be the same.");
        return false;
    }
    if (isNaN(passengers) || passengers < 1 || passengers > max) {
        showBookError(msg, `${rideType} can carry at most ${max} passenger(s).`);
        return false;
    }
    return true;
}

// Preview routes in the route panel
async function previewRoutes() {
    const src = getDOMElement("src").value;
    const dest = getDOMElement("dest").value;
    
    if (!src || !dest) { showToast("Please select pickup and drop locations", "error"); return; }
    if (src === dest) { showToast("Pickup and drop cannot be the same", "error"); return; }

    const previewPanel = getDOMElement("routePreview");
    const routeList = getDOMElement("routeList");
    
    previewPanel.style.display = "block";
    routeList.innerHTML = "<div class='loading-text'><span class='spinner'></span></div>";

    try {
        const routes = await UserAPI.fetchRoutes(src, dest);
        if (!routes.length) {
            routeList.innerHTML = "<p style='color:var(--muted);font-size:0.85rem;'>No routes found between these locations.</p>";
            return;
        }
        let html = "";
        routes.forEach((r, i) => {
            html += `
                <div class="route-option">
                    <div class="route-path">Route ${i+1}: ${r.path}</div>
                    <div class="route-dist">Distance: ${r.distance} km</div>
                    <div class="route-reason">${r.reason}</div>
                </div>
            `;
        });
        routeList.innerHTML = html;
    } catch (e) {
        console.error("Error previewing routes:", e);
        routeList.innerHTML = "<p style='color:var(--error);font-size:0.85rem;'>Error loading routes.</p>";
    }
}

// Book a ride form submission
async function handleBookRide(e) {
    e.preventDefault();
    
    const btn = getDOMElement("bookBtn");
    const msg = getDOMElement("bookMsg");
    
    btn.disabled = true;
    btn.textContent = "Booking...";
    msg.style.display = "none";

    if (!validateBookingSelection(msg)) {
        resetBookButton(btn);
        return;
    }

    const src = getDOMElement("src").value;
    const dest = getDOMElement("dest").value;
    
    const fd = new URLSearchParams();
    fd.append("src", src);
    fd.append("dest", dest);
    fd.append("rideType", getDOMElement("rideType").value);
    fd.append("passengers", getDOMElement("passengers").value);

    try {
        const d = await UserAPI.bookRide(fd);
        if (d.success) {
            msg.textContent = `Ride booked! Route: ${d.route} | Fare: Rs ${d.fare.toFixed(2)}`;
            msg.className = "msg success";
            msg.style.display = "block";
            showToast("Ride booked successfully!", "success");
            getDOMElement("bookForm").reset();
            getDOMElement("routePreview").style.display = "none";
        } else {
            msg.textContent = d.error || "Booking failed.";
            msg.className = "msg error";
            msg.style.display = "block";
        }
    } catch (err) {
        console.error("Booking error:", err);
        msg.textContent = "An error occurred. Please try again.";
        msg.className = "msg error";
        msg.style.display = "block";
    } finally {
        resetBookButton(btn);
    }
}

// Load ride booking history
async function loadRides() {
    const el = getDOMElement("ridesList");
    el.innerHTML = "<div class='loading-text'><span class='spinner'></span><br>Loading...</div>";

    try {
        const rides = await UserAPI.fetchRides();
        if (!rides.length) {
            el.innerHTML = "<div class='empty-state'><p>No rides yet. Book your first ride!</p></div>";
            return;
        }
        let html = "";
        rides.forEach(r => {
            const badgeClass = "badge-" + r.status.toLowerCase();
            html += `
                <div class="ride-card fade-up">
                    <div class="ride-header">
                        <div>
                            <div class="ride-route">${r.source} to ${r.destination}</div>
                            <div class="ride-meta">${r.rideType} | ${r.passengers} passenger(s) | ${r.time}</div>
                            <div class="ride-meta">Route: ${r.route} | ${r.distance} km | Rs ${r.fare.toFixed(2)}</div>
                        </div>
                        <span class="badge ${badgeClass}">${r.status}</span>
                    </div>
                    ${r.driverEmail ? `<div class="ride-meta">Driver: ${r.driverEmail}</div>` : ''}
                </div>
            `;
        });
        el.innerHTML = html;
    } catch (e) {
        console.error("Error loading rides:", e);
        el.innerHTML = "<div class='empty-state'><p>Error loading rides history.</p></div>";
    }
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
            msg.textContent = "Complaint filed!";
            msg.className = "msg success";
            msg.style.display = "block";
            descInput.value = "";
            loadComplaints();
        } else {
            msg.textContent = d.error || "Failed.";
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
    el.innerHTML = "<div class='loading-text'>Loading...</div>";
    try {
        const list = await UserAPI.fetchComplaints();
        if (!list.length) {
            el.innerHTML = "<div class='empty-state'><p>No complaints filed.</p></div>";
            return;
        }
        let html = "";
        list.forEach(c => {
            const bc = c.status === "CLOSED" ? "badge-closed" : "badge-open";
            html += `
                <div class="ride-card">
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

// Setup event listeners once elements load
document.addEventListener("DOMContentLoaded", () => {
    const srcSel = getDOMElement("src");
    const destSel = getDOMElement("dest");
    const rideType = getDOMElement("rideType");
    const bookForm = getDOMElement("bookForm");
    const complaintForm = getDOMElement("complaintForm");
    const rechargeForm = getDOMElement("rechargeForm");

    if (srcSel) srcSel.addEventListener("focus", lazyLoadLocations);
    if (destSel) destSel.addEventListener("focus", lazyLoadLocations);
    if (rideType) rideType.addEventListener("change", syncPassengerOptions);
    if (bookForm) bookForm.addEventListener("submit", handleBookRide);
    if (complaintForm) complaintForm.addEventListener("submit", handleFileComplaint);
    if (rechargeForm) rechargeForm.addEventListener("submit", handleRecharge);

    syncPassengerOptions();
});

async function handleRecharge(e) {
    e.preventDefault();
    const btn = getDOMElement("rechargeBtn");
    const msg = getDOMElement("rechargeMsg");
    const amountInput = getDOMElement("rechargeAmount");
    const amount = amountInput.value.trim();

    btn.disabled = true;
    btn.textContent = "Processing...";
    msg.style.display = "none";

    const fd = new URLSearchParams();
    fd.append("amount", amount);

    try {
        const d = await UserAPI.addBalance(fd);
        if (d.success) {
            showToast("Funds added successfully!", "success");
            amountInput.value = "";
            
            // Update balance in all elements
            const balanceText = "Wallet: Rs " + d.balance.toFixed(2);
            const balEl = getDOMElement("profileBalance");
            if (balEl) balEl.textContent = balanceText;
            
            msg.textContent = `Successfully added Rs ${parseFloat(amount).toFixed(2)}. New balance: Rs ${d.balance.toFixed(2)}`;
            msg.className = "msg success";
            msg.style.display = "block";
        } else {
            msg.textContent = d.error || "Recharge failed.";
            msg.className = "msg error";
            msg.style.display = "block";
        }
    } catch (err) {
        console.error("Recharge error:", err);
        msg.textContent = "An error occurred. Please try again.";
        msg.className = "msg error";
        msg.style.display = "block";
    } finally {
        btn.disabled = false;
        btn.textContent = "Add Money";
    }
}
