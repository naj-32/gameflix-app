let token = sessionStorage.getItem("gameflixToken") || "";
let adminGameList = [];

const $ = id => document.getElementById(id);

function notify(message) {
    $("message").textContent = message;
}

function escapeHtml(value) {
    return String(value ?? "")
        .replace(/&/g, "&amp;")
        .replace(/</g, "&lt;")
        .replace(/>/g, "&gt;")
        .replace(/"/g, "&quot;")
        .replace(/'/g, "&#39;");
}

function safeImage(url) {
    try {
        const parsed = new URL(url);
        return parsed.protocol === "https:"
            ? escapeHtml(parsed.href) : "";
    } catch {
        return "";
    }
}

async function api(path, method = "GET", body) {
    const headers = {
        "Content-Type": "application/json"
    };

    if (token) {
        headers.Authorization = "Bearer " + token;
    }

    const response = await fetch(path, {
        method,
        headers,
        body: body === undefined
            ? undefined : JSON.stringify(body)
    });

    const text = await response.text();
    let data;

    try {
        data = JSON.parse(text);
    } catch {
        data = text;
    }

    if (!response.ok) {
        if (response.status === 401 && token) {
            logout();
        }

        throw new Error(
            data?.message || data?.error ||
            (typeof data === "string" && data) ||
            "Request failed: " + response.status
        );
    }

    return data;
}

async function attempt(action) {
    try {
        await action();
    } catch (error) {
        notify(error.message);
    }
}

function isAdmin() {
    try {
        const payload = token.split(".")[1]
            .replace(/-/g, "+")
            .replace(/_/g, "/");

        return JSON.parse(atob(payload)).role === "ADMIN";
    } catch {
        return false;
    }
}

function updateNavigation() {
    $("loginNav").hidden = !!token;
    $("logoutNav").hidden = !token;
    $("adminNav").hidden = !isAdmin();
}

function showPage(name) {
    notify("");

    if (["profile", "admin"].includes(name) && !token) {
        name = "login";
    }

    if (name === "admin" && !isAdmin()) {
        name = "catalog";
    }

    document.querySelectorAll(".page").forEach(page => {
        page.hidden = page.id !== name;
    });

    if (name === "catalog") loadGames();
    if (name === "profile") loadProfile();
    if (name === "subscription") loadSubscription();
    if (name === "admin") loadAdmin();

    window.scrollTo(0, 0);
}

async function loadGames() {
    await attempt(async () => {
        const params = new URLSearchParams();

        if ($("search").value.trim()) {
            params.set("search", $("search").value.trim());
        }

        if ($("genre").value) {
            params.set("genre", $("genre").value);
        }

        const games = await api("/api/games?" + params);

        $("gameGrid").innerHTML = games.length
            ? games.map(game => `
                <article class="game-card">
                    <img src="${safeImage(game.imageUrl)}"
                         alt="${escapeHtml(game.title)}"
                         loading="lazy">
                    <div class="game-info">
                        <span class="genre-tag">
                            ${escapeHtml(game.genre)}
                        </span>
                        <h3>${escapeHtml(game.title)}</h3>
                        <p>${escapeHtml(game.platform)}</p>
                        <button onclick="viewGame(${Number(game.id)})">
                            View Details
                        </button>
                    </div>
                </article>
            `).join("")
            : "<p>No matching games found.</p>";
    });
}

async function viewGame(id) {
    await attempt(async () => {
        const game = await api("/api/games/" + id);

        $("gameDetails").innerHTML = `
            <img src="${safeImage(game.imageUrl)}"
                 alt="${escapeHtml(game.title)}">
            <h2>${escapeHtml(game.title)}</h2>
            <p>${escapeHtml(game.description)}</p>
            <p>Genre: ${escapeHtml(game.genre)}</p>
            <p>Developer: ${escapeHtml(game.developer)}</p>
            <p>Platform: ${escapeHtml(game.platform)}</p>
        `;

        $("gameDialog").showModal();
    });
}

$("registerForm").addEventListener("submit", event => {
    event.preventDefault();

    attempt(async () => {
        await api("/api/auth/register", "POST", {
            email: $("registerEmail").value,
            password: $("registerPassword").value
        });

        $("loginEmail").value = $("registerEmail").value;
        $("registerForm").reset();

        showPage("login");
        notify("Account created! You can now sign in.");
    });
});

$("loginForm").addEventListener("submit", event => {
    event.preventDefault();

    attempt(async () => {
        const result = await api("/api/auth/login", "POST", {
            email: $("loginEmail").value,
            password: $("loginPassword").value
        });

        token = result.token;
        sessionStorage.setItem("gameflixToken", token);

        $("loginForm").reset();
        updateNavigation();
        showPage("catalog");
        notify("Welcome to GameFlix!");
    });
});

function logout() {
    token = "";
    sessionStorage.removeItem("gameflixToken");

    $("adminUsers").textContent = "";
    $("adminSubscriptions").textContent = "";
    $("profileEmail").textContent = "";
    $("displayName").value = "";
    $("currentPlan").textContent =
        "Sign in to manage your subscription.";

    updateNavigation();
    showPage("catalog");
}

async function loadProfile() {
    await attempt(async () => {
        const user = await api("/api/users/me");

        $("profileEmail").textContent = "Email: " + user.email;
        $("displayName").value = user.displayName || "";
    });
}

$("profileForm").addEventListener("submit", event => {
    event.preventDefault();

    attempt(async () => {
        await api("/api/users/me", "PUT", {
            displayName: $("displayName").value
        });

        notify("Profile updated successfully.");
    });
});

async function loadSubscription() {
    if (!token) {
        $("currentPlan").textContent =
            "Sign in to manage your subscription.";
        return;
    }

    await attempt(async () => {
        const subscription = await api("/api/subscriptions");

        $("currentPlan").textContent =
            subscription.status === "NONE"
                ? "You do not have a subscription yet."
                : "Current plan: " + subscription.plan +
                " | Status: " + subscription.status;
    });
}

async function selectPlan(plan) {
    if (!token) {
        showPage("login");
        notify("Please sign in first.");
        return;
    }

    await attempt(async () => {
        const current = await api("/api/subscriptions");

        await api(
            "/api/subscriptions",
            current.status === "ACTIVE" ? "PUT" : "POST",
            { plan }
        );

        await loadSubscription();
        notify(plan + " membership selected successfully.");
    });
}

async function cancelPlan() {
    if (!token) {
        showPage("login");
        return;
    }

    if (!confirm("Cancel your subscription?")) return;

    await attempt(async () => {
        await api("/api/subscriptions", "DELETE");
        await loadSubscription();
        notify("Subscription cancelled.");
    });
}

async function loadAdmin() {
    await attempt(async () => {
        adminGameList = await api("/api/games");

        $("adminGames").innerHTML = adminGameList.map(game => `
            <div class="data-row">
                <span>${escapeHtml(game.title)}</span>
                <button onclick="editGame(${Number(game.id)})">
                    Edit
                </button>
                <button class="danger"
                        onclick="deleteGame(${Number(game.id)})">
                    Delete
                </button>
            </div>
        `).join("");

        const users = await api("/api/admin/users");

        $("adminUsers").innerHTML = users.map(user => `
            <div class="data-row">
                <span>${escapeHtml(user.email)}</span>
                <span>${escapeHtml(user.role)}</span>
            </div>
        `).join("");

        const subscriptions =
            await api("/api/admin/subscriptions");

        $("adminSubscriptions").innerHTML =
            subscriptions.map(subscription => `
                <div class="data-row">
                    <span>User #${Number(subscription.userId)}</span>
                    <span>${escapeHtml(subscription.plan)}</span>
                    <span>${escapeHtml(subscription.status)}</span>
                    <button class="danger"
                        onclick="adminCancel(${Number(subscription.id)})">
                        Cancel
                    </button>
                </div>
            `).join("") || "<p>No subscriptions yet.</p>";
    });
}

function editGame(id) {
    const game = adminGameList.find(game => game.id === id);
    if (!game) return;

    $("gameId").value = game.id;
    $("gameTitle").value = game.title;
    $("gameGenre").value = game.genre;
    $("gameDeveloper").value = game.developer || "";
    $("gamePlatform").value = game.platform || "";
    $("gameImage").value = game.imageUrl || "";
    $("gameDescription").value = game.description || "";

    $("gameForm").scrollIntoView({ behavior: "smooth" });
}

function clearGameForm() {
    $("gameForm").reset();
    $("gameId").value = "";
}

$("gameForm").addEventListener("submit", event => {
    event.preventDefault();

    attempt(async () => {
        const id = $("gameId").value;

        const game = {
            title: $("gameTitle").value,
            genre: $("gameGenre").value,
            developer: $("gameDeveloper").value,
            platform: $("gamePlatform").value,
            imageUrl: $("gameImage").value,
            description: $("gameDescription").value
        };

        await api(
            "/api/admin/games" + (id ? "/" + id : ""),
            id ? "PUT" : "POST",
            game
        );

        clearGameForm();
        await loadAdmin();
        notify(id ? "Game updated." : "Game added.");
    });
});

async function deleteGame(id) {
    if (!confirm("Remove this game from the catalog?")) return;

    await attempt(async () => {
        await api("/api/admin/games/" + id, "DELETE");
        await loadAdmin();
        notify("Game removed.");
    });
}

async function adminCancel(id) {
    if (!confirm("Cancel this user's subscription?")) return;

    await attempt(async () => {
        await api(
            "/api/admin/subscriptions/" + id + "/cancel",
            "PUT"
        );

        await loadAdmin();
        notify("User subscription cancelled.");
    });
}

$("genre").addEventListener("change", loadGames);

$("search").addEventListener("keydown", event => {
    if (event.key === "Enter") loadGames();
});

updateNavigation();
loadGames();

function goHome() {
    $("search").value = "";
    $("genre").value = "";
    showPage("catalog");
}