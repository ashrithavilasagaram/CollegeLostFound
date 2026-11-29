
// ============================================
// COLLEGE LOST AND FOUND PROJECT
// COMPLETE UPDATED JAVASCRIPT
// ============================================


// ============================================
// APPLICATION CONTEXT
// ============================================

const pathname = window.location.pathname;
const firstSlash = pathname.indexOf("/", 1);

const ctx = firstSlash === -1
    ? ""
    : pathname.substring(0, firstSlash);

const api = (path) => ctx + path;


// ============================================
// COMMON FUNCTIONS
// ============================================

function getValue(object, ...keys) {

    for (const key of keys) {

        if (
            object &&
            object[key] !== undefined &&
            object[key] !== null
        ) {
            return object[key];
        }
    }

    return "";
}


async function request(path, options = {}) {

    const response = await fetch(api(path), {
        credentials: "same-origin",
        ...options
    });

    const text = await response.text();

    let data = {};

    try {
        data = text ? JSON.parse(text) : {};
    } catch (e) {
        throw new Error("Invalid server response.");
    }

    if (!response.ok) {
        throw new Error(data.message || "Request failed.");
    }

    return data;
}


function formBody(form) {
    return new URLSearchParams(new FormData(form));
}


function show(id, message, success = true) {

    const element = document.getElementById(id);

    if (!element) return;

    element.textContent = message;

    element.className = success
        ? "text-success mt-2"
        : "text-danger mt-2";
}


function esc(value) {

    return String(value ?? "").replace(/[&<>"']/g, char => ({
        "&": "&amp;",
        "<": "&lt;",
        ">": "&gt;",
        '"': "&quot;",
        "'": "&#39;"
    })[char]);
}


function localToday() {

    const now = new Date();

    const year = now.getFullYear();

    const month = String(now.getMonth() + 1).padStart(2, "0");

    const day = String(now.getDate()).padStart(2, "0");

    return `${year}-${month}-${day}`;
}


function setItemDateLimit() {

    const dateInput = document.getElementById("itemDate");

    if (dateInput) {
        dateInput.max = localToday();
    }
}


// ============================================
// REGISTER
// ============================================

const registerForm = document.getElementById("registerForm");

if (registerForm) {

    registerForm.addEventListener("submit", async event => {

        event.preventDefault();

        try {

            const result = await request("/api/register", {
                method: "POST",
                body: formBody(registerForm)
            });

            show(
                "registerMessage",
                result.message || "Registration successful."
            );

            registerForm.reset();

        } catch (error) {

            show("registerMessage", error.message, false);
        }
    });
}


// ============================================
// LOGIN
// ============================================

const loginForm = document.getElementById("loginForm");

if (loginForm) {

    loginForm.addEventListener("submit", async event => {

        event.preventDefault();

        try {

            await request("/api/login", {
                method: "POST",
                body: formBody(loginForm)
            });

            window.location.href = api("/dashboard.html");

        } catch (error) {

            show("loginMessage", error.message, false);
        }
    });
}


// ============================================
// LOGOUT
// ============================================

const logoutButton = document.getElementById("logout");

if (logoutButton) {

    logoutButton.addEventListener("click", async () => {

        try {

            await request("/api/logout", {
                method: "POST"
            });

            window.location.href = api("/index.html");

        } catch (error) {

            alert(error.message);
        }
    });
}


// ============================================
// ITEM CARD
// ============================================

