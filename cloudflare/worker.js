const RELEASE_INFO = {
  appName: "CampusMind",
  packageId: "com.aistudio.campusmindai.kqvtxm",
  versionName: "1.3.0",
  versionCode: 4,
  minSdk: 24,
  targetSdk: 37,
  apkFileName: "CampusMind-v1.3.0-debug.apk",
  apkSizeBytes: 34478558,
  apkSizeLabel: "32.9 MB",
  sha256: "ea2483db695f39dcef0be283587e565b17c8e9f6a089a6d56e851169039766e2",
  githubRepo: "https://github.com/Krishpatil16/StudtMitraAi",
  githubReleaseUrl: "https://github.com/Krishpatil16/StudtMitraAi/releases/tag/v1.3.0",
  githubApkUrl: "https://github.com/Krishpatil16/StudtMitraAi/releases/download/v1.3.0/CampusMind-v1.3.0-debug.apk",
};

const GOOGLE_WEB_CLIENT_ID = "433471668910-gg0bpg2s50plbuggrqphertnn39mfd3l.apps.googleusercontent.com";
const SESSION_TTL_MS = 90 * 24 * 60 * 60 * 1000;
const ALLOWED_AI_MODELS = new Set([
  "@cf/google/gemma-4-26b-a4b-it",
  "@cf/meta/llama-3.3-70b-instruct-fp8-fast",
  "@cf/zai-org/glm-4.7-flash",
  "@cf/qwen/qwen2.5-coder-32b-instruct",
  "@cf/mistralai/mistral-small-3.1-24b-instruct",
]);
const DEFAULT_AI_MODEL = "@cf/google/gemma-4-26b-a4b-it";
const FALLBACK_AI_MODEL = "@cf/zai-org/glm-4.7-flash";

function securityHeaders(extra = {}) {
  return {
    "X-Content-Type-Options": "nosniff",
    "Referrer-Policy": "strict-origin-when-cross-origin",
    ...extra,
  };
}

function jsonResponse(data, status = 200, extraHeaders = {}) {
  return Response.json(data, {
    status,
    headers: securityHeaders({
      "Cache-Control": "no-store",
      ...extraHeaders,
    }),
  });
}

