// DOM Element Caching - Prevents querying the DOM repeatedly
const cachedElements = {};

function getDOMElement(id) {
    if (!cachedElements[id]) {
        cachedElements[id] = document.getElementById(id);
    }
    return cachedElements[id];
}

class DriverAPI {
    static async fetchMyAcceptedRides() {
        const res = await fetch("api/bookings/my-accepted");
        return await res.json();
    }

    static async updateStatus(fd) {
        const res = await fetch("api/bookings/update-status", { method: "POST", body: fd });
        return await res.json();
    }

    static async fetchBalance() {
        const res = await fetch("api/wallet/balance");
        return await res.json();
    }
}

// Global Variables
let currentUser = null;

// Initializer called by auth.js
function initPage(user) {
    currentUser = user;
    const av = getDOMElement("avatarInitial");
    if (av) av.textContent = user.name.charAt(0).toUpperCase();
    
    if (user.balance !== undefined) {
        const balEl = getDOMElement("profileBalance");
        if (balEl) balEl.textContent = "Wallet: Rs " + user.balance.toFixed(2);
    }

    loadMyRides();
}

// Load accepted rides for the active driver
async function loadMyRides() {
    const el = getDOMElement("myRidesList");
    el.innerHTML = "<div class='loading-text'><span class='spinner'></span><br>Loading your jobs...</div>";
    try {
        const rides = await DriverAPI.fetchMyAcceptedRides();
        if (!rides.length) {
            el.innerHTML = "<div class='empty-state'><p>No accepted rides yet.</p></div>";
            return;
        }
        let html = "";
        rides.forEach(r => {
            const bc = "badge-" + r.status.toLowerCase();
            html += `
                <div class="ride-card fade-up">
                    <div class="ride-header">
                        <div>
                            <div class="ride-route">${r.source} to ${r.destination}</div>
                            <div class="ride-meta">${r.rideType} | Rs ${r.fare.toFixed(2)} | ${r.distance} km | Booked: ${r.time}</div>
                            ${r.userEmail ? `<div class="ride-meta" style="color:var(--text); margin-top:0.2rem;">Customer: <strong>${r.userEmail}</strong></div>` : ''}
                        </div>
                        <span class="badge ${bc}">${r.status}</span>
                    </div>
                    <div class="ride-actions" style="margin-top:1rem;">
                        ${r.status === 'ACCEPTED' ? `<button class="btn btn-secondary btn-sm" onclick="updateStatus(${r.id},'STARTED')">Start Ride</button>` : ''}
                        ${r.status === 'STARTED' ? `<button class="btn btn-success btn-sm" onclick="updateStatus(${r.id},'COMPLETED')">Complete Ride</button>` : ''}
                    </div>
                </div>
            `;
        });
        el.innerHTML = html;
    } catch (e) {
        console.error("Error loading my rides:", e);
        el.innerHTML = "<div class='empty-state'><p>Error loading accepted rides.</p></div>";
    }
}

// Update ride status (Start / Complete)
async function updateStatus(id, status) {
    const fd = new FormData();
    fd.append("bookingId", id);
    fd.append("status", status);
    try {
        const d = await DriverAPI.updateStatus(fd);
        if (d.success) { 
            showToast("Status updated to " + status + " successfully!", "success"); 
            loadMyRides(); 
            
            // Refresh driver's wallet balance
            const balRes = await DriverAPI.fetchBalance();
            if (balRes.success) {
                const balEl = getDOMElement("profileBalance");
                if (balEl) balEl.textContent = "Wallet: Rs " + balRes.balance.toFixed(2);
            }
        } else {
            showToast(d.error || "Failed to update status.", "error");
        }
    } catch (e) {
        console.error("Error updating status:", e);
        showToast("Error updating status.", "error");
    }
}