function itemCard(item) {

    const itemName = getValue(item, "item_name", "itemName");

    const reportType = getValue(item, "report_type", "reportType");

    const category = getValue(item, "category");

    const description = getValue(item, "description");

    const location = getValue(item, "location");

    const itemDate = getValue(item, "item_date", "itemDate");

    const fullName = getValue(item, "full_name", "fullName");

    const imagePath = getValue(item, "image_path", "imagePath");

    return `
        <div class="col-md-4 mb-3">

            <div class="card h-100 shadow-sm">

                <div class="card-body">

                    <h5 class="card-title">
                        ${esc(itemName)}
                    </h5>

                    <p>
                        <strong>Type:</strong>
                        ${esc(reportType)}
                    </p>

                    <p>
                        <strong>Category:</strong>
                        ${esc(category)}
                    </p>

                    <p>
                        <strong>Description:</strong>
                        ${esc(description)}
                    </p>

                    <p>
                        <strong>Location:</strong>
                        ${esc(location)}
                    </p>

                    <p>
                        <strong>Date:</strong>
                        ${esc(itemDate)}
                    </p>

                    <p>
                        <strong>Reported by:</strong>
                        ${esc(fullName)}
                    </p>

                    ${imagePath ? `
                        <a href="${esc(imagePath)}"
                           target="_blank"
                           rel="noopener noreferrer">
                            View image
                        </a>
                    ` : ""}

                </div>

            </div>

        </div>
    `;
}


// ============================================
// LOAD ITEMS
// ============================================

async function loadItems(
    type = "",
    search = "",
    target = "dashItems"
) {

    const container = document.getElementById(target);

    if (!container) return;

    try {

        const params = new URLSearchParams();

        if (type) {
            params.set("type", type);
        }

        if (search) {
            params.set("search", search);
        }

        const items = await request(
            "/api/items?" + params.toString()
        );

        container.innerHTML = items.length
            ? items.map(itemCard).join("")
            : "<p>No items found.</p>";

    } catch (error) {

        container.innerHTML =
            `<p class="text-danger">${esc(error.message)}</p>`;
    }
}


// ============================================
// HOME PAGE SEARCH
// ============================================

const searchButton = document.getElementById("searchBtn");

if (searchButton) {

    searchButton.addEventListener("click", () => {

        const search =
            document.getElementById("search")?.value || "";

        const type =
            document.getElementById("filterType")?.value || "";

        loadItems(type, search, "itemsList");
    });
}


// ============================================
// DASHBOARD SEARCH
// ============================================

const dashSearchButton =
    document.getElementById("dashSearchBtn");

if (dashSearchButton) {

    dashSearchButton.addEventListener("click", () => {

        const search =
            document.getElementById("dashSearch")?.value || "";

        loadItems("", search, "dashItems");
    });
}


// ============================================
// LOST ITEM DROPDOWN
// ============================================

const reportTypeSelect =
    document.getElementById("reportType");

const lostItemSelection =
    document.getElementById("lostItemSelection");

const relatedLostItemSelect =
    document.getElementById("relatedLostItemId");

const dateInput =
    document.getElementById("itemDate");


async function loadLostItemsForDropdown() {

    if (!relatedLostItemSelect) return;

    try {

        const items = await request("/api/items?type=LOST");

        relatedLostItemSelect.innerHTML =
            '<option value="">Select lost item</option>';

        items.forEach(item => {

            const option = document.createElement("option");

            const itemId =
                getValue(item, "item_id", "itemId");

            const itemName =
                getValue(item, "item_name", "itemName");

            const location =
                getValue(item, "location");

            const itemDate =
                getValue(item, "item_date", "itemDate");

            option.value = itemId;

            option.textContent =
                `${itemName} - ${location} - ${itemDate}`;

            option.dataset.date = itemDate;

            relatedLostItemSelect.appendChild(option);
        });

    } catch (error) {

        show("itemMessage", error.message, false);
    }
}


// Show or hide LOST dropdown

function updateReportTypeFields() {

    if (!reportTypeSelect || !lostItemSelection) return;

    const selectedType = reportTypeSelect.value;

    if (selectedType === "FOUND") {

        lostItemSelection.classList.remove("d-none");

        if (relatedLostItemSelect) {
            relatedLostItemSelect.required = true;
        }

        loadLostItemsForDropdown();

    } else {

        lostItemSelection.classList.add("d-none");

        if (relatedLostItemSelect) {

            relatedLostItemSelect.required = false;

            relatedLostItemSelect.value = "";
        }

        if (dateInput) {
            dateInput.min = "";
        }
    }
}