function renderLandingHtml(origin) {
  const apkDirectUrl = `${origin}/${RELEASE_INFO.apkFileName}`;
  const manifestUrl = `${origin}/latest.json`;
  return `<!doctype html>
<html lang="en">
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1" />
  <title>CampusMind v${RELEASE_INFO.versionName} — AI Study Partner Android App</title>
  <meta name="description" content="Download CampusMind v${RELEASE_INFO.versionName} Android APK — Powered by Cloudflare D1 & Workers AI, 6 AI Personas, PDF Q&A, AI Studio & Study Planner." />
  <link rel="preconnect" href="https://fonts.googleapis.com" />
  <link rel="preconnect" href="https://fonts.gstatic.com" crossorigin />
  <link href="https://fonts.googleapis.com/css2?family=JetBrains+Mono:wght@500;600&family=Plus+Jakarta+Sans:wght@400;500;600;700;800&family=Space+Grotesk:wght@600;700&display=swap" rel="stylesheet" />
  <style>
    :root { --bg: #F7F6FE; --surface: #FFFFFF; --surface-muted: #ECE9FB; --border: #E6E2F8; --text: #1F1C3A; --muted: #6B678A; --purple: #7554F9; --purple-dark: #6240F0; --purple-light: #9175FF; --mint-bg: #E3F9EC; --mint-fg: #15803D; --amber-bg: #FEF7DB; --amber-fg: #B45309; --blue-bg: #E6F0FF; --blue-fg: #2563EB; --peach-bg: #FFEDE0; --peach-fg: #EA580C; --pink-bg: #F6E8FF; --pink-fg: #9333EA; }
    * { box-sizing: border-box; }
    body { margin: 0; background: var(--bg); color: var(--text); font-family: "Plus Jakarta Sans", system-ui, -apple-system, sans-serif; line-height: 1.55; }
    .container { max-width: 1040px; margin: 0 auto; padding: 24px 18px 64px; }
    .topbar { display: flex; align-items: center; justify-content: space-between; gap: 12px; margin-bottom: 22px; flex-wrap: wrap; }
    .brand { display: flex; align-items: center; gap: 12px; }
    .brand-icon { width: 44px; height: 44px; border-radius: 14px; background: linear-gradient(135deg, var(--purple-light), var(--purple), var(--purple-dark)); color: #fff; display: grid; place-items: center; font-family: "Space Grotesk", sans-serif; font-weight: 700; font-size: 19px; box-shadow: 0 8px 20px rgba(117, 84, 249, 0.28); }
    .brand h1 { margin: 0; font-family: "Space Grotesk", sans-serif; font-size: 20px; font-weight: 700; letter-spacing: -0.02em; }
    .brand span { display: block; font-size: 12px; color: var(--muted); font-weight: 600; }
    .pill-row { display: flex; gap: 8px; flex-wrap: wrap; align-items: center; }
    .pill { display: inline-flex; align-items: center; gap: 6px; padding: 6px 12px; border-radius: 999px; font-size: 12px; font-weight: 700; background: var(--surface); border: 1px solid var(--border); color: var(--text); text-decoration: none; }
    .pill.mint { background: var(--mint-bg); color: var(--mint-fg); border-color: transparent; }
    .hero { background: linear-gradient(125deg, #8C6EFF 0%, #7554F9 52%, #5B3FD9 100%); border-radius: 24px; padding: 32px 28px; color: #fff; box-shadow: 0 20px 45px rgba(91, 63, 217, 0.24); display: grid; grid-template-columns: 1.35fr 0.9fr; gap: 24px; align-items: center; }
    @media (max-width: 780px) { .hero { grid-template-columns: 1fr; padding: 24px 20px; } }
    .hero h2 { margin: 0 0 10px; font-family: "Space Grotesk", sans-serif; font-size: clamp(26px, 4vw, 36px); line-height: 1.15; }
    .hero p { margin: 0 0 20px; color: rgba(255, 255, 255, 0.92); font-size: 15px; max-width: 560px; }
    .cta-group { display: flex; flex-wrap: wrap; gap: 10px; align-items: center; }
    .btn-primary { display: inline-flex; align-items: center; gap: 8px; background: #fff; color: var(--purple-dark); padding: 13px 20px; border-radius: 14px; font-weight: 800; font-size: 15px; text-decoration: none; box-shadow: 0 8px 18px rgba(15, 23, 42, 0.14); }
    .btn-secondary { display: inline-flex; align-items: center; gap: 8px; background: rgba(255, 255, 255, 0.15); color: #fff; border: 1px solid rgba(255, 255, 255, 0.35); padding: 12px 16px; border-radius: 14px; font-weight: 700; font-size: 14px; text-decoration: none; cursor: pointer; }
    .release-box { background: rgba(17, 14, 42, 0.28); border: 1px solid rgba(255, 255, 255, 0.22); border-radius: 18px; padding: 18px; backdrop-filter: blur(8px); }
    .release-row { display: flex; justify-content: space-between; gap: 10px; font-size: 13px; padding: 6px 0; border-bottom: 1px solid rgba(255, 255, 255, 0.12); }
    .release-row:last-child { border-bottom: none; }
    .release-row span { color: rgba(255, 255, 255, 0.78); }
    .release-row strong { font-family: "JetBrains Mono", monospace; font-size: 12px; }
    .section-title { margin: 28px 0 12px; font-family: "Space Grotesk", sans-serif; font-size: 20px; font-weight: 700; }
    .grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(230px, 1fr)); gap: 14px; }
    .card { background: var(--surface); border: 1px solid var(--border); border-radius: 18px; padding: 18px; box-shadow: 0 2px 8px rgba(31, 28, 58, 0.03); }
    .badge { display: inline-block; padding: 4px 10px; border-radius: 10px; font-size: 12px; font-weight: 700; margin-bottom: 10px; }
    .b-lav { background: var(--surface-muted); color: var(--purple-dark); }
    .b-blue { background: var(--blue-bg); color: var(--blue-fg); }
    .b-mint { background: var(--mint-bg); color: var(--mint-fg); }
    .b-amber { background: var(--amber-bg); color: var(--amber-fg); }
    .b-peach { background: var(--peach-bg); color: var(--peach-fg); }
    .b-pink { background: var(--pink-bg); color: var(--pink-fg); }
    .card h3 { margin: 0 0 6px; font-size: 16px; }
    .card p { margin: 0; font-size: 13.5px; color: var(--muted); }
    .mono-box { margin-top: 10px; background: #14182B; color: #E6E9FA; font-family: "JetBrains Mono", monospace; font-size: 12px; padding: 12px 14px; border-radius: 12px; overflow-x: auto; display: flex; justify-content: space-between; align-items: center; gap: 10px; }
    .copy-btn { background: var(--purple); color: #fff; border: none; border-radius: 8px; padding: 6px 10px; font-size: 12px; font-weight: 700; cursor: pointer; white-space: nowrap; }
    .steps { margin: 0; padding-left: 20px; color: var(--muted); font-size: 14px; }
    .steps li { margin-bottom: 6px; }
    footer { margin-top: 34px; padding-top: 18px; border-top: 1px solid var(--border); display: flex; justify-content: space-between; flex-wrap: wrap; gap: 12px; font-size: 13px; color: var(--muted); }
    footer a { color: var(--purple-dark); text-decoration: none; font-weight: 600; }
  </style>
</head>
<body>
  <div class="container">
    <div class="topbar">
      <div class="brand">
        <div class="brand-icon">CM</div>
        <div><h1>CampusMind</h1><span>Cloudflare D1 + Workers AI Study Companion</span></div>
      </div>
      <div class="pill-row">
        <span class="pill mint">Cloudflare D1 + Workers AI</span>
        <a class="pill" href="${manifestUrl}">latest.json</a>
        <a class="pill" href="${RELEASE_INFO.githubRepo}" target="_blank" rel="noopener">GitHub Repo</a>
      </div>
    </div>
    <section class="hero">
      <div>
        <h2>Your Smart College AI Partner, Now on v${RELEASE_INFO.versionName}</h2>
        <p>Powered by free Cloudflare D1 cloud database &amp; Workers AI fallback — zero Firebase token errors! Includes Google/Email/Guest sign-in, 6 AI tutors, citation-backed PDF Q&amp;A, AI Studio, Study Planner &amp; persistent memory.</p>
        <div class="cta-group">
          <a class="btn-primary" href="${apkDirectUrl}" download="${RELEASE_INFO.apkFileName}">Download Android APK (${RELEASE_INFO.apkSizeLabel})</a>
          <button class="btn-secondary" type="button" onclick="copyText('${apkDirectUrl}', this)">Copy Live APK Link</button>
          <a class="btn-secondary" href="${RELEASE_INFO.githubReleaseUrl}" target="_blank" rel="noopener">Release Notes</a>
        </div>
      </div>
      <div class="release-box">
        <div class="release-row"><span>Version</span><strong>v${RELEASE_INFO.versionName} (Build ${RELEASE_INFO.versionCode})</strong></div>
        <div class="release-row"><span>Database</span><strong>Cloudflare D1 (Free)</strong></div>
        <div class="release-row"><span>Android Support</span><strong>Android 7.0+ (API ${RELEASE_INFO.minSdk}–${RELEASE_INFO.targetSdk})</strong></div>
        <div class="release-row"><span>File Size</span><strong>${RELEASE_INFO.apkSizeLabel}</strong></div>
        <div class="release-row"><span>Package ID</span><strong>${RELEASE_INFO.packageId}</strong></div>
      </div>
    </section>
    <h2 class="section-title">What's New in v${RELEASE_INFO.versionName}</h2>
    <div class="grid">
      <div class="card"><span class="badge b-mint">Free Database</span><h3>Migrated to Cloudflare D1</h3><p>All profiles, chats, memories, PDFs, subjects, quizzes, flashcards &amp; activity now sync to free Cloudflare D1 — completely fixing Firebase token invalid errors.</p></div>
      <div class="card"><span class="badge b-lav">Zero-Key Auth &amp; AI</span><h3>Email, Google &amp; 1-Tap Student Sign-In</h3><p>Sign in with Email/Password, Google, or 1-tap Guest access, plus automatic Cloudflare Workers AI fallback whenever Firebase AI App Check is unavailable.</p></div>
      <div class="card"><span class="badge b-blue">UX &amp; Models</span><h3>1-Tap Presets &amp; Live Quiz Sync</h3><p>Quick model presets in Settings, configurable 5/10/15 MCQs and 6/10/12 Flashcards, Dashboard shortcuts, and visual clipboard feedback.</p></div>
    </div>
    <h2 class="section-title">Install Guide &amp; Checksum</h2>
    <div class="card">
      <ol class="steps">
        <li>Tap <strong>Download Android APK</strong> above to download <code>${RELEASE_INFO.apkFileName}</code>.</li>
        <li>Open the downloaded file on your Android phone and allow <em>Install unknown apps</em> if prompted.</li>
        <li>Sign in with <strong>Quick Student Access</strong>, <strong>Email</strong>, or <strong>Google</strong> — your data syncs directly to Cloudflare D1.</li>
      </ol>
      <div class="mono-box"><span>SHA-256: ${RELEASE_INFO.sha256}</span><button class="copy-btn" type="button" onclick="copyText('${RELEASE_INFO.sha256}', this)">Copy SHA-256</button></div>
    </div>
    <footer>
      <span>CampusMind v${RELEASE_INFO.versionName} • Powered by Cloudflare Workers, D1 &amp; Workers AI</span>
      <span><a href="${apkDirectUrl}">Direct APK</a> · <a href="${manifestUrl}">JSON Manifest</a> · <a href="${RELEASE_INFO.githubReleaseUrl}" target="_blank" rel="noopener">GitHub Release</a></span>
    </footer>
  </div>
  <script>
    async function copyText(value, btn) {
      const original = btn.textContent;
      try { await navigator.clipboard.writeText(value); btn.textContent = "Copied!"; } catch { btn.textContent = "Copy failed"; }
      setTimeout(() => { btn.textContent = original; }, 1600);
    }
  </script>
</body>
</html>`;
}

function bytesToHex(bytes) {
  return Array.from(bytes, (b) => b.toString(16).padStart(2, "0")).join("");
}

function bytesToBase64Url(bytes) {
  let binary = "";
  for (let i = 0; i < bytes.length; i++) binary += String.fromCharCode(bytes[i]);
  return btoa(binary).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/g, "");
}

function base64UrlToBytes(str) {
  const padded = str.replace(/-/g, "+").replace(/_/g, "/") + "===".slice((str.length + 3) % 4);
  const binary = atob(padded);
  const bytes = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i++) bytes[i] = binary.charCodeAt(i);
  return bytes;
}

async function sha256Hex(text) {
  const digest = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(text));
  return bytesToHex(new Uint8Array(digest));
}

async function hashPassword(password, saltBytes) {
  const keyMaterial = await crypto.subtle.importKey(
    "raw",
    new TextEncoder().encode(password),
    "PBKDF2",
    false,
    ["deriveBits"],
  );
  const bits = await crypto.subtle.deriveBits(
    { name: "PBKDF2", salt: saltBytes, iterations: 100000, hash: "SHA-256" },
    keyMaterial,
    256,
  );
  return new Uint8Array(bits);
}

async function createSession(db, userId) {
  const raw = new Uint8Array(32);
  crypto.getRandomValues(raw);
  const token = bytesToBase64Url(raw);
  const tokenHash = await sha256Hex(token);
  const now = Date.now();
  await db
    .prepare("INSERT INTO sessions (token_hash, user_id, created_at, expires_at) VALUES (?, ?, ?, ?)")
    .bind(tokenHash, userId, now, now + SESSION_TTL_MS)
    .run();
  return token;
}

