// DOM Element Caching - Prevents querying the DOM repeatedly
const cachedElements = {};

function getDOMElement(id) {
    if (!cachedElements[id]) {
        cachedElements[id] = document.getElementById(id);
    }
    return cachedElements[id];
}

// Driver API Client
class DriverAPI {
    static async fetchLocations() {
        const res = await fetch("api/locations");
        return await res.json();
    }

    static async fetchRides() {
        const res = await fetch("api/bookings");
        return await res.json();
    }

    static async acceptRide(fd) {
        const res = await fetch("api/bookings/accept", { method: "POST", body: fd });
        return await res.json();
    }

    static async fetchRoutes(src, dest) {
        const res = await fetch(`api/routes?src=${src}&dest=${dest}`);
        return await res.json();
    }
}

// Global Variables
let currentUser = null;
let locationMap = {};

// Initializer called by auth.js
function initPage(user) {
    currentUser = user;
    const av = getDOMElement("avatarInitial");
    if (av) av.textContent = user.name.charAt(0).toUpperCase();
    
    if (user.balance !== undefined) {
        const balEl = getDOMElement("profileBalance");
        if (balEl) balEl.textContent = "Wallet: Rs " + user.balance.toFixed(2);
    }

    loadPending();
}

// Lazy loader for locations index mapping
async function lazyLoadLocationMap() {
    if (Object.keys(locationMap).length > 0) return;
    try {
        const data = await DriverAPI.fetchLocations();
        locationMap = {};
        data.forEach(loc => {
            locationMap[loc.name.toLowerCase()] = loc.index;
        });
    } catch (e) {
        console.error("Error loading location map in driver pending:", e);
    }
}

// Load pending (unassigned) rides
async function loadPending() {
    const el = getDOMElement("pendingList");
    el.innerHTML = "<div class='loading-text'><span class='spinner'></span><br>Loading pending rides...</div>";
    try {
        const rides = await DriverAPI.fetchRides();
        const pending = rides.filter(r => r.status === "PENDING");
        if (!pending.length) {
            el.innerHTML = "<div class='empty-state'><p>No pending rides right now.</p></div>";
            return;
        }
        el.innerHTML = pending.map(r => renderPendingCard(r)).join("");
    } catch (e) {
        console.error("Error loading pending rides:", e);
        el.innerHTML = "<div class='empty-state'><p>Error loading pending rides.</p></div>";
    }
}

// Render pending card helper
function renderPendingCard(r) {
    return `
        <div class="ride-card fade-up" id="ride-${r.id}">
            <div class="ride-header">
                <div>
                    <div class="ride-route">${r.source} to ${r.destination}</div>
                    <div class="ride-meta">${r.rideType} | ${r.passengers} passenger(s) | Rs ${r.fare.toFixed(2)} | ${r.distance} km</div>
                    <div class="ride-meta">Customer: ${r.userEmail || "Anonymous"} | Booked: ${r.time}</div>
                </div>
                <span class="badge badge-pending">PENDING</span>
            </div>
            <div class="ride-actions">
                <button class="btn btn-success btn-sm" onclick="acceptRide(${r.id})">Accept Job</button>
                <button class="btn btn-secondary btn-sm" onclick="handleViewRoutes(${r.id}, '${r.source}', '${r.destination}')">View Routes</button>
            </div>
            <div class="route-options" id="routes-${r.id}" style="display:none;"></div>
        </div>
    `;
}

// Accept a ride
async function acceptRide(id) {
    const fd = new FormData();
    fd.append("bookingId", id);
    try {
        const d = await DriverAPI.acceptRide(fd);
        if (d.success) {
            showToast("Ride accepted successfully!", "success");
            loadPending();
        } else {
            showToast(d.error || "Failed to accept job.", "error");
        }
    } catch (e) {
        console.error("Error accepting ride:", e);
        showToast("Error accepting ride.", "error");
    }
}

// Triggered when driver clicks "View Routes"
async function handleViewRoutes(id, source, destination) {
    await lazyLoadLocationMap();
    const srcIdx = getLocIdx(source);
    const destIdx = getLocIdx(destination);
    await toggleRoutes(id, srcIdx, destIdx);
}

// Toggle routes options drawer
async function toggleRoutes(id, src, dest) {
    const el = getDOMElement("routes-" + id);
    if (el.style.display === "block") { 
        el.style.display = "none"; 
        return; 
    }
    el.style.display = "block";
    el.innerHTML = "<div class='loading-text'><span class='spinner'></span> Loading alternative paths...</div>";
    try {
        const routes = await DriverAPI.fetchRoutes(src, dest);
        if (!routes.length) { 
            el.innerHTML = "<p style='color:var(--muted);font-size:0.82rem;'>No routes found.</p>"; 
            return; 
        }
        el.innerHTML = routes.map((r, i) => `
            <div class="route-option fade-up">
                <div class="route-path">Route ${i+1}: ${r.path}</div>
                <div class="route-dist">Distance: ${r.distance} km</div>
                <div class="route-reason">${r.reason}</div>
            </div>
        `).join("");
    } catch (e) {
        console.error("Error toggling routes:", e);
        el.innerHTML = "<p style='color:var(--red);font-size:0.82rem;'>Error loading routes.</p>";
    }
}

// Location name index lookup using local map
function getLocIdx(name) {
    if (!name) return 0;
    const normalized = name.trim().toLowerCase();
    return locationMap[normalized] !== undefined ? locationMap[normalized] : 0;
}