if (reportTypeSelect) {

    reportTypeSelect.addEventListener(
        "change",
        updateReportTypeFields
    );

    updateReportTypeFields();
}


// Validate found date against lost date

if (relatedLostItemSelect) {

    relatedLostItemSelect.addEventListener("change", () => {

        const option =
            relatedLostItemSelect.options[
                relatedLostItemSelect.selectedIndex
            ];

        if (option && option.dataset.date && dateInput) {

            const lostDate = option.dataset.date;

            dateInput.min = lostDate;

            if (dateInput.value && dateInput.value < lostDate) {
                dateInput.value = lostDate;
            }
        }
    });
}


// ============================================
// ADD LOST / FOUND ITEM
// ============================================

const itemForm = document.getElementById("itemForm");

if (itemForm) {

    setItemDateLimit();

    itemForm.addEventListener("submit", async event => {

        event.preventDefault();

        try {

            const reportType =
                itemForm.elements["reportType"].value;

            const foundDate =
                itemForm.elements["itemDate"].value;

            const today = localToday();

            if (!foundDate) {

                show(
                    "itemMessage",
                    "Please select the item date.",
                    false
                );

                return;
            }

            if (foundDate > today) {

                show(
                    "itemMessage",
                    "Item date cannot be in the future.",
                    false
                );

                return;
            }

            if (reportType === "FOUND") {

                const selectedOption =
                    relatedLostItemSelect.options[
                        relatedLostItemSelect.selectedIndex
                    ];

                if (!relatedLostItemSelect.value || !selectedOption) {

                    show(
                        "itemMessage",
                        "Please select the lost item.",
                        false
                    );

                    return;
                }

                const lostDate = selectedOption.dataset.date;

                if (!lostDate) {

                    show(
                        "itemMessage",
                        "Selected LOST report has no valid date.",
                        false
                    );

                    return;
                }

                if (foundDate < lostDate) {

                    show(
                        "itemMessage",
                        "Found date cannot be earlier than lost date.",
                        false
                    );

                    return;
                }
            }

            const result = await request("/api/items", {
                method: "POST",
                body: formBody(itemForm)
            });

            show(
                "itemMessage",
                result.message || "Item submitted successfully."
            );

            itemForm.reset();

            setItemDateLimit();

            updateReportTypeFields();

            await loadItems("", "", "dashItems");

            await loadMatches();

        } catch (error) {

            show("itemMessage", error.message, false);
        }
    });
}


// ============================================
// LOAD MATCHES
// ============================================

async function loadMatches() {

    const container =
        document.getElementById("matchesList");

    if (!container) return;

    try {

        const matches = await request("/api/matches");

        if (!matches.length) {

            container.innerHTML =
                "<p>No matches found yet.</p>";

            return;
        }

        container.innerHTML = matches.map(match => {

            const matchId =
                getValue(match, "match_id", "matchId");

            const lostName =
                getValue(match, "lost_item_name", "lostItemName");

            const foundName =
                getValue(match, "found_item_name", "foundItemName");

            const score =
                getValue(match, "match_score", "match_percentage");

            const lostLocation =
                getValue(match, "lost_location", "lostLocation");

            const foundLocation =
                getValue(match, "found_location", "foundLocation");

            const matchStatus =
                getValue(match, "match_status", "matchStatus");

            const canClaim =
                match.canClaim === true ||
                match.can_claim === true;

            return `
                <div class="card mb-3">

                    <div class="card-body">

                        <h5>
                            ${esc(lostName)}
                            ↔
                            ${esc(foundName)}
                        </h5>

                        <p>
                            <strong>Match score:</strong>
                            ${esc(score)}%
                        </p>

                        <p>
                            <strong>Lost location:</strong>
                            ${esc(lostLocation)}
                        </p>

                        <p>
                            <strong>Found location:</strong>
                            ${esc(foundLocation)}
                        </p>

                        <p>
                            <strong>Status:</strong>
                            ${esc(matchStatus)}
                        </p>

                        ${canClaim ? `

                            <form class="claimForm"
                                  data-match-id="${esc(matchId)}">

                                <div class="mb-2">

                                    <label>Ownership details</label>

                                    <textarea
                                        name="ownershipDetail"
                                        class="form-control"
                                        required
                                        placeholder="Describe how you can prove ownership">
                                    </textarea>

                                </div>

                                <button class="btn btn-primary">
                                    Submit Claim
                                </button>

                                <p class="claimMessage"></p>

                            </form>

                        ` : ""}

                    </div>

                </div>
            `;

        }).join("");


        // Submit claim

        document.querySelectorAll(".claimForm").forEach(form => {

            form.addEventListener("submit", async event => {

                event.preventDefault();

                const matchId = form.dataset.matchId;

                const message =
                    form.querySelector(".claimMessage");

                const body = new URLSearchParams(
                    new FormData(form)
                );

                body.set("matchId", matchId);

                try {

                    const result = await request("/api/claims", {
                        method: "POST",
                        body
                    });

                    message.textContent =
                        result.message || "Claim submitted.";

                    message.className = "claimMessage text-success";

                    form.reset();

                    await loadContacts();

                } catch (error) {

                    message.textContent = error.message;

                    message.className = "claimMessage text-danger";
                }
            });
        });

    } catch (error) {

        container.innerHTML =
            `<p class="text-danger">${esc(error.message)}</p>`;
    }
}