async function authenticateRequest(request, db) {
  const auth = request.headers.get("Authorization") || "";
  if (!auth.startsWith("Bearer ")) return null;
  const token = auth.slice(7).trim();
  if (!token) return null;
  const tokenHash = await sha256Hex(token);
  const now = Date.now();
  const row = await db
    .prepare(
      `SELECT u.* FROM sessions s
       JOIN users u ON u.id = s.user_id
       WHERE s.token_hash = ? AND s.expires_at > ?
       LIMIT 1`
    )
    .bind(tokenHash, now)
    .first();
  return row ? { tokenHash, user: row } : null;
}

function mapUser(row) {
  return {
    id: row.id,
    email: row.email || "",
    authProvider: row.auth_provider || "guest",
    displayName: row.display_name || "Student",
    stream: row.stream || "Computer Science",
    semester: row.semester || "Semester 1",
    preferredLanguage: row.preferred_language || "en",
    knowledgeLevel: row.knowledge_level || "intermediate",
    onboardingCompleted: Boolean(row.onboarding_completed),
    studyStreak: Number(row.study_streak || 1),
    lastActiveDate: row.last_active_date || "",
    photoUrl: row.photo_url || "",
    examFocus: row.exam_focus || "",
    createdAtMillis: Number(row.created_at || 0),
    updatedAtMillis: Number(row.updated_at || 0),
  };
}

function parseJsonArray(raw) {
  try {
    const parsed = JSON.parse(raw || "[]");
    return Array.isArray(parsed) ? parsed : [];
  } catch {
    return [];
  }
}

function mapConversation(row) {
  return {
    id: row.id,
    title: row.title,
    personaId: row.persona_id,
    summary: row.summary || "",
    messageCount: Number(row.message_count || 0),
    lastMessagePreview: row.last_message_preview || "",
    attachedDocIds: parseJsonArray(row.attached_doc_ids_json),
    createdAtMillis: Number(row.created_at || 0),
    updatedAtMillis: Number(row.updated_at || 0),
  };
}

function mapMessage(row) {
  return {
    id: row.id,
    role: row.role,
    content: row.content,
    personaId: row.persona_id,
    provider: row.provider,
    modelName: row.model_name,
    citations: parseJsonArray(row.citations_json),
    feedback: row.feedback || "none",
    createdAtMillis: Number(row.created_at || 0),
    updatedAtMillis: Number(row.updated_at || 0),
  };
}

function mapMemory(row) {
  return {
    id: row.id,
    category: row.category,
    fact: row.fact,
    active: Boolean(row.active),
    sourceConvId: row.source_conv_id || "",
    createdAtMillis: Number(row.created_at || 0),
    updatedAtMillis: Number(row.updated_at || 0),
  };
}

function mapDocument(row) {
  return {
    id: row.id,
    fileName: row.file_name,
    fileSizeBytes: Number(row.file_size_bytes || 0),
    pageCount: Number(row.page_count || 0),
    chunkCount: Number(row.chunk_count || 0),
    status: row.status || "processing",
    summary: row.summary || "",
    importantQuestions: row.important_questions || "",
    revisionNotes: row.revision_notes || "",
    errorMessage: row.error_message || "",
    createdAtMillis: Number(row.created_at || 0),
    updatedAtMillis: Number(row.updated_at || 0),
  };
}

function mapSubject(row) {
  return {
    id: row.id,
    name: row.name,
    code: row.code || "",
    targetHours: Number(row.target_hours || 10),
    completedHours: Number(row.completed_hours || 0),
    examDateMillis: row.exam_date_millis === null || row.exam_date_millis === undefined ? null : Number(row.exam_date_millis),
    createdAtMillis: Number(row.created_at || 0),
    updatedAtMillis: Number(row.updated_at || 0),
  };
}

function mapTask(row) {
  return {
    id: row.id,
    title: row.title,
    subjectName: row.subject_name || "General",
    category: row.category || "study",
    completed: Boolean(row.completed),
    scheduledDate: row.scheduled_date || "",
    durationMinutes: Number(row.duration_minutes || 45),
    createdAtMillis: Number(row.created_at || 0),
    updatedAtMillis: Number(row.updated_at || 0),
  };
}

function mapQuiz(row) {
  return {
    id: row.id,
    title: row.title,
    sourceLabel: row.source_label || "",
    questionCount: Number(row.question_count || 0),
    bestScore: Number(row.best_score || 0),
    attempts: Number(row.attempts || 0),
    questions: parseJsonArray(row.questions_json),
    createdAtMillis: Number(row.created_at || 0),
    updatedAtMillis: Number(row.updated_at || 0),
  };
}

function mapDeck(row) {
  return {
    id: row.id,
    title: row.title,
    sourceLabel: row.source_label || "",
    cardCount: Number(row.card_count || 0),
    masteredCount: Number(row.mastered_count || 0),
    cards: parseJsonArray(row.cards_json),
    createdAtMillis: Number(row.created_at || 0),
    updatedAtMillis: Number(row.updated_at || 0),
  };
}

function mapActivity(row) {
  return {
    id: row.id,
    title: row.title,
    type: row.type || "chat",
    targetRoute: row.target_route || "campus_assistant",
    targetId: row.target_id || "",
    createdAtMillis: Number(row.created_at || 0),
    updatedAtMillis: Number(row.updated_at || 0),
  };
}

async function readJsonBody(request) {
  const text = await request.text();
  if (!text) return {};
  return JSON.parse(text);
}

async function loadSyncPayload(db, userRow) {
  const uid = userRow.id;
  const [convs, mems, docs, subs, tasks, quizzes, decks, acts] = await db.batch([
    db.prepare("SELECT * FROM conversations WHERE user_id = ? ORDER BY updated_at DESC LIMIT 100").bind(uid),
    db.prepare("SELECT * FROM memories WHERE user_id = ? ORDER BY updated_at DESC LIMIT 100").bind(uid),
    db.prepare("SELECT * FROM documents WHERE user_id = ? ORDER BY updated_at DESC LIMIT 100").bind(uid),
    db.prepare("SELECT * FROM subjects WHERE user_id = ? ORDER BY created_at ASC LIMIT 100").bind(uid),
    db.prepare("SELECT * FROM study_tasks WHERE user_id = ? ORDER BY created_at DESC LIMIT 200").bind(uid),
    db.prepare("SELECT * FROM quiz_sets WHERE user_id = ? ORDER BY updated_at DESC LIMIT 100").bind(uid),
    db.prepare("SELECT * FROM flashcard_decks WHERE user_id = ? ORDER BY updated_at DESC LIMIT 100").bind(uid),
    db.prepare("SELECT * FROM activity WHERE user_id = ? ORDER BY created_at DESC LIMIT 20").bind(uid),
  ]);
  return {
    profile: mapUser(userRow),
    conversations: (convs.results || []).map(mapConversation),
    memories: (mems.results || []).map(mapMemory),
    documents: (docs.results || []).map(mapDocument),
    subjects: (subs.results || []).map(mapSubject),
    studyTasks: (tasks.results || []).map(mapTask),
    quizSets: (quizzes.results || []).map(mapQuiz),
    flashcardDecks: (decks.results || []).map(mapDeck),
    activity: (acts.results || []).map(mapActivity),
  };
}

