// DOM Element Caching - Prevents querying the DOM repeatedly
const cachedElements = {};

function getDOMElement(id) {
    if (!cachedElements[id]) {
        cachedElements[id] = document.getElementById(id);
    }
    return cachedElements[id];
}

class UserAPI {
    static async fetchBalance() {
        const res = await fetch("api/wallet/balance");
        return await res.json();
    }

    static async addBalance(formData) {
        const res = await fetch("api/wallet/add", { method: "POST", body: formData });
        return await res.json();
    }

    static async fetchTransactions() {
        const res = await fetch("api/wallet/transactions");
        return await res.json();
    }
}

// Initializer called by auth.js
async function initPage(user) {
    const av = getDOMElement("avatarInitial");
    if (av) av.textContent = user.name.charAt(0).toUpperCase();
    await refreshWalletInfo();
}

async function refreshWalletInfo() {
    try {
        const balData = await UserAPI.fetchBalance();
        if (balData.success) {
            const balStr = "Rs " + balData.balance.toFixed(2);
            // Update both sidebar and large stat card
            const sideBal = getDOMElement("profileBalance");
            const mainBal = getDOMElement("walletBalanceVal");
            if (sideBal) sideBal.textContent = "Wallet: " + balStr;
            if (mainBal) mainBal.textContent = balStr;
        }
    } catch (e) {
        console.error("Error refreshing wallet balance:", e);
    }

    await loadLedger();
}

async function loadLedger() {
    const listBody = getDOMElement("transactionsList");
    listBody.innerHTML = "<tr><td colspan='5' class='loading-text'><span class='spinner'></span> Loading transactions...</td></tr>";

    try {
        const transactions = await UserAPI.fetchTransactions();
        if (!transactions.length) {
            listBody.innerHTML = "<tr><td colspan='5' class='empty-state' style='text-align:center;'>No transaction history found.</td></tr>";
            return;
        }

        let html = "";
        transactions.forEach(t => {
            let typeBadge = "";
            let amountSign = "";
            let colorStyle = "";

            if (t.type === "RECHARGE") {
                typeBadge = `<span class="badge badge-completed">RECHARGE</span>`;
                amountSign = "+";
                colorStyle = "color:var(--green); font-weight:600;";
            } else if (t.type === "CREDIT") {
                typeBadge = `<span class="badge badge-completed">CREDIT</span>`;
                amountSign = "+";
                colorStyle = "color:var(--green); font-weight:600;";
            } else if (t.type === "DEBIT") {
                typeBadge = `<span class="badge badge-open">DEBIT</span>`;
                amountSign = "-";
                colorStyle = "color:var(--red); font-weight:600;";
            }

            const refStr = t.referenceId ? `Booking #${t.referenceId}` : "-";

            html += `
                <tr class="fade-up">
                    <td>TXN-${t.id}</td>
                    <td>${t.time}</td>
                    <td>${typeBadge}</td>
                    <td>${refStr}</td>
                    <td style="${colorStyle}">${amountSign} Rs ${t.amount.toFixed(2)}</td>
                </tr>
            `;
        });
        listBody.innerHTML = html;
    } catch (e) {
        console.error("Error loading transactions:", e);
        listBody.innerHTML = "<tr><td colspan='5' class='empty-state' style='text-align:center; color:var(--red);'>Error loading transaction history.</td></tr>";
    }
}

async function handleRecharge(e) {
    e.preventDefault(); // Prevent default submission
    
    const btn = getDOMElement("rechargeBtn");
    const msg = getDOMElement("rechargeMsg");
    const amountInput = getDOMElement("rechargeAmount");
    const amountVal = amountInput.value.trim();

    btn.disabled = true;
    btn.textContent = "Processing...";
    msg.style.display = "none";

    // Client-side validations
    const amount = parseFloat(amountVal);
    if (isNaN(amount) || amount <= 0) {
        showRechargeError(msg, "Please enter a valid amount greater than zero.");
        btn.disabled = false;
        btn.textContent = "Add Money";
        return;
    }

    if (amount > 10000) {
        showRechargeError(msg, "Maximum single recharge limit is Rs 10,000.");
        btn.disabled = false;
        btn.textContent = "Add Money";
        return;
    }

    const fd = new URLSearchParams();
    fd.append("amount", amountVal);

    try {
        const d = await UserAPI.addBalance(fd);
        if (d.success) {
            showToast("Wallet recharged successfully!", "success");
            amountInput.value = "";
            msg.textContent = `Successfully added Rs ${amount.toFixed(2)}.`;
            msg.className = "msg success";
            msg.style.display = "block";
            await refreshWalletInfo();
        } else {
            showRechargeError(msg, d.error || "Recharge failed.");
        }
    } catch (err) {
        console.error("Recharge error:", err);
        showRechargeError(msg, "An error occurred. Please try again.");
    } finally {
        btn.disabled = false;
        btn.textContent = "Add Money";
    }
}

function showRechargeError(msg, text) {
    msg.textContent = text;
    msg.className = "msg error";
    msg.style.display = "block";
}

document.addEventListener("DOMContentLoaded", () => {
    const rechargeForm = getDOMElement("rechargeForm");
    if (rechargeForm) rechargeForm.addEventListener("submit", handleRecharge);
});
