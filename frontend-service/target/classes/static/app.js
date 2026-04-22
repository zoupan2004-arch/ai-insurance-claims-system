const appState = {
    userId: null,
    token: null,
    username: null,
    realName: null,
    lastReferences: []
};

const baseUrl = window.location.port === "8085" ? "http://localhost:8080" : window.location.origin;

function ensureLogin() {
    if (!appState.userId) {
        showToast("请先注册或登录", "error");
        return false;
    }
    return true;
}

async function registerUser() {
    const payload = {
        username: valueOf("username"),
        password: valueOf("password"),
        realName: valueOf("realName"),
        phone: valueOf("phone")
    };
    const result = await postJson("/api/users/register", payload);
    renderMessageCard("userInfo", {
        title: "注册成功",
        lines: [
            `用户编号：${result.userId}`,
            `用户名：${result.username}`,
            "现在可以直接点击“登录”进入系统。"
        ]
    });
    showToast("注册成功", "success");
}

async function loginUser() {
    const payload = {
        username: valueOf("username"),
        password: valueOf("password")
    };
    const result = await postJson("/api/users/login", payload);
    appState.userId = result.userId;
    appState.token = result.token;
    appState.username = result.username;
    appState.realName = result.realName;

    renderMessageCard("userInfo", {
        title: "登录成功",
        lines: [
            `欢迎你，${result.realName || result.username}`,
            `用户编号：${result.userId}`,
            `Token 存储方式：${formatTokenStorage(result.tokenStorage)}`
        ]
    });
    setPill("chatMeta", `当前用户：${result.realName || result.username}`);
    showToast("登录成功", "success");
}

async function submitClaim() {
    if (!ensureLogin()) {
        return;
    }

    const payload = {
        userId: appState.userId,
        policyNo: valueOf("policyNo"),
        claimType: valueOf("claimType"),
        amount: Number(valueOf("amount")),
        description: valueOf("description")
    };

    if (!payload.policyNo || !payload.claimType || !payload.description || !payload.amount || payload.amount <= 0) {
        renderMessageCard("summary", {
            title: "提交前请完善信息",
            lines: [
                "请填写保单号、理赔类型、理赔金额和事故描述。",
                "理赔金额必须大于 0。"
            ]
        });
        showToast("请先完善理赔信息", "error");
        return;
    }

    try {
        const result = await postJson("/api/claims", payload);
        renderMessageCard("summary", {
            title: "理赔申请提交成功",
            lines: [
                `理赔单号：#${result.id}`,
                `理赔类型：${result.claimType}`,
                `当前状态：${formatClaimStatus(result.status)}`,
                `AI 建议：${result.aiSuggestion || "暂无"}`
            ]
        });
        showToast("理赔申请提交成功", "success");
        await loadClaims();
    } catch (error) {
        renderMessageCard("summary", {
            title: "理赔申请提交失败",
            lines: [
                error.message || "当前服务暂时不可用，请稍后再试。",
                "建议检查理赔信息是否填写完整，或稍等几秒后重新提交。"
            ]
        });
    }
}

async function loadClaims() {
    if (!ensureLogin()) {
        return;
    }
    const response = await fetch(`${baseUrl}/api/claims?userId=${appState.userId}`);
    const data = await response.json();
    const html = data.map(item => `
        <div class="list-item">
            <strong>理赔单 #${item.id}</strong> - ${escapeHtml(item.claimType)} - ${escapeHtml(formatClaimStatus(item.status))}<br>
            <span class="muted">保单号：${escapeHtml(item.policyNo)} | 金额：${item.amount}</span><br>
            <span>${escapeHtml(item.description)}</span><br>
            <span class="muted">AI建议：${escapeHtml(item.aiSuggestion || "暂无")}</span>
        </div>
    `).join("");
    document.getElementById("claims").innerHTML = html || "<div class='muted'>暂无理赔记录</div>";
}

async function loadSummary() {
    const response = await fetch(`${baseUrl}/api/claims/dashboard/summary`);
    const data = await response.json();
    renderMessageCard("summary", {
        title: "统计概览",
        lines: [
            `理赔总数：${data.totalClaims ?? 0}`,
            `已提交：${data.submitted ?? 0}`,
            `审核中：${data.reviewing ?? 0}`,
            `已通过：${data.approved ?? 0}`,
            `已拒绝：${data.rejected ?? 0}`,
            `累计金额：${data.totalAmount ?? 0}`
        ]
    });
}

async function sendChat() {
    if (!ensureLogin()) {
        return;
    }
    const payload = {
        userId: appState.userId,
        message: valueOf("chatMessage")
    };
    if (!payload.message) {
        showToast("请输入问题", "error");
        return;
    }
    const result = await postJson("/api/chat/message", payload);
    document.getElementById("chatMessage").value = "";
    appState.lastReferences = result.references || [];
    renderReferences(appState.lastReferences);
    setPill("chatMeta", result.llmEnabled ? "千问模型已启用" : "当前为知识库降级模式");
    await loadChatHistory();
}