async function handleAuth(request, env, path) {
  const db = env.DB;
  const body = request.method === "POST" ? await readJsonBody(request) : {};

  if (path === "/api/auth/guest" && request.method === "POST") {
    const now = Date.now();
    const uid = `stu_${crypto.randomUUID().replace(/-/g, "").slice(0, 20)}`;
    const displayName = String(body.displayName || "Student").trim().slice(0, 100) || "Student";
    await db
      .prepare(
        `INSERT INTO users (id, auth_provider, display_name, created_at, updated_at)
         VALUES (?, 'guest', ?, ?, ?)`
      )
      .bind(uid, displayName, now, now)
      .run();
    const userRow = await db.prepare("SELECT * FROM users WHERE id = ?").bind(uid).first();
    const token = await createSession(db, uid);
    return jsonResponse({ token, user: mapUser(userRow) }, 201);
  }

  if (path === "/api/auth/register" && request.method === "POST") {
    const email = String(body.email || "").trim().toLowerCase();
    const password = String(body.password || "");
    const displayName = String(body.displayName || "").trim().slice(0, 100) || email.split("@")[0] || "Student";
    if (!email.includes("@") || email.length > 160) return jsonResponse({ error: "Enter a valid email address." }, 400);
    if (password.length < 6) return jsonResponse({ error: "Password must be at least 6 characters." }, 400);

    const existing = await db.prepare("SELECT id FROM users WHERE email = ? LIMIT 1").bind(email).first();
    if (existing) return jsonResponse({ error: "An account with this email already exists. Please sign in." }, 409);

    const salt = new Uint8Array(16);
    crypto.getRandomValues(salt);
    const derived = await hashPassword(password, salt);
    const uid = `usr_${crypto.randomUUID().replace(/-/g, "").slice(0, 20)}`;
    const now = Date.now();
    await db
      .prepare(
        `INSERT INTO users (id, email, password_hash, password_salt, auth_provider, display_name, created_at, updated_at)
         VALUES (?, ?, ?, ?, 'email', ?, ?, ?)`
      )
      .bind(uid, email, bytesToBase64Url(derived), bytesToBase64Url(salt), displayName, now, now)
      .run();
    const userRow = await db.prepare("SELECT * FROM users WHERE id = ?").bind(uid).first();
    const token = await createSession(db, uid);
    return jsonResponse({ token, user: mapUser(userRow) }, 201);
  }

  if (path === "/api/auth/login" && request.method === "POST") {
    const email = String(body.email || "").trim().toLowerCase();
    const password = String(body.password || "");
    if (!email || !password) return jsonResponse({ error: "Email and password are required." }, 400);

    const userRow = await db.prepare("SELECT * FROM users WHERE email = ? LIMIT 1").bind(email).first();
    if (!userRow || !userRow.password_hash || !userRow.password_salt) {
      return jsonResponse({ error: "Invalid email or password." }, 401);
    }
    const salt = base64UrlToBytes(userRow.password_salt);
    const expected = base64UrlToBytes(userRow.password_hash);
    const provided = await hashPassword(password, salt);
    if (provided.length !== expected.length || !crypto.subtle.timingSafeEqual(provided, expected)) {
      return jsonResponse({ error: "Invalid email or password." }, 401);
    }
    const token = await createSession(db, userRow.id);
    return jsonResponse({ token, user: mapUser(userRow) });
  }

  if (path === "/api/auth/google" && request.method === "POST") {
    const idToken = String(body.idToken || "").trim();
    if (!idToken) return jsonResponse({ error: "Missing Google ID token." }, 400);
    const verifyRes = await fetch(`https://oauth2.googleapis.com/tokeninfo?id_token=${encodeURIComponent(idToken)}`);
    if (!verifyRes.ok) {
      return jsonResponse({ error: "Google token verification failed." }, 401);
    }
    const info = await verifyRes.json();
    if (info.aud !== GOOGLE_WEB_CLIENT_ID || (info.email_verified !== "true" && info.email_verified !== true)) {
      return jsonResponse({ error: "Google token audience or email verification mismatch." }, 401);
    }
    const sub = String(info.sub || "").trim();
    const email = String(info.email || "").trim().toLowerCase();
    const name = String(info.name || email.split("@")[0] || "Student").trim().slice(0, 100);
    const picture = String(info.picture || "").trim().slice(0, 1000);
    if (!sub || !email) return jsonResponse({ error: "Google account missing identifier." }, 400);

    let userRow = await db
      .prepare("SELECT * FROM users WHERE google_sub = ? OR email = ? LIMIT 1")
      .bind(sub, email)
      .first();
    const now = Date.now();
    if (!userRow) {
      const uid = `g_${sub.slice(0, 22)}`;
      await db
        .prepare(
          `INSERT INTO users (id, email, google_sub, auth_provider, display_name, photo_url, created_at, updated_at)
           VALUES (?, ?, ?, 'google', ?, ?, ?, ?)`
        )
        .bind(uid, email, sub, name, picture, now, now)
        .run();
      userRow = await db.prepare("SELECT * FROM users WHERE id = ?").bind(uid).first();
    } else {
      await db
        .prepare(
          `UPDATE users SET google_sub = COALESCE(google_sub, ?), photo_url = CASE WHEN photo_url = '' THEN ? ELSE photo_url END, updated_at = ? WHERE id = ?`
        )
        .bind(sub, picture, now, userRow.id)
        .run();
      userRow = await db.prepare("SELECT * FROM users WHERE id = ?").bind(userRow.id).first();
    }
    const token = await createSession(db, userRow.id);
    return jsonResponse({ token, user: mapUser(userRow) });
  }

  if (path === "/api/auth/me" && request.method === "GET") {
    const auth = await authenticateRequest(request, db);
    if (!auth) return jsonResponse({ error: "Unauthorized" }, 401);
    return jsonResponse({ user: mapUser(auth.user) });
  }

  if (path === "/api/auth/logout" && request.method === "POST") {
    const auth = await authenticateRequest(request, db);
    if (auth) {
      await db.prepare("DELETE FROM sessions WHERE token_hash = ?").bind(auth.tokenHash).run();
    }
    return jsonResponse({ ok: true });
  }

  return null;
}

