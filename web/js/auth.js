// Global fetch interceptor to catch 401 responses (expired session tokens)
const originalFetch = window.fetch;
window.fetch = async function (...args) {
    const response = await originalFetch(...args);
    if (response.status === 401) {
        if (!window.location.pathname.endsWith("login") && !window.location.pathname.endsWith("signup")) {
            window.location.href = "login";
        }
    }
    return response;
};

document.addEventListener("DOMContentLoaded", async function () {
    try {
        const res = await fetch("api/auth/me");
        if (res.status === 401) {
            window.location.href = "login";
            return;
        }
        const user = await res.json();

        // Role guard: mapping clean paths to roles
        const roleMap = {
            "dashboard":         "USER",
            "history":           "USER",
            "wallet":            "USER",
            "complaints":        "USER",
            "pending-rides":     "DRIVER",
            "active-rides":      "DRIVER",
            "admin-dashboard":   "ADMIN",
            "support-dashboard": "SUPPORT"
        };

        // Check current page against required role
        const currentPage = window.location.pathname.split("/").pop();
        const required = roleMap[currentPage];
        if (required && user.role !== required) {
            window.location.href = "access-denied.html";
            return;
        }

        // Fill in profile name wherever id="profileName" exists
        const nameEl = document.getElementById("profileName");
        if (nameEl) nameEl.textContent = user.name;

        const roleEl = document.getElementById("profileRole");
        if (roleEl) roleEl.textContent = user.role;

        const emailEl = document.getElementById("profileEmail");
        if (emailEl) emailEl.textContent = user.email;

        const balanceEl = document.getElementById("profileBalance");
        if (balanceEl && user.balance !== undefined) {
            if (user.role === "ADMIN" || user.role === "SUPPORT") {
                balanceEl.style.display = "none";
            } else {
                balanceEl.textContent = "Wallet: Rs " + user.balance.toFixed(2);
                balanceEl.style.display = "block";
            }
        }

        // Each page defines its own initPage(user) function
        if (typeof initPage === "function") {
            initPage(user);
        }
    } catch (err) {
        console.log("Auth guard error:", err);
    }
});

//  Shared logout function called by all dashboard pages 
async function logout() {
    try {
        await fetch("api/auth/logout", { method: "POST" });
        window.location.href = "login";
    } catch (err) {
        console.error("Logout failed:", err);
    }
}

//  Helper: show a toast notification 
function showToast(message, type) {
    var toast = document.getElementById("toast");
    if (!toast) return;
    toast.textContent = message;
    toast.className = "toast show " + (type || "success");
    setTimeout(function () { toast.className = "toast"; }, 3500);
}

//  Helper: format timestamp string 
function fmtDate(str) {
    return str || "";
}

// Background session validity checks (handles timeouts and cookie deletions instantly)
if (!window.location.pathname.endsWith("login") && !window.location.pathname.endsWith("signup")) {
    // Check every 10 seconds in the background
    setInterval(async () => {
        try {
            const res = await fetch("api/auth/me");
            if (res.status === 401) {
                window.location.href = "login";
            }
        } catch (e) {}
    }, 10000);

    // Check immediately when user focuses back on the browser tab
    window.addEventListener("focus", async () => {
        try {
            const res = await fetch("api/auth/me");
            if (res.status === 401) {
                window.location.href = "login";
            }
        } catch (e) {}
    });
}