async function loadChatHistory() {
    if (!ensureLogin()) {
        return;
    }
    const response = await fetch(`${baseUrl}/api/chat/history?userId=${appState.userId}`);
    const data = await response.json();
    const html = data.map(item => `
        <div class="chat-item ${item.role === "assistant" ? "assistant" : "user"}">
            <strong>${item.role === "assistant" ? "AI客服" : "用户"}</strong><br>
            <div class="chat-content">${formatMultiline(item.content)}</div>
        </div>
    `).join("");
    document.getElementById("chatHistory").innerHTML = html || "<div class='muted'>暂无聊天记录</div>";
}

async function rebuildKnowledgeBase() {
    try {
        setPill("kbStatus", "知识库重建中...");
        const result = await postJson("/api/chat/knowledge/reindex", {});
        renderMessageCard("kbResult", {
            title: result.success ? "知识库重建完成" : "知识库尚未完成向量化",
            lines: [
                `文档切片数量：${result.chunkCount ?? 0}`,
                result.indexSize !== undefined ? `索引条目数量：${result.indexSize}` : null,
                result.message || "请检查模型配置后重试。"
            ].filter(Boolean)
        });
        setPill("kbStatus", result.success ? "知识库已就绪" : "知识库待向量化");
        showToast(result.success ? "知识库重建完成" : "知识库尚未完成向量化", result.success ? "success" : "error");
    } catch (error) {
        setPill("kbStatus", "知识库重建失败");
    }
}

function clearReferencePanel() {
    appState.lastReferences = [];
    renderReferences([]);
    setPill("chatMeta", appState.realName ? `当前用户：${appState.realName}` : "等待对话");
}

function renderReferences(references) {
    const html = (references || []).map((item, index) => `
        <div class="list-item">
            <strong>参考 ${index + 1}</strong><br>
            <span>${escapeHtml(item.title || "未命名资料")}</span><br>
            <span class="muted">来源：${escapeHtml(item.source || "知识库文档")} | 相似度：${formatScore(item.score)}</span>
        </div>
    `).join("");
    document.getElementById("references").innerHTML = html || "<div class='muted'>当前暂无参考依据</div>";
}

async function postJson(path, payload) {
    const response = await fetch(`${baseUrl}${path}`, {
        method: "POST",
        headers: {
            "Content-Type": "application/json"
        },
        body: JSON.stringify(payload)
    });

    const data = await response.json();
    if (!response.ok) {
        const message = data.message || "请求失败";
        showToast(message, "error");
        throw new Error(message);
    }
    return data;
}

function renderMessageCard(id, config) {
    const lines = (config.lines || []).map(line => `<div class="message-line">${escapeHtml(line)}</div>`).join("");
    document.getElementById(id).innerHTML = `
        <div class="message-card">
            <div class="message-title">${escapeHtml(config.title || "操作结果")}</div>
            ${lines}
        </div>
    `;
}

function setPill(id, text) {
    document.getElementById(id).textContent = text;
}

function formatClaimStatus(status) {
    const map = {
        SUBMITTED: "已提交",
        REVIEWING: "审核中",
        SUPPLEMENT_REQUIRED: "待补件",
        APPROVED: "已通过",
        REJECTED: "已拒绝"
    };
    return map[status] || status || "未知";
}

function formatTokenStorage(storage) {
    if (storage === "MEMORY_FALLBACK") {
        return "本地内存兜底";
    }
    if (storage === "REDIS") {
        return "Redis";
    }
    return storage || "未知";
}

function formatScore(score) {
    if (score === undefined || score === null || Number.isNaN(Number(score))) {
        return "暂无";
    }
    return Number(score).toFixed(4);
}

function valueOf(id) {
    return document.getElementById(id).value.trim();
}

function escapeHtml(text) {
    return String(text)
        .replace(/&/g, "&amp;")
        .replace(/</g, "&lt;")
        .replace(/>/g, "&gt;")
        .replace(/\"/g, "&quot;")
        .replace(/'/g, "&#39;");
}

function formatMultiline(text) {
    return escapeHtml(text).replace(/\n/g, "<br>");
}

function showToast(message, type) {
    const toast = document.createElement("div");
    toast.className = `toast toast-${type || "success"}`;
    toast.textContent = message;
    document.body.appendChild(toast);
    setTimeout(() => toast.classList.add("show"), 10);
    setTimeout(() => {
        toast.classList.remove("show");
        setTimeout(() => toast.remove(), 300);
    }, 2200);
}