// Refresh matches button

const loadMatchesButton =
    document.getElementById("loadMatches");

if (loadMatchesButton) {
    loadMatchesButton.addEventListener("click", loadMatches);
}


// ============================================
// STUDENT CONTACT DETAILS
// ============================================

async function loadContacts() {

    const container =
        document.getElementById("contactList");

    if (!container) return;

    try {

        const claims = await request("/api/claims");

        if (!claims.length) {

            container.innerHTML =
                "<p>No approved claim contact details available yet.</p>";

            return;
        }

        container.innerHTML = claims.map(claim => {

            const contactName =
                getValue(claim, "contact_name");

            const contactEmail =
                getValue(claim, "contact_email");

            const contactPhone =
                getValue(claim, "contact_phone");

            const lostName =
                getValue(claim, "lost_name");

            const foundName =
                getValue(claim, "found_name");

            const role =
                getValue(claim, "my_role");

            const status =
                getValue(claim, "claim_status");

            const recoveryCode =
                getValue(claim, "recovery_code");

            return `
                <div class="card shadow-sm mb-3">

                    <div class="card-body">

                        <h5 class="card-title">
                            ${esc(lostName)} ↔ ${esc(foundName)}
                        </h5>

                        <p>
                            <strong>Claim Status:</strong>
                            ${esc(status)}
                        </p>

                        <hr>

                        <h6>
                            ${role === "LOSER"
                                ? "Finder Contact Details"
                                : "Lost Item Owner Contact Details"}
                        </h6>

                        <p>
                            <strong>Name:</strong>
                            ${esc(contactName || "Not available")}
                        </p>

                        <p>
                            <strong>Email:</strong>

                            ${contactEmail
                                ? `<a href="mailto:${esc(contactEmail)}">${esc(contactEmail)}</a>`
                                : "Not available"}
                        </p>

                        <p>
                            <strong>Phone:</strong>

                            ${contactPhone
                                ? `<a href="tel:${esc(contactPhone)}">${esc(contactPhone)}</a>`
                                : "Not available"}
                        </p>

                        ${recoveryCode ? `

                            <p>
                                <strong>Recovery Code:</strong>
                                ${esc(recoveryCode)}
                            </p>

                        ` : ""}

                    </div>

                </div>
            `;

        }).join("");

    } catch (error) {

        container.innerHTML =
            `<p class="text-danger">${esc(error.message)}</p>`;
    }
}


// ============================================
// ADMIN - LOAD FOUND REPORTS
// ============================================