async function handleData(request, env, path, auth) {
  const db = env.DB;
  const uid = auth.user.id;
  const now = Date.now();

  if (path === "/api/sync" && request.method === "GET") {
    return jsonResponse(await loadSyncPayload(db, auth.user));
  }

  if (path === "/api/profile" && request.method === "PUT") {
    const body = await readJsonBody(request);
    const displayName = String(body.displayName || auth.user.display_name || "Student").trim().slice(0, 100) || "Student";
    const stream = String(body.stream ?? auth.user.stream ?? "").trim().slice(0, 100);
    const semester = String(body.semester ?? auth.user.semester ?? "").trim().slice(0, 60);
    const lang = ["en", "hinglish", "hi"].includes(body.preferredLanguage) ? body.preferredLanguage : (auth.user.preferred_language || "en");
    const level = ["beginner", "intermediate", "advanced"].includes(body.knowledgeLevel) ? body.knowledgeLevel : (auth.user.knowledge_level || "intermediate");
    const onboardingCompleted = body.onboardingCompleted !== undefined ? (body.onboardingCompleted ? 1 : 0) : Number(auth.user.onboarding_completed || 0);
    const studyStreak = body.studyStreak !== undefined ? Math.max(1, Math.min(10000, Number(body.studyStreak))) : Number(auth.user.study_streak || 1);
    const lastActiveDate = String(body.lastActiveDate ?? auth.user.last_active_date ?? "").slice(0, 20);
    const photoUrl = String(body.photoUrl ?? auth.user.photo_url ?? "").slice(0, 1000);
    const examFocus = String(body.examFocus ?? auth.user.exam_focus ?? "").trim().slice(0, 120);

    await db
      .prepare(
        `UPDATE users
         SET display_name = ?, stream = ?, semester = ?, preferred_language = ?, knowledge_level = ?,
             onboarding_completed = ?, study_streak = ?, last_active_date = ?, photo_url = ?, exam_focus = ?, updated_at = ?
         WHERE id = ?`
      )
      .bind(displayName, stream, semester, lang, level, onboardingCompleted, studyStreak, lastActiveDate, photoUrl, examFocus, now, uid)
      .run();
    const updated = await db.prepare("SELECT * FROM users WHERE id = ?").bind(uid).first();
    return jsonResponse({ profile: mapUser(updated) });
  }

  if (path === "/api/profile/streak" && request.method === "POST") {
    const body = await readJsonBody(request);
    const today = String(body.today || "").slice(0, 20);
    if (!today) return jsonResponse({ error: "Missing today date key" }, 400);
    if (auth.user.last_active_date === today) {
      return jsonResponse({ profile: mapUser(auth.user) });
    }
    const currentStreak = Number(auth.user.study_streak || 1);
    const nextStreak = auth.user.last_active_date ? Math.min(10000, currentStreak + 1) : Math.max(1, currentStreak);
    await db
      .prepare("UPDATE users SET study_streak = ?, last_active_date = ?, updated_at = ? WHERE id = ?")
      .bind(nextStreak, today, now, uid)
      .run();
    const updated = await db.prepare("SELECT * FROM users WHERE id = ?").bind(uid).first();
    return jsonResponse({ profile: mapUser(updated) });
  }

  // Conversations
  if (path === "/api/conversations" && request.method === "POST") {
    const body = await readJsonBody(request);
    const id = `conv_${crypto.randomUUID().replace(/-/g, "").slice(0, 16)}`;
    const title = String(body.title || "New Chat").trim().slice(0, 160) || "New Chat";
    const personaId = String(body.personaId || "campus_assistant").slice(0, 50) || "campus_assistant";
    const attached = Array.isArray(body.attachedDocIds) ? body.attachedDocIds.slice(0, 20) : [];
    await db
      .prepare(
        `INSERT INTO conversations (id, user_id, title, persona_id, attached_doc_ids_json, created_at, updated_at)
         VALUES (?, ?, ?, ?, ?, ?, ?)`
      )
      .bind(id, uid, title, personaId, JSON.stringify(attached), now, now)
      .run();
    const row = await db.prepare("SELECT * FROM conversations WHERE id = ? AND user_id = ?").bind(id, uid).first();
    return jsonResponse({ id, conversation: mapConversation(row) }, 201);
  }

  const convMsgMatch = path.match(/^\/api\/conversations\/([a-zA-Z0-9_-]+)\/messages$/);
  if (convMsgMatch) {
    const convId = convMsgMatch[1];
    if (request.method === "GET") {
      const res = await db
        .prepare("SELECT * FROM messages WHERE user_id = ? AND conv_id = ? ORDER BY created_at ASC LIMIT 250")
        .bind(uid, convId)
        .all();
      return jsonResponse({ messages: (res.results || []).map(mapMessage) });
    }
    if (request.method === "POST") {
      const body = await readJsonBody(request);
      const id = `msg_${crypto.randomUUID().replace(/-/g, "").slice(0, 16)}`;
      const role = body.role === "assistant" ? "assistant" : "user";
      const content = String(body.content || "").slice(0, 100000);
      const personaId = String(body.personaId || "campus_assistant").slice(0, 50);
      const provider = String(body.provider || "gemini").slice(0, 60);
      const modelName = String(body.modelName || "").slice(0, 120);
      const citations = Array.isArray(body.citations) ? body.citations.slice(0, 30) : [];
      await db
        .prepare(
          `INSERT INTO messages (id, user_id, conv_id, role, content, persona_id, provider, model_name, citations_json, feedback, created_at, updated_at)
           VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 'none', ?, ?)`
        )
        .bind(id, uid, convId, role, content, personaId, provider, modelName, JSON.stringify(citations), now, now)
        .run();
      const row = await db.prepare("SELECT * FROM messages WHERE id = ? AND user_id = ?").bind(id, uid).first();
      return jsonResponse({ id, message: mapMessage(row) }, 201);
    }
  }

  const msgDeleteBatchMatch = path.match(/^\/api\/conversations\/([a-zA-Z0-9_-]+)\/messages\/delete-batch$/);
  if (msgDeleteBatchMatch && request.method === "POST") {
    const convId = msgDeleteBatchMatch[1];
    const body = await readJsonBody(request);
    const ids = Array.isArray(body.ids) ? body.ids.slice(0, 200) : [];
    if (ids.length > 0) {
      await db.batch(
        ids.map((id) =>
          db.prepare("DELETE FROM messages WHERE id = ? AND conv_id = ? AND user_id = ?").bind(String(id), convId, uid)
        )
      );
    }
    return jsonResponse({ ok: true });
  }

  const msgItemMatch = path.match(/^\/api\/conversations\/([a-zA-Z0-9_-]+)\/messages\/([a-zA-Z0-9_-]+)$/);
  if (msgItemMatch && request.method === "PATCH") {
    const [, convId, msgId] = msgItemMatch;
    const body = await readJsonBody(request);
    const existing = await db
      .prepare("SELECT * FROM messages WHERE id = ? AND conv_id = ? AND user_id = ?")
      .bind(msgId, convId, uid)
      .first();
    if (!existing) return jsonResponse({ error: "Not found" }, 404);

    const content = body.content !== undefined ? String(body.content).slice(0, 100000) : existing.content;
    const provider = body.provider !== undefined ? String(body.provider).slice(0, 60) : existing.provider;
    const modelName = body.modelName !== undefined ? String(body.modelName).slice(0, 120) : existing.model_name;
    const citationsJson = body.citations !== undefined
      ? JSON.stringify(Array.isArray(body.citations) ? body.citations.slice(0, 30) : [])
      : existing.citations_json;
    const feedback = ["none", "up", "down"].includes(body.feedback) ? body.feedback : existing.feedback;

    await db
      .prepare(
        `UPDATE messages SET content = ?, provider = ?, model_name = ?, citations_json = ?, feedback = ?, updated_at = ?
         WHERE id = ? AND conv_id = ? AND user_id = ?`
      )
      .bind(content, provider, modelName, citationsJson, feedback, now, msgId, convId, uid)
      .run();
    const updated = await db.prepare("SELECT * FROM messages WHERE id = ? AND user_id = ?").bind(msgId, uid).first();
    return jsonResponse({ message: mapMessage(updated) });
  }

  const convClearMatch = path.match(/^\/api\/conversations\/([a-zA-Z0-9_-]+)\/clear$/);
  if (convClearMatch && request.method === "POST") {
    const convId = convClearMatch[1];
    await db.batch([
      db.prepare("DELETE FROM messages WHERE conv_id = ? AND user_id = ?").bind(convId, uid),
      db.prepare("UPDATE conversations SET summary = '', message_count = 0, last_message_preview = '', updated_at = ? WHERE id = ? AND user_id = ?")
        .bind(now, convId, uid),
    ]);
    return jsonResponse({ ok: true });
  }

  const convMatch = path.match(/^\/api\/conversations\/([a-zA-Z0-9_-]+)$/);
  if (convMatch) {
    const convId = convMatch[1];
    if (request.method === "PATCH") {
      const existing = await db.prepare("SELECT * FROM conversations WHERE id = ? AND user_id = ?").bind(convId, uid).first();
      if (!existing) return jsonResponse({ error: "Not found" }, 404);
      const body = await readJsonBody(request);
      const title = body.title !== undefined ? (String(body.title).trim().slice(0, 160) || "Chat") : existing.title;
      const personaId = body.personaId !== undefined ? String(body.personaId).slice(0, 50) : existing.persona_id;
      const summary = body.summary !== undefined ? String(body.summary).slice(0, 12000) : existing.summary;
      const attachedJson = body.attachedDocIds !== undefined
        ? JSON.stringify(Array.isArray(body.attachedDocIds) ? body.attachedDocIds.slice(0, 20) : [])
        : existing.attached_doc_ids_json;
      const preview = body.lastMessagePreview !== undefined ? String(body.lastMessagePreview).slice(0, 400) : existing.last_message_preview;
      const count = body.messageCount !== undefined ? Math.max(0, Number(body.messageCount)) : Number(existing.message_count || 0);
      await db
        .prepare(
          `UPDATE conversations SET title = ?, persona_id = ?, summary = ?, attached_doc_ids_json = ?, last_message_preview = ?, message_count = ?, updated_at = ?
           WHERE id = ? AND user_id = ?`
        )
        .bind(title, personaId, summary, attachedJson, preview, count, now, convId, uid)
        .run();
      const updated = await db.prepare("SELECT * FROM conversations WHERE id = ? AND user_id = ?").bind(convId, uid).first();
      return jsonResponse({ conversation: mapConversation(updated) });
    }
    if (request.method === "DELETE") {
      await db.batch([
        db.prepare("DELETE FROM messages WHERE conv_id = ? AND user_id = ?").bind(convId, uid),
        db.prepare("DELETE FROM conversations WHERE id = ? AND user_id = ?").bind(convId, uid),
      ]);
      return jsonResponse({ ok: true });
    }
  }

  // Memories
  if (path === "/api/memories" && request.method === "POST") {
    const body = await readJsonBody(request);
    const id = `mem_${crypto.randomUUID().replace(/-/g, "").slice(0, 16)}`;
    const category = ["background", "learning_style", "project", "goal", "preference"].includes(body.category) ? body.category : "preference";
    const fact = String(body.fact || "").trim().slice(0, 1000);
    if (!fact) return jsonResponse({ error: "Memory cannot be blank" }, 400);
    const active = body.active === false ? 0 : 1;
    const sourceConvId = String(body.sourceConvId || "").slice(0, 128);
    await db
      .prepare(
        `INSERT INTO memories (id, user_id, category, fact, active, source_conv_id, created_at, updated_at)
         VALUES (?, ?, ?, ?, ?, ?, ?, ?)`
      )
      .bind(id, uid, category, fact, active, sourceConvId, now, now)
      .run();
    const row = await db.prepare("SELECT * FROM memories WHERE id = ? AND user_id = ?").bind(id, uid).first();
    return jsonResponse({ id, memory: mapMemory(row) }, 201);
  }

  const memMatch = path.match(/^\/api\/memories\/([a-zA-Z0-9_-]+)$/);
  if (memMatch) {
    const memId = memMatch[1];
    if (request.method === "PATCH") {
      const existing = await db.prepare("SELECT * FROM memories WHERE id = ? AND user_id = ?").bind(memId, uid).first();
      if (!existing) return jsonResponse({ error: "Not found" }, 404);
      const body = await readJsonBody(request);
      const category = ["background", "learning_style", "project", "goal", "preference"].includes(body.category) ? body.category : existing.category;
      const fact = body.fact !== undefined ? (String(body.fact).trim().slice(0, 1000) || existing.fact) : existing.fact;
      const active = body.active !== undefined ? (body.active ? 1 : 0) : existing.active;
      const sourceConvId = body.sourceConvId ? String(body.sourceConvId).slice(0, 128) : existing.source_conv_id;
      await db
        .prepare("UPDATE memories SET category = ?, fact = ?, active = ?, source_conv_id = ?, updated_at = ? WHERE id = ? AND user_id = ?")
        .bind(category, fact, active, sourceConvId, now, memId, uid)
        .run();
      const updated = await db.prepare("SELECT * FROM memories WHERE id = ? AND user_id = ?").bind(memId, uid).first();
      return jsonResponse({ memory: mapMemory(updated) });
    }
    if (request.method === "DELETE") {
      await db.prepare("DELETE FROM memories WHERE id = ? AND user_id = ?").bind(memId, uid).run();
      return jsonResponse({ ok: true });
    }
  }

  // Documents
  if (path === "/api/documents" && request.method === "POST") {
    const body = await readJsonBody(request);
    const id = `doc_${crypto.randomUUID().replace(/-/g, "").slice(0, 16)}`;
    const fileName = String(body.fileName || "Document.pdf").trim().slice(0, 260) || "Document.pdf";
    const fileSize = Math.max(0, Math.min(200000000, Number(body.fileSizeBytes || 0)));
    const status = ["processing", "ready", "error"].includes(body.status) ? body.status : "processing";
    await db
      .prepare(
        `INSERT INTO documents (id, user_id, file_name, file_size_bytes, status, created_at, updated_at)
         VALUES (?, ?, ?, ?, ?, ?, ?)`
      )
      .bind(id, uid, fileName, fileSize, status, now, now)
      .run();
    const row = await db.prepare("SELECT * FROM documents WHERE id = ? AND user_id = ?").bind(id, uid).first();
    return jsonResponse({ id, document: mapDocument(row) }, 201);
  }

  const docMatch = path.match(/^\/api\/documents\/([a-zA-Z0-9_-]+)$/);
  if (docMatch) {
    const docId = docMatch[1];
    if (request.method === "PATCH") {
      const existing = await db.prepare("SELECT * FROM documents WHERE id = ? AND user_id = ?").bind(docId, uid).first();
      if (!existing) return jsonResponse({ error: "Not found" }, 404);
      const body = await readJsonBody(request);
      const pageCount = body.pageCount !== undefined ? Math.max(0, Math.min(5000, Number(body.pageCount))) : Number(existing.page_count || 0);
      const chunkCount = body.chunkCount !== undefined ? Math.max(0, Math.min(50000, Number(body.chunkCount))) : Number(existing.chunk_count || 0);
      const status = body.status !== undefined ? (["processing", "ready", "error"].includes(body.status) ? body.status : "error") : existing.status;
      const summary = body.summary !== undefined ? String(body.summary).slice(0, 20000) : existing.summary;
      const importantQuestions = body.importantQuestions !== undefined ? String(body.importantQuestions).slice(0, 40000) : existing.important_questions;
      const revisionNotes = body.revisionNotes !== undefined ? String(body.revisionNotes).slice(0, 60000) : existing.revision_notes;
      const errorMessage = body.errorMessage !== undefined ? String(body.errorMessage).slice(0, 1000) : existing.error_message;
      await db
        .prepare(
          `UPDATE documents SET page_count = ?, chunk_count = ?, status = ?, summary = ?, important_questions = ?, revision_notes = ?, error_message = ?, updated_at = ?
           WHERE id = ? AND user_id = ?`
        )
        .bind(pageCount, chunkCount, status, summary, importantQuestions, revisionNotes, errorMessage, now, docId, uid)
        .run();
      const updated = await db.prepare("SELECT * FROM documents WHERE id = ? AND user_id = ?").bind(docId, uid).first();
      return jsonResponse({ document: mapDocument(updated) });
    }
    if (request.method === "DELETE") {
      await db.prepare("DELETE FROM documents WHERE id = ? AND user_id = ?").bind(docId, uid).run();
      return jsonResponse({ ok: true });
    }
  }

  // Subjects
  if (path === "/api/subjects" && request.method === "POST") {
    const body = await readJsonBody(request);
    const id = `sub_${crypto.randomUUID().replace(/-/g, "").slice(0, 16)}`;
    const name = String(body.name || "").trim().slice(0, 120);
    if (!name) return jsonResponse({ error: "Subject name required" }, 400);
    const code = String(body.code || "").trim().slice(0, 40);
    const targetHours = Math.max(0, Math.min(2000, Number(body.targetHours ?? 12)));
    const completedHours = Math.max(0, Math.min(2000, Number(body.completedHours ?? 0)));
    const examDateMillis = body.examDateMillis === null || body.examDateMillis === undefined ? null : Number(body.examDateMillis);
    await db
      .prepare(
        `INSERT INTO subjects (id, user_id, name, code, target_hours, completed_hours, exam_date_millis, created_at, updated_at)
         VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)`
      )
      .bind(id, uid, name, code, targetHours, completedHours, examDateMillis, now, now)
      .run();
    const row = await db.prepare("SELECT * FROM subjects WHERE id = ? AND user_id = ?").bind(id, uid).first();
    return jsonResponse({ id, subject: mapSubject(row) }, 201);
  }

  const subMatch = path.match(/^\/api\/subjects\/([a-zA-Z0-9_-]+)$/);
  if (subMatch) {
    const subId = subMatch[1];
    if (request.method === "PATCH") {
      const existing = await db.prepare("SELECT * FROM subjects WHERE id = ? AND user_id = ?").bind(subId, uid).first();
      if (!existing) return jsonResponse({ error: "Not found" }, 404);
      const body = await readJsonBody(request);
      const name = body.name !== undefined ? (String(body.name).trim().slice(0, 120) || existing.name) : existing.name;
      const code = body.code !== undefined ? String(body.code).trim().slice(0, 40) : existing.code;
      const targetHours = body.targetHours !== undefined ? Math.max(0, Math.min(2000, Number(body.targetHours))) : Number(existing.target_hours);
      const completedHours = body.completedHours !== undefined ? Math.max(0, Math.min(2000, Number(body.completedHours))) : Number(existing.completed_hours);
      const examDateMillis = body.examDateMillis !== undefined ? (body.examDateMillis === null ? null : Number(body.examDateMillis)) : existing.exam_date_millis;
      await db
        .prepare("UPDATE subjects SET name = ?, code = ?, target_hours = ?, completed_hours = ?, exam_date_millis = ?, updated_at = ? WHERE id = ? AND user_id = ?")
        .bind(name, code, targetHours, completedHours, examDateMillis, now, subId, uid)
        .run();
      const updated = await db.prepare("SELECT * FROM subjects WHERE id = ? AND user_id = ?").bind(subId, uid).first();
      return jsonResponse({ subject: mapSubject(updated) });
    }
    if (request.method === "DELETE") {
      await db.prepare("DELETE FROM subjects WHERE id = ? AND user_id = ?").bind(subId, uid).run();
      return jsonResponse({ ok: true });
    }
  }

  // Study Tasks
  if (path === "/api/tasks" && request.method === "POST") {
    const body = await readJsonBody(request);
    const id = `tsk_${crypto.randomUUID().replace(/-/g, "").slice(0, 16)}`;
    const title = String(body.title || "").trim().slice(0, 200);
    if (!title) return jsonResponse({ error: "Task title required" }, 400);
    const subjectName = String(body.subjectName || "General").trim().slice(0, 120) || "General";
    const category = ["study", "python", "notes"].includes(body.category) ? body.category : "study";
    const scheduledDate = String(body.scheduledDate || "").slice(0, 30);
    const durationMinutes = Math.max(0, Math.min(1440, Number(body.durationMinutes ?? 45)));
    await db
      .prepare(
        `INSERT INTO study_tasks (id, user_id, title, subject_name, category, completed, scheduled_date, duration_minutes, created_at, updated_at)
         VALUES (?, ?, ?, ?, ?, 0, ?, ?, ?, ?)`
      )
      .bind(id, uid, title, subjectName, category, scheduledDate, durationMinutes, now, now)
      .run();
    const row = await db.prepare("SELECT * FROM study_tasks WHERE id = ? AND user_id = ?").bind(id, uid).first();
    return jsonResponse({ id, task: mapTask(row) }, 201);
  }

  const taskMatch = path.match(/^\/api\/tasks\/([a-zA-Z0-9_-]+)$/);
  if (taskMatch) {
    const taskId = taskMatch[1];
    if (request.method === "PATCH") {
      const existing = await db.prepare("SELECT * FROM study_tasks WHERE id = ? AND user_id = ?").bind(taskId, uid).first();
      if (!existing) return jsonResponse({ error: "Not found" }, 404);
      const body = await readJsonBody(request);
      const completed = body.completed !== undefined ? (body.completed ? 1 : 0) : existing.completed;
      await db
        .prepare("UPDATE study_tasks SET completed = ?, updated_at = ? WHERE id = ? AND user_id = ?")
        .bind(completed, now, taskId, uid)
        .run();
      const updated = await db.prepare("SELECT * FROM study_tasks WHERE id = ? AND user_id = ?").bind(taskId, uid).first();
      return jsonResponse({ task: mapTask(updated) });
    }
    if (request.method === "DELETE") {
      await db.prepare("DELETE FROM study_tasks WHERE id = ? AND user_id = ?").bind(taskId, uid).run();
      return jsonResponse({ ok: true });
    }
  }

  // Quizzes
  if (path === "/api/quizzes" && request.method === "POST") {
    const body = await readJsonBody(request);
    const id = `qz_${crypto.randomUUID().replace(/-/g, "").slice(0, 16)}`;
    const title = String(body.title || "Quiz").trim().slice(0, 200) || "Quiz";
    const sourceLabel = String(body.sourceLabel || "").trim().slice(0, 200);
    const questions = Array.isArray(body.questions) ? body.questions.slice(0, 40) : [];
    await db
      .prepare(
        `INSERT INTO quiz_sets (id, user_id, title, source_label, question_count, best_score, attempts, questions_json, created_at, updated_at)
         VALUES (?, ?, ?, ?, ?, 0, 0, ?, ?, ?)`
      )
      .bind(id, uid, title, sourceLabel, questions.length, JSON.stringify(questions), now, now)
      .run();
    const row = await db.prepare("SELECT * FROM quiz_sets WHERE id = ? AND user_id = ?").bind(id, uid).first();
    return jsonResponse({ id, quiz: mapQuiz(row) }, 201);
  }

  const quizMatch = path.match(/^\/api\/quizzes\/([a-zA-Z0-9_-]+)$/);
  if (quizMatch) {
    const quizId = quizMatch[1];
    if (request.method === "PATCH") {
      const existing = await db.prepare("SELECT * FROM quiz_sets WHERE id = ? AND user_id = ?").bind(quizId, uid).first();
      if (!existing) return jsonResponse({ error: "Not found" }, 404);
      const body = await readJsonBody(request);
      const bestScore = Math.max(0, Math.min(40, Math.max(Number(body.score || 0), Number(existing.best_score || 0))));
      const attempts = Math.min(10000, Number(existing.attempts || 0) + 1);
      await db
        .prepare("UPDATE quiz_sets SET best_score = ?, attempts = ?, updated_at = ? WHERE id = ? AND user_id = ?")
        .bind(bestScore, attempts, now, quizId, uid)
        .run();
      const updated = await db.prepare("SELECT * FROM quiz_sets WHERE id = ? AND user_id = ?").bind(quizId, uid).first();
      return jsonResponse({ quiz: mapQuiz(updated) });
    }
    if (request.method === "DELETE") {
      await db.prepare("DELETE FROM quiz_sets WHERE id = ? AND user_id = ?").bind(quizId, uid).run();
      return jsonResponse({ ok: true });
    }
  }

  // Flashcard Decks
  if (path === "/api/decks" && request.method === "POST") {
    const body = await readJsonBody(request);
    const id = `dk_${crypto.randomUUID().replace(/-/g, "").slice(0, 16)}`;
    const title = String(body.title || "Flashcards").trim().slice(0, 200) || "Flashcards";
    const sourceLabel = String(body.sourceLabel || "").trim().slice(0, 200);
    const cards = Array.isArray(body.cards) ? body.cards.slice(0, 60) : [];
    const masteredCount = cards.filter((c) => c && c.confidence === "easy").length;
    await db
      .prepare(
        `INSERT INTO flashcard_decks (id, user_id, title, source_label, card_count, mastered_count, cards_json, created_at, updated_at)
         VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)`
      )
      .bind(id, uid, title, sourceLabel, cards.length, masteredCount, JSON.stringify(cards), now, now)
      .run();
    const row = await db.prepare("SELECT * FROM flashcard_decks WHERE id = ? AND user_id = ?").bind(id, uid).first();
    return jsonResponse({ id, deck: mapDeck(row) }, 201);
  }

  const deckMatch = path.match(/^\/api\/decks\/([a-zA-Z0-9_-]+)$/);
  if (deckMatch) {
    const deckId = deckMatch[1];
    if (request.method === "PATCH") {
      const existing = await db.prepare("SELECT * FROM flashcard_decks WHERE id = ? AND user_id = ?").bind(deckId, uid).first();
      if (!existing) return jsonResponse({ error: "Not found" }, 404);
      const body = await readJsonBody(request);
      const cards = Array.isArray(body.cards) ? body.cards.slice(0, 60) : parseJsonArray(existing.cards_json);
      const masteredCount = cards.filter((c) => c && c.confidence === "easy").length;
      await db
        .prepare("UPDATE flashcard_decks SET cards_json = ?, card_count = ?, mastered_count = ?, updated_at = ? WHERE id = ? AND user_id = ?")
        .bind(JSON.stringify(cards), cards.length, masteredCount, now, deckId, uid)
        .run();
      const updated = await db.prepare("SELECT * FROM flashcard_decks WHERE id = ? AND user_id = ?").bind(deckId, uid).first();
      return jsonResponse({ deck: mapDeck(updated) });
    }
    if (request.method === "DELETE") {
      await db.prepare("DELETE FROM flashcard_decks WHERE id = ? AND user_id = ?").bind(deckId, uid).run();
      return jsonResponse({ ok: true });
    }
  }

  // Activity
  if (path === "/api/activity" && request.method === "POST") {
    const body = await readJsonBody(request);
    const id = `act_${crypto.randomUUID().replace(/-/g, "").slice(0, 16)}`;
    const title = String(body.title || "").trim().slice(0, 240);
    const type = ["pdf", "python", "study", "chat", "notes"].includes(body.type) ? body.type : "chat";
    const targetRoute = String(body.targetRoute || "campus_assistant").slice(0, 60);
    const targetId = String(body.targetId || "").slice(0, 128);
    await db
      .prepare(
        `INSERT INTO activity (id, user_id, title, type, target_route, target_id, created_at, updated_at)
         VALUES (?, ?, ?, ?, ?, ?, ?, ?)`
      )
      .bind(id, uid, title, type, targetRoute, targetId, now, now)
      .run();
    const row = await db.prepare("SELECT * FROM activity WHERE id = ? AND user_id = ?").bind(id, uid).first();
    return jsonResponse({ id, activity: mapActivity(row) }, 201);
  }

  return null;
}

