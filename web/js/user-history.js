// DOM Element Caching - Prevents querying the DOM repeatedly
const cachedElements = {};

function getDOMElement(id) {
    if (!cachedElements[id]) {
        cachedElements[id] = document.getElementById(id);
    }
    return cachedElements[id];
}

class UserAPI {
    static async fetchRides() {
        const res = await fetch("api/bookings");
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
    await loadRides();
}

// Load ride booking history
async function loadRides() {
    const el = getDOMElement("ridesList");
    el.innerHTML = "<div class='loading-text'><span class='spinner'></span><br>Loading history...</div>";

    try {
        const rides = await UserAPI.fetchRides();
        if (!rides.length) {
            el.innerHTML = "<div class='empty-state'><p>No rides yet. Go ahead and book a ride!</p></div>";
            return;
        }
        let html = "";
        rides.forEach(r => {
            const badgeClass = "badge-" + r.status.toLowerCase();
            const isScheduled = r.status === "SCHEDULED";
            
            html += `
                <div class="ride-card fade-up">
                    <div class="ride-header">
                        <div>
                            <div class="ride-route">${r.source} to ${r.destination}</div>
                            <div class="ride-meta">${r.rideType} | ${r.passengers} passenger(s) | ${isScheduled ? `Scheduled for: ${r.scheduledTime}` : `Booked: ${r.time}`}</div>
                            <div class="ride-meta">Route: ${r.route} | ${r.distance} km | Rs ${r.fare.toFixed(2)}</div>
                        </div>
                        <span class="badge ${badgeClass}">${r.status}</span>
                    </div>
                    ${r.driverEmail ? `<div class="ride-meta" style="margin-top:0.4rem; color:var(--text);">Driver: <strong>${r.driverEmail}</strong></div>` : ''}
                </div>
            `;
        });
        el.innerHTML = html;
    } catch (e) {
        console.error("Error loading rides:", e);
        el.innerHTML = "<div class='empty-state'><p>Error loading rides history.</p></div>";
    }
}