async function loadAdminFound() {

    const container =
        document.getElementById("adminFoundList");

    if (!container) return;

    try {

        const reports =
            await request("/api/admin/found-reports");

        if (!reports.length) {

            container.innerHTML =
                "<p>No pending found reports.</p>";

            return;
        }

        container.innerHTML = reports.map(item => {

            const itemId =
                Number(getValue(item, "item_id", "itemId"));

            const itemName =
                getValue(item, "item_name", "itemName");

            const category =
                getValue(item, "category");

            const description =
                getValue(item, "description");

            const location =
                getValue(item, "location");

            const itemDate =
                getValue(item, "item_date", "itemDate");

            const fullName =
                getValue(item, "full_name", "fullName");

            const email =
                getValue(item, "email");

            const phone =
                getValue(item, "phone");

            if (!Number.isInteger(itemId) || itemId <= 0) {
                return "";
            }

            return `
                <div class="card mb-3">

                    <div class="card-body">

                        <h5>${esc(itemName)}</h5>

                        <p>
                            <strong>Category:</strong>
                            ${esc(category)}
                        </p>

                        <p>
                            <strong>Description:</strong>
                            ${esc(description)}
                        </p>

                        <p>
                            <strong>Location:</strong>
                            ${esc(location)}
                        </p>

                        <p>
                            <strong>Date:</strong>
                            ${esc(itemDate)}
                        </p>

                        <p>
                            <strong>Reported by:</strong>
                            ${esc(fullName)}
                        </p>

                        <p>
                            <strong>Email:</strong>
                            ${esc(email)}
                        </p>

                        <p>
                            <strong>Phone:</strong>
                            ${esc(phone)}
                        </p>

                        <button class="btn btn-success"
                            onclick="reviewFound(${itemId}, 'APPROVED')">
                            Approve
                        </button>

                        <button class="btn btn-danger"
                            onclick="reviewFound(${itemId}, 'REJECTED')">
                            Reject
                        </button>

                    </div>

                </div>
            `;

        }).join("");

    } catch (error) {

        container.innerHTML =
            `<p class="text-danger">${esc(error.message)}</p>`;
    }
}


// ============================================
// ADMIN - APPROVE OR REJECT FOUND REPORT
// ============================================

async function reviewFound(itemId, status) {

    if (!Number.isInteger(Number(itemId)) || Number(itemId) <= 0) {

        alert("Invalid item ID.");

        return;
    }

    try {

        const body = new URLSearchParams();

        body.set("itemId", itemId);

        body.set("status", status);

        const result = await request(
            "/api/admin/found-reports",
            {
                method: "POST",
                body
            }
        );

        alert(result.message || "Report updated.");

        await loadAdminFound();

        await loadAdminClaims();

        await loadItems("", "", "dashItems");

        await loadMatches();

    } catch (error) {

        alert(error.message);
    }
}


// ============================================
// ADMIN - LOAD CLAIMS
// ============================================