async function handleWorkersAi(request, env) {
  if (!env.AI) return jsonResponse({ error: "Workers AI binding unavailable" }, 503);
  const body = await readJsonBody(request);
  const requestedModel = String(body.model || DEFAULT_AI_MODEL).trim();
  const model = ALLOWED_AI_MODELS.has(requestedModel) ? requestedModel : DEFAULT_AI_MODEL;
  const messages = Array.isArray(body.messages) ? body.messages : [];
  if (messages.length === 0) return jsonResponse({ error: "Messages are required" }, 400);

  const temperature = Math.max(0, Math.min(1.5, Number(body.temperature ?? 0.5)));
  const max_tokens = Math.max(128, Math.min(8192, Number(body.maxTokens ?? 2048)));
  const stream = body.stream !== false;

  const runModel = async (targetModel) => {
    const payload = { messages, temperature, max_tokens, stream };
    return env.AI.run(targetModel, payload);
  };

  let result;
  let usedModel = model;
  try {
    result = await runModel(model);
  } catch (err) {
    if (model === FALLBACK_AI_MODEL) throw err;
    usedModel = FALLBACK_AI_MODEL;
    result = await runModel(FALLBACK_AI_MODEL);
  }

  if (stream && result instanceof ReadableStream) {
    return new Response(result, {
      headers: securityHeaders({
        "Content-Type": "text/event-stream; charset=utf-8",
        "Cache-Control": "no-store",
        "X-CampusMind-Model": usedModel,
      }),
    });
  }

  const text =
    typeof result === "string"
      ? result
      : result?.response ?? result?.choices?.[0]?.message?.content ?? JSON.stringify(result);
  return jsonResponse({ text, model: usedModel });
}

