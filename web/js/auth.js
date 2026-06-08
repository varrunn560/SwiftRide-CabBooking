document.addEventListener("DOMContentLoaded", async function () {
    try {
        const res = await fetch("api/auth/me");
        if (res.status === 401) {
            window.location.href = "login.html";
            return;
        }
        const user = await res.json();

        // Role guard: which page needs which role
        const roleMap = {
            "user.html":    "USER",
            "driver.html":  "DRIVER",
            "admin.html":   "ADMIN",
            "support.html": "SUPPORT"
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
        window.location.href = "login.html";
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
}function fmtDate(str) {
    return str || "";
}


