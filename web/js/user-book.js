// DOM Element Caching - Prevents querying the DOM repeatedly
const cachedElements = {};

function getDOMElement(id) {
    if (!cachedElements[id]) {
        cachedElements[id] = document.getElementById(id);
    }
    return cachedElements[id];
}

// Passenger API Interface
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

    static async fetchBalance() {
        const res = await fetch("api/wallet/balance");
        return await res.json();
    }
}

// Constants
const rideCapacities = {
    BIKE: 1,
    AUTO: 3,
    CAB: 4
};

// Global variables
let locations = [];

// Initialize Page
async function initPage(user) {
    const av = getDOMElement("avatarInitial");
    if (av) av.textContent = user.name.charAt(0).toUpperCase();
    
    // Refresh balance display
    if (user.balance !== undefined) {
        const balEl = getDOMElement("profileBalance");
        if (balEl) balEl.textContent = "Wallet: Rs " + user.balance.toFixed(2);
    }

    // Load locations immediately on initialization
    await preloadLocations();
}

async function preloadLocations() {
    try {
        const data = await UserAPI.fetchLocations();
        const srcSel = getDOMElement("src");
        const destSel = getDOMElement("dest");
        
        data.forEach(loc => {
            const optSrc = document.createElement("option");
            optSrc.value = loc.index;
            optSrc.textContent = loc.name;
            srcSel.appendChild(optSrc);

            const optDest = document.createElement("option");
            optDest.value = loc.index;
            optDest.textContent = loc.name;
            destSel.appendChild(optDest);
        });
    } catch (e) {
        console.error("Error loading locations:", e);
        showToast("Error loading locations from server.", "error");
    }
}