async function streamApkFromRelease(request) {
  const upstreamHeaders = new Headers();
  const range = request.headers.get("Range");
  if (range) upstreamHeaders.set("Range", range);
  upstreamHeaders.set("User-Agent", "CampusMind-Cloudflare-Worker/1.3.0");
  const upstream = await fetch(RELEASE_INFO.githubApkUrl, {
    method: request.method === "HEAD" ? "HEAD" : "GET",
    headers: upstreamHeaders,
    redirect: "follow",
  });
  if (!upstream.ok && upstream.status !== 206) {
    console.error(JSON.stringify({ message: "apk upstream fetch failed", status: upstream.status, url: RELEASE_INFO.githubApkUrl }));
    return Response.redirect(RELEASE_INFO.githubApkUrl, 302);
  }
  const headers = new Headers(securityHeaders({
    "Content-Type": "application/vnd.android.package-archive",
    "Content-Disposition": `attachment; filename="${RELEASE_INFO.apkFileName}"`,
    "Cache-Control": "public, max-age=3600",
    "Accept-Ranges": upstream.headers.get("Accept-Ranges") || "bytes",
  }));
  const contentLength = upstream.headers.get("Content-Length");
  if (contentLength) headers.set("Content-Length", contentLength);
  const contentRange = upstream.headers.get("Content-Range");
  if (contentRange) headers.set("Content-Range", contentRange);
  return new Response(request.method === "HEAD" ? null : upstream.body, { status: upstream.status, headers });
}

