const cachedElements = {};

function getDOMElement(id) {
    if (!cachedElements[id]) {
        cachedElements[id] = document.getElementById(id);
    }
    return cachedElements[id];
}

class AuthAPI {
    static async login(email, password) {
        const formData = new URLSearchParams();
        formData.append("email", email);
        formData.append("password", password);
        
        const res = await fetch("api/auth/login", { method: "POST", body: formData });
        return await res.json();
    }
}

async function handleLogin(e) {
    e.preventDefault();
    const btn = getDOMElement("loginBtn");
    const msg = getDOMElement("loginMsg");
    const emailInput = getDOMElement("email");
    const passwordInput = getDOMElement("password");

    btn.disabled = true;
    btn.textContent = "Signing in...";
    msg.style.display = "none";
    msg.className = "msg";

    try {
        const data = await AuthAPI.login(emailInput.value.trim(), passwordInput.value);

        if (data.success) {
            const rolePages = {
                "ADMIN":   "admin-dashboard",
                "DRIVER":  "pending-rides",
                "SUPPORT": "support-dashboard",
                "USER":    "dashboard"
            };
            window.location.href = rolePages[data.role] || "dashboard";
        } else {
            msg.textContent = data.error || "Login failed.";
            msg.className = "msg error";
            msg.style.display = "block";
            btn.disabled = false;
            btn.textContent = "Sign In";
        }
    } catch (err) {
        msg.textContent = "Server error. Make sure Tomcat is running.";
        msg.className = "msg error";
        msg.style.display = "block";
        btn.disabled = false;
        btn.textContent = "Sign In";
    }
}

document.addEventListener("DOMContentLoaded", () => {
    const loginForm = getDOMElement("loginForm");
    if (loginForm) {
        loginForm.addEventListener("submit", handleLogin);
    }
});
