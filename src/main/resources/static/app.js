const statusBanner = document.getElementById("status-banner");
const uploadedPath = document.getElementById("uploaded-path");
const jobsOutput = document.getElementById("jobs-output");

function setStatus(message, type = "neutral") {
    statusBanner.textContent = message;
    statusBanner.classList.remove("error", "ok");
    if (type === "error") {
        statusBanner.classList.add("error");
    }
    if (type === "ok") {
        statusBanner.classList.add("ok");
    }
}

async function request(path, options = {}) {
    const response = await fetch(path, {
        credentials: "include",
        headers: {
            ...(options.body instanceof FormData ? {} : { "Content-Type": "application/json" }),
            ...(options.headers || {}),
        },
        ...options,
    });

    let payload = null;
    try {
        payload = await response.json();
    } catch (err) {
        payload = null;
    }

    if (!response.ok || (payload && payload.success === false)) {
        const message = payload?.message || `Request failed: ${response.status}`;
        throw new Error(message);
    }

    return payload;
}

async function handleHealthCheck() {
    try {
        const payload = await request("/api/health");
        setStatus(payload?.message || "API is reachable.", "ok");
    } catch (err) {
        setStatus(err.message, "error");
    }
}

async function handleLogin(event) {
    event.preventDefault();
    const email = document.getElementById("login-email").value.trim();
    const password = document.getElementById("login-password").value;

    try {
        await request("/api/auth/login", {
            method: "POST",
            body: JSON.stringify({ email, password }),
        });
        setStatus("Login successful. JWT cookie set.", "ok");
        await fetchMyJobs();
    } catch (err) {
        setStatus(`Login failed: ${err.message}`, "error");
    }
}

async function handleRegister(event) {
    event.preventDefault();
    const username = document.getElementById("register-username").value.trim();
    const email = document.getElementById("register-email").value.trim();
    const password = document.getElementById("register-password").value;

    try {
        await request("/api/auth/register", {
            method: "POST",
            body: JSON.stringify({ username, email, password }),
        });
        setStatus("Registration successful. You are now authenticated.", "ok");
        await fetchMyJobs();
    } catch (err) {
        setStatus(`Registration failed: ${err.message}`, "error");
    }
}

async function handleLogout() {
    try {
        await request("/api/auth/logout", { method: "POST" });
        setStatus("Logged out.", "ok");
        jobsOutput.textContent = "No jobs loaded.";
    } catch (err) {
        setStatus(`Logout failed: ${err.message}`, "error");
    }
}

async function handleUpload(event) {
    event.preventDefault();
    const fileInput = document.getElementById("upload-file");
    const file = fileInput.files[0];

    if (!file) {
        setStatus("Select a PDF before uploading.", "error");
        return;
    }

    const formData = new FormData();
    formData.append("file", file);

    try {
        const payload = await request("/api/print/upload", {
            method: "POST",
            body: formData,
        });

        const path = payload?.data?.path || "";
        document.getElementById("file-path").value = path;
        uploadedPath.textContent = path ? `Uploaded: ${path}` : "Upload completed, but no path returned.";
        setStatus("File uploaded. You can now submit a print job.", "ok");
    } catch (err) {
        setStatus(`Upload failed: ${err.message}`, "error");
    }
}

async function handleCreateJob(event) {
    event.preventDefault();

    const body = {
        filePath: document.getElementById("file-path").value.trim(),
        printerName: document.getElementById("printer-name").value.trim(),
        copies: Number.parseInt(document.getElementById("copies").value, 10) || 1,
        colorMode: document.getElementById("color-mode").value,
        orientation: document.getElementById("orientation").value,
    };

    if (!body.filePath) {
        setStatus("File path is required to create a print job.", "error");
        return;
    }

    try {
        const payload = await request("/api/print", {
            method: "POST",
            body: JSON.stringify(body),
        });
        const id = payload?.data?.id || "unknown";
        setStatus(`Print job created: ${id}`, "ok");
        await fetchMyJobs();
    } catch (err) {
        setStatus(`Create job failed: ${err.message}`, "error");
    }
}

function renderJobs(jobs) {
    if (!Array.isArray(jobs) || jobs.length === 0) {
        jobsOutput.textContent = "No jobs found for current user.";
        return;
    }

    jobsOutput.innerHTML = "";
    jobs.forEach((job) => {
        const item = document.createElement("article");
        item.className = "job-item";
        item.innerHTML = `
            <p><strong>ID:</strong> ${job.id || "-"}</p>
            <p><strong>File:</strong> ${job.fileName || job.filePath || "-"}</p>
            <p><strong>Printer:</strong> ${job.printerName || "auto"}</p>
            <p><strong>Status:</strong> ${job.status || "pending"}</p>
            <p><strong>Amount:</strong> ${job.amount ?? "-"}</p>
        `;
        jobsOutput.appendChild(item);
    });
}

async function fetchMyJobs() {
    try {
        const payload = await request("/api/print");
        renderJobs(payload?.data || []);
    } catch (err) {
        setStatus(`Fetch jobs failed: ${err.message}`, "error");
    }
}

document.getElementById("health-check").addEventListener("click", handleHealthCheck);
document.getElementById("login-form").addEventListener("submit", handleLogin);
document.getElementById("register-form").addEventListener("submit", handleRegister);
document.getElementById("logout-btn").addEventListener("click", handleLogout);
document.getElementById("upload-form").addEventListener("submit", handleUpload);
document.getElementById("print-job-form").addEventListener("submit", handleCreateJob);
document.getElementById("refresh-jobs").addEventListener("click", fetchMyJobs);