async function loadAdminClaims() {

    const container =
        document.getElementById("adminClaimsList");

    if (!container) return;

    try {

        const claims =
            await request("/api/admin/claims");

        if (!claims.length) {

            container.innerHTML =
                "<p>No claims available.</p>";

            return;
        }

        container.innerHTML = claims.map(claim => {

            const claimId =
                Number(getValue(claim, "claim_id", "claimId"));

            const claimant =
                getValue(claim, "claimant", "claimantName");

            const lostName =
                getValue(claim, "lost_name", "lostName");

            const foundName =
                getValue(claim, "found_name", "foundName");

            const finder =
                getValue(claim, "finder_name", "finderName");

            const ownership =
                getValue(claim, "ownership_detail", "ownershipDetail");

            const status =
                getValue(claim, "claim_status", "claimStatus");

            const ownerEmail =
                getValue(claim, "owner_email", "ownerEmail");

            const finderEmail =
                getValue(claim, "finder_email", "finderEmail");

            const ownerPhone =
                getValue(claim, "owner_phone", "ownerPhone");

            const finderPhone =
                getValue(claim, "finder_phone", "finderPhone");

            if (!Number.isInteger(claimId) || claimId <= 0) {
                return "";
            }

            return `
                <div class="card mb-3">

                    <div class="card-body">

                        <h5>
                            ${esc(lostName)}
                            ↔
                            ${esc(foundName)}
                        </h5>

                        <p>
                            <strong>Claimant:</strong>
                            ${esc(claimant)}
                        </p>

                        <p>
                            <strong>Finder:</strong>
                            ${esc(finder)}
                        </p>

                        <p>
                            <strong>Ownership details:</strong>
                            ${esc(ownership)}
                        </p>

                        <p>
                            <strong>Owner Email:</strong>
                            ${esc(ownerEmail)}
                        </p>

                        <p>
                            <strong>Owner Phone:</strong>
                            ${esc(ownerPhone)}
                        </p>

                        <p>
                            <strong>Finder Email:</strong>
                            ${esc(finderEmail)}
                        </p>

                        <p>
                            <strong>Finder Phone:</strong>
                            ${esc(finderPhone)}
                        </p>

                        <p>
                            <strong>Status:</strong>
                            ${esc(status)}
                        </p>

                        ${status === "PENDING" ? `

                            <button class="btn btn-success"
                                onclick="reviewClaim(${claimId}, 'APPROVED')">
                                Approve
                            </button>

                            <button class="btn btn-danger"
                                onclick="reviewClaim(${claimId}, 'REJECTED')">
                                Reject
                            </button>

                        ` : ""}

                        ${status === "APPROVED" ? `

                            <button class="btn btn-primary"
                                onclick="reviewClaim(${claimId}, 'RETURNED')">
                                Mark Returned
                            </button>

                        ` : ""}

                    </div>

                </div>
            `;

        }).join("");

    } catch (error) {

        container.innerHTML =
            `<p class="text-danger">${esc(error.message)}</p>`;
    }
}


// ============================================
// ADMIN - APPROVE, REJECT OR RETURN CLAIM
// ============================================

async function reviewClaim(claimId, status) {

    if (!Number.isInteger(Number(claimId)) || Number(claimId) <= 0) {

        alert("Invalid claim ID.");

        return;
    }

    if (status === "RETURNED") {

        const confirmed = confirm(
            "Are you sure the item has been returned to its owner?"
        );

        if (!confirmed) return;
    }

    try {

        const body = new URLSearchParams();

        body.set("claimId", claimId);

        body.set("status", status);

        const result = await request(
            "/api/admin/claims",
            {
                method: "POST",
                body
            }
        );

        alert(result.message || "Claim updated successfully.");

        await loadAdminClaims();

        await loadAdminFound();

        await loadItems("", "", "dashItems");

        await loadItems("", "", "itemsList");

        await loadLostItemsForDropdown();

        await loadMatches();

        await loadContacts();

    } catch (error) {

        alert(error.message);
    }
}


// ============================================
// DASHBOARD USER
// ============================================

async function loadDashboard() {

    if (!document.getElementById("studentArea")) return;

    try {

        const user = await request("/api/me");

        const welcome =
            document.getElementById("welcome");

        if (welcome) {

            welcome.textContent =
                "Welcome, " + (user.name || "User");
        }

        const studentArea =
            document.getElementById("studentArea");

        const adminArea =
            document.getElementById("adminArea");


        if (user.role === "ADMIN") {

            if (studentArea) {
                studentArea.classList.add("d-none");
            }

            if (adminArea) {
                adminArea.classList.remove("d-none");
            }

            await loadAdminFound();

            await loadAdminClaims();

        } else {

            if (studentArea) {
                studentArea.classList.remove("d-none");
            }

            if (adminArea) {
                adminArea.classList.add("d-none");
            }

            await loadItems("", "", "dashItems");

            await loadMatches();

            await loadContacts();
        }

    } catch (error) {

        window.location.href = api("/login.html");
    }
}


// ============================================
// INITIAL PAGE LOAD
// ============================================

document.addEventListener("DOMContentLoaded", () => {

    setItemDateLimit();

    if (document.getElementById("studentArea")) {
        loadDashboard();
    }

    if (document.getElementById("itemsList")) {
        loadItems("", "", "itemsList");
    }

});