export default {
  async fetch(request, env, ctx) {
    const url = new URL(request.url);
    const path = url.pathname;
    console.log(JSON.stringify({ message: "incoming request", method: request.method, path }));
    try {
      if (path === "/health" && (request.method === "GET" || request.method === "HEAD")) {
        return jsonResponse({
          ok: true,
          service: "campusmind",
          database: "cloudflare-d1",
          ai: Boolean(env.AI),
          versionName: RELEASE_INFO.versionName,
          versionCode: RELEASE_INFO.versionCode,
          timestamp: new Date().toISOString(),
        });
      }

      if (path === "/latest.json" && (request.method === "GET" || request.method === "HEAD")) {
        return jsonResponse(
          {
            ...RELEASE_INFO,
            livePortalUrl: url.origin,
            directApkUrl: `${url.origin}/${RELEASE_INFO.apkFileName}`,
          },
          200,
          { "Cache-Control": "public, max-age=300" },
        );
      }

      if (path.startsWith("/api/auth/")) {
        const res = await handleAuth(request, env, path);
        if (res) return res;
      }

      if (path.startsWith("/api/")) {
        const auth = await authenticateRequest(request, env.DB);
        if (!auth) return jsonResponse({ error: "Session expired or invalid. Please sign in again." }, 401);

        if (path === "/api/ai/chat" && request.method === "POST") {
          return await handleWorkersAi(request, env);
        }

        const dataRes = await handleData(request, env, path, auth);
        if (dataRes) return dataRes;

        return jsonResponse({ error: "API route not found" }, 404);
      }

      if (request.method !== "GET" && request.method !== "HEAD") {
        return jsonResponse({ error: "Method not allowed" }, 405, { Allow: "GET, HEAD" });
      }

      if (path === "/download" || path === "/apk" || path === `/${RELEASE_INFO.apkFileName}`) {
        return await streamApkFromRelease(request);
      }

      if (path === "/" || path === "/index.html") {
        const html = renderLandingHtml(url.origin);
        return new Response(request.method === "HEAD" ? null : html, {
          status: 200,
          headers: securityHeaders({
            "Content-Type": "text/html; charset=utf-8",
            "Cache-Control": "public, max-age=300",
          }),
        });
      }

      return jsonResponse({ error: "Not found" }, 404);
    } catch (error) {
      const msg = error instanceof Error ? error.message : String(error);
      console.error(JSON.stringify({ message: "request failed", path, error: msg }));
      return jsonResponse({ error: "Internal server error" }, 500);
    }
  },
};