// Synchronize passenger dropdown with vehicle capacity limits
function syncPassengerOptions() {
    const rideType = getDOMElement("rideType").value.toUpperCase();
    const passengerSelect = getDOMElement("passengers");
    const max = rideCapacities[rideType] || 4;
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

// Preview shortest routes
async function previewRoutes() {
    const src = getDOMElement("src").value;
    const dest = getDOMElement("dest").value;
    
    if (!src || !dest) {
        showToast("Please select pickup and dropoff locations", "error");
        return;
    }
    if (src === dest) {
        showToast("Pickup and dropoff cannot be the same", "error");
        return;
    }

    const previewPanel = getDOMElement("routePreview");
    const placeholder = getDOMElement("routePreviewPlaceholder");
    const routeList = getDOMElement("routeList");
    
    if (placeholder) placeholder.style.display = "none";
    previewPanel.style.display = "block";
    routeList.innerHTML = "<div class='loading-text'><span class='spinner'></span> Loading routes...</div>";

    try {
        const routes = await UserAPI.fetchRoutes(src, dest);
        if (!routes.length) {
            routeList.innerHTML = "<p style='color:var(--muted);font-size:0.85rem;'>No routes found between these locations.</p>";
            return;
        }
        let html = "";
        routes.forEach((r, i) => {
            html += `
                <div class="route-option fade-up">
                    <div class="route-path">Route ${i+1}: ${r.path}</div>
                    <div class="route-dist">Distance: ${r.distance} km</div>
                    <div class="route-reason">${r.reason}</div>
                </div>
            `;
        });
        routeList.innerHTML = html;
    } catch (e) {
        console.error("Error previewing routes:", e);
        routeList.innerHTML = "<p style='color:var(--red);font-size:0.85rem;'>Error loading routes.</p>";
    }
}

// Validate inputs client-side
function validateBooking(msg) {
    const src = getDOMElement("src").value;
    const dest = getDOMElement("dest").value;
    const rideType = getDOMElement("rideType").value.toUpperCase();
    const passengers = parseInt(getDOMElement("passengers").value, 10);
    const max = rideCapacities[rideType] || 4;

    if (!src || !dest) {
        showBookError(msg, "Please select locations.");
        return false;
    }
    if (src === dest) {
        showBookError(msg, "Pickup and dropoff cannot be the same.");
        return false;
    }
    if (isNaN(passengers) || passengers < 1 || passengers > max) {
        showBookError(msg, `${rideType} can carry at most ${max} passenger(s).`);
        return false;
    }

    const isScheduled = getDOMElement("scheduleToggle").checked;
    if (isScheduled) {
        const schedTimeVal = getDOMElement("scheduledTime").value;
        if (!schedTimeVal) {
            showBookError(msg, "Please choose a scheduling time.");
            return false;
        }
        const parsedTime = new Date(schedTimeVal).getTime();
        if (parsedTime <= Date.now()) {
            showBookError(msg, "Scheduled time must be in the future.");
            return false;
        }
    }
    return true;
}

function showBookError(msg, text) {
    msg.textContent = text;
    msg.className = "msg error";
    msg.style.display = "block";
}

// Form Submission
async function handleBookRide(e) {
    e.preventDefault();
    
    const btn = getDOMElement("bookBtn");
    const msg = getDOMElement("bookMsg");
    
    btn.disabled = true;
    btn.textContent = "Booking...";
    msg.style.display = "none";

    if (!validateBooking(msg)) {
        btn.disabled = false;
        btn.textContent = "Book Now";
        return;
    }

    const src = getDOMElement("src").value;
    const dest = getDOMElement("dest").value;
    const isScheduled = getDOMElement("scheduleToggle").checked;
    
    const fd = new URLSearchParams();
    fd.append("src", src);
    fd.append("dest", dest);
    fd.append("rideType", getDOMElement("rideType").value);
    fd.append("passengers", getDOMElement("passengers").value);
    if (isScheduled) {
        fd.append("scheduledTime", getDOMElement("scheduledTime").value);
    }

    try {
        const d = await UserAPI.bookRide(fd);
        if (d.success) {
            let successText = `Ride booked successfully! Route: ${d.route} | Fare: Rs ${d.fare.toFixed(2)}`;
            if (isScheduled) {
                successText = `Ride scheduled successfully! Route: ${d.route} | Fare: Rs ${d.fare.toFixed(2)}. It will release to drivers at the scheduled time.`;
            }
            msg.textContent = successText;
            msg.className = "msg success";
            msg.style.display = "block";
            showToast(isScheduled ? "Ride scheduled successfully!" : "Ride booked successfully!", "success");
            getDOMElement("bookForm").reset();
            getDOMElement("routePreview").style.display = "none";
            const placeholder = getDOMElement("routePreviewPlaceholder");
            if (placeholder) placeholder.style.display = "block";
            getDOMElement("scheduleGroup").style.display = "none";
            
            // Refresh wallet balance display
            const balRes = await UserAPI.fetchBalance();
            if (balRes.success) {
                const balEl = getDOMElement("profileBalance");
                if (balEl) balEl.textContent = "Wallet: Rs " + balRes.balance.toFixed(2);
            }
        } else {
            showBookError(msg, d.error || "Booking failed.");
        }
    } catch (err) {
        console.error("Booking error:", err);
        showBookError(msg, "An error occurred. Please try again.");
    } finally {
        btn.disabled = false;
        btn.textContent = "Book Now";
    }
}

// DOM Setup
document.addEventListener("DOMContentLoaded", () => {
    const rideType = getDOMElement("rideType");
    const bookForm = getDOMElement("bookForm");
    const scheduleToggle = getDOMElement("scheduleToggle");

    if (rideType) rideType.addEventListener("change", syncPassengerOptions);
    if (bookForm) bookForm.addEventListener("submit", handleBookRide);
    
    if (scheduleToggle) {
        scheduleToggle.addEventListener("change", (e) => {
            const group = getDOMElement("scheduleGroup");
            const input = getDOMElement("scheduledTime");
            if (e.target.checked) {
                group.style.display = "block";
                input.required = true;
                // Set default minimum time to current local datetime
                const now = new Date();
                now.setMinutes(now.getMinutes() - now.getTimezoneOffset());
                input.min = now.toISOString().slice(0, 16);
            } else {
                group.style.display = "none";
                input.required = false;
                input.value = "";
            }
        });
    }

    syncPassengerOptions();
});
