// DOM Element Caching - Prevents querying the DOM repeatedly
const cachedElements = {};

function getDOMElement(id) {
    if (!cachedElements[id]) {
        cachedElements[id] = document.getElementById(id);
    }
    return cachedElements[id];
}

// OOP API Utility Class
class AuthAPI {
    static async signup(params) {
        const res = await fetch("api/auth/signup", { method: "POST", body: params });
        return await res.json();
    }
}

function toggleLicenseInput() {
    var licenseGroup = getDOMElement("licenseGroup");
    licenseGroup.style.display = (this.value === "DRIVER") ? "block" : "none";
}

async function handleSignup(e) {
    e.preventDefault();

    const btn = getDOMElement("signupBtn");
    const msg = getDOMElement("signupMsg");
    btn.disabled = true;
    btn.textContent = "Creating account...";
    msg.style.display = "none";
    msg.className = "msg";

    const name = getDOMElement("name").value.trim();
    const email = getDOMElement("email").value.trim();
    const password = getDOMElement("password").value;
    const phone = getDOMElement("phone").value.trim();
    const role = getDOMElement("role").value;
    const licenseNo = getDOMElement("licenseNo").value.trim();

    // Client-side input validation
    const emailRegex = /^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\.[a-zA-Z]{2,}$/;
    if (!emailRegex.test(email)) {
        msg.textContent = "Please enter a valid email address (e.g., name@mail.sw.co.in).";
        msg.className = "msg error";
        msg.style.display = "block";
        btn.disabled = false;
        btn.textContent = "Create Account";
        return;
    }

    const cleanPhone = phone.replace(/[\s\-]/g, "");
    if (cleanPhone && !/^\+?[0-9]{10,13}$/.test(cleanPhone)) {
        msg.textContent = "Phone number must be a valid 10 to 13 digit number (e.g., +91 9876543210 or 9876543210).";
        msg.className = "msg error";
        msg.style.display = "block";
        btn.disabled = false;
        btn.textContent = "Create Account";
        return;
    }

    if (role === "DRIVER" && !licenseNo) {
        msg.textContent = "License number is required for drivers.";
        msg.className = "msg error";
        msg.style.display = "block";
        btn.disabled = false;
        btn.textContent = "Create Account";
        return;
    }

    const formData = new URLSearchParams();
    formData.append("name", name);
    formData.append("email", email);
    formData.append("password", password);
    formData.append("phone", cleanPhone);
    formData.append("role", role);
    formData.append("licenseNo", licenseNo);

    try {
        const data = await AuthAPI.signup(formData);

        if (data.success) {
            msg.textContent = "Account created! Redirecting to login...";
            msg.className = "msg success";
            msg.style.display = "block";
            setTimeout(function() { window.location.href = "login"; }, 1500);
        } else {
            msg.textContent = data.error || "Signup failed.";
            msg.className = "msg error";
            msg.style.display = "block";
            btn.disabled = false;
            btn.textContent = "Create Account";
        }
    } catch (err) {
        msg.textContent = "Server error. Make sure Tomcat is running.";
        msg.className = "msg error";
        msg.style.display = "block";
        btn.disabled = false;
        btn.textContent = "Create Account";
    }
}

// Attach listener when the DOM is loaded
document.addEventListener("DOMContentLoaded", () => {
    const roleDropdown = getDOMElement("role");
    const signupForm = getDOMElement("signupForm");
    
    if (roleDropdown) {
        roleDropdown.addEventListener("change", toggleLicenseInput);
    }
    if (signupForm) {
        signupForm.addEventListener("submit", handleSignup);
    }
});
