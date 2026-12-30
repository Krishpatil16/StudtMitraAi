const RELEASE_INFO = {
  appName: "CampusMind",
  packageId: "com.aistudio.campusmindai.kqvtxm",
  versionName: "1.2.0",
  versionCode: 3,
  minSdk: 24,
  targetSdk: 37,
  apkFileName: "CampusMind-v1.2.0-debug.apk",
  apkSizeBytes: 33617419,
  apkSizeLabel: "32.1 MB",
  sha256: "def42dfbe424915565873b396e13955365b6fcc2d76e298c7397bd5978eecaeb",
  githubRepo: "https://github.com/Krishpatil16/StudtMitraAi",
  githubReleaseUrl: "https://github.com/Krishpatil16/StudtMitraAi/releases/tag/v1.2.0",
  githubApkUrl: "https://github.com/Krishpatil16/StudtMitraAi/releases/download/v1.2.0/CampusMind-v1.2.0-debug.apk",
};

function securityHeaders(extra = {}) {
  return {
    "X-Content-Type-Options": "nosniff",
    "Referrer-Policy": "strict-origin-when-cross-origin",
    ...extra,
  };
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
  <meta name="description" content="Download CampusMind v${RELEASE_INFO.versionName} Android APK — 6 AI Personas, Citation-Backed PDF Q&A, AI Studio, Study Planner, Notes, MCQs & Flashcards." />
  <link rel="preconnect" href="https://fonts.googleapis.com" />
  <link rel="preconnect" href="https://fonts.gstatic.com" crossorigin />
  <link href="https://fonts.googleapis.com/css2?family=JetBrains+Mono:wght@500;600&family=Plus+Jakarta+Sans:wght@400;500;600;700;800&family=Space+Grotesk:wght@600;700&display=swap" rel="stylesheet" />
  <style>
    :root {
      --bg: #F7F6FE;
      --surface: #FFFFFF;
      --surface-muted: #ECE9FB;
      --border: #E6E2F8;
      --text: #1F1C3A;
      --muted: #6B678A;
      --purple: #7554F9;
      --purple-dark: #6240F0;
      --purple-light: #9175FF;
      --mint-bg: #E3F9EC;
      --mint-fg: #15803D;
      --amber-bg: #FEF7DB;
      --amber-fg: #B45309;
      --blue-bg: #E6F0FF;
      --blue-fg: #2563EB;
      --peach-bg: #FFEDE0;
      --peach-fg: #EA580C;
      --pink-bg: #F6E8FF;
      --pink-fg: #9333EA;
    }
    * { box-sizing: border-box; }
    body {
      margin: 0;
      background: var(--bg);
      color: var(--text);
      font-family: "Plus Jakarta Sans", system-ui, -apple-system, sans-serif;
      line-height: 1.55;
    }
    .container {
      max-width: 1040px;
      margin: 0 auto;
      padding: 24px 18px 64px;
    }
    .topbar {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 12px;
      margin-bottom: 22px;
      flex-wrap: wrap;
    }
    .brand {
      display: flex;
      align-items: center;
      gap: 12px;
    }
    .brand-icon {
      width: 44px;
      height: 44px;
      border-radius: 14px;
      background: linear-gradient(135deg, var(--purple-light), var(--purple), var(--purple-dark));
      color: #fff;
      display: grid;
      place-items: center;
      font-family: "Space Grotesk", sans-serif;
      font-weight: 700;
      font-size: 19px;
      box-shadow: 0 8px 20px rgba(117, 84, 249, 0.28);
    }
    .brand h1 {
      margin: 0;
      font-family: "Space Grotesk", sans-serif;
      font-size: 20px;
      font-weight: 700;
      letter-spacing: -0.02em;
    }
    .brand span {
      display: block;
      font-size: 12px;
      color: var(--muted);
      font-weight: 600;
    }
    .pill-row {
      display: flex;
      gap: 8px;
      flex-wrap: wrap;
      align-items: center;
    }
    .pill {
      display: inline-flex;
      align-items: center;
      gap: 6px;
      padding: 6px 12px;
      border-radius: 999px;
      font-size: 12px;
      font-weight: 700;
      background: var(--surface);
      border: 1px solid var(--border);
      color: var(--text);
      text-decoration: none;
    }
    .pill.mint { background: var(--mint-bg); color: var(--mint-fg); border-color: transparent; }
    .hero {
      background: linear-gradient(125deg, #8C6EFF 0%, #7554F9 52%, #5B3FD9 100%);
      border-radius: 24px;
      padding: 32px 28px;
      color: #fff;
      box-shadow: 0 20px 45px rgba(91, 63, 217, 0.24);
      display: grid;
      grid-template-columns: 1.35fr 0.9fr;
      gap: 24px;
      align-items: center;
    }
    @media (max-width: 780px) {
      .hero { grid-template-columns: 1fr; padding: 24px 20px; }
    }
    .hero h2 {
      margin: 0 0 10px;
      font-family: "Space Grotesk", sans-serif;
      font-size: clamp(26px, 4vw, 36px);
      line-height: 1.15;
    }
    .hero p {
      margin: 0 0 20px;
      color: rgba(255, 255, 255, 0.92);
      font-size: 15px;
      max-width: 560px;
    }
    .cta-group {
      display: flex;
      flex-wrap: wrap;
      gap: 10px;
      align-items: center;
    }
    .btn-primary {
      display: inline-flex;
      align-items: center;
      gap: 8px;
      background: #fff;
      color: var(--purple-dark);
      padding: 13px 20px;
      border-radius: 14px;
      font-weight: 800;
      font-size: 15px;
      text-decoration: none;
      box-shadow: 0 8px 18px rgba(15, 23, 42, 0.14);
      transition: transform 0.15s ease;
    }
    .btn-primary:hover { transform: translateY(-1px); }
    .btn-secondary {
      display: inline-flex;
      align-items: center;
      gap: 8px;
      background: rgba(255, 255, 255, 0.15);
      color: #fff;
      border: 1px solid rgba(255, 255, 255, 0.35);
      padding: 12px 16px;
      border-radius: 14px;
      font-weight: 700;
      font-size: 14px;
      text-decoration: none;
      cursor: pointer;
    }
    .release-box {
      background: rgba(17, 14, 42, 0.28);
      border: 1px solid rgba(255, 255, 255, 0.22);
      border-radius: 18px;
      padding: 18px;
      backdrop-filter: blur(8px);
    }
    .release-row {
      display: flex;
      justify-content: space-between;
      gap: 10px;
      font-size: 13px;
      padding: 6px 0;
      border-bottom: 1px solid rgba(255, 255, 255, 0.12);
    }
    .release-row:last-child { border-bottom: none; }
    .release-row span { color: rgba(255, 255, 255, 0.78); }
    .release-row strong { font-family: "JetBrains Mono", monospace; font-size: 12px; }
    .section-title {
      margin: 28px 0 12px;
      font-family: "Space Grotesk", sans-serif;
      font-size: 20px;
      font-weight: 700;
      display: flex;
      align-items: center;
      gap: 8px;
    }
    .grid {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(230px, 1fr));
      gap: 14px;
    }
    .card {
      background: var(--surface);
      border: 1px solid var(--border);
      border-radius: 18px;
      padding: 18px;
      box-shadow: 0 2px 8px rgba(31, 28, 58, 0.03);
    }
    .badge {
      display: inline-block;
      padding: 4px 10px;
      border-radius: 10px;
      font-size: 12px;
      font-weight: 700;
      margin-bottom: 10px;
    }
    .b-lav { background: var(--surface-muted); color: var(--purple-dark); }
    .b-blue { background: var(--blue-bg); color: var(--blue-fg); }
    .b-mint { background: var(--mint-bg); color: var(--mint-fg); }
    .b-amber { background: var(--amber-bg); color: var(--amber-fg); }
    .b-peach { background: var(--peach-bg); color: var(--peach-fg); }
    .b-pink { background: var(--pink-bg); color: var(--pink-fg); }
    .card h3 { margin: 0 0 6px; font-size: 16px; }
    .card p { margin: 0; font-size: 13.5px; color: var(--muted); }
    .mono-box {
      margin-top: 10px;
      background: #14182B;
      color: #E6E9FA;
      font-family: "JetBrains Mono", monospace;
      font-size: 12px;
      padding: 12px 14px;
      border-radius: 12px;
      overflow-x: auto;
      display: flex;
      justify-content: space-between;
      align-items: center;
      gap: 10px;
    }
    .copy-btn {
      background: var(--purple);
      color: #fff;
      border: none;
      border-radius: 8px;
      padding: 6px 10px;
      font-size: 12px;
      font-weight: 700;
      cursor: pointer;
      white-space: nowrap;
    }
    .steps {
      margin: 0;
      padding-left: 20px;
      color: var(--muted);
      font-size: 14px;
    }
    .steps li { margin-bottom: 6px; }
    footer {
      margin-top: 34px;
      padding-top: 18px;
      border-top: 1px solid var(--border);
      display: flex;
      justify-content: space-between;
      flex-wrap: wrap;
      gap: 12px;
      font-size: 13px;
      color: var(--muted);
    }
    footer a { color: var(--purple-dark); text-decoration: none; font-weight: 600; }
  </style>
</head>
<body>
  <div class="container">
    <div class="topbar">
      <div class="brand">
        <div class="brand-icon">CM</div>
        <div>
          <h1>CampusMind</h1>
          <span>AI-Powered University Study Companion</span>
        </div>
      </div>
      <div class="pill-row">
        <span class="pill mint">Live on Cloudflare Workers</span>
        <a class="pill" href="${manifestUrl}">latest.json</a>
        <a class="pill" href="${RELEASE_INFO.githubRepo}" target="_blank" rel="noopener">GitHub Repo</a>
      </div>
    </div>

    <section class="hero">
      <div>
        <h2>Your Smart College AI Partner, Now on v${RELEASE_INFO.versionName}</h2>
        <p>
          6 specialized AI tutors, citation-backed PDF Q&amp;A with comparison tables, AI Studio (diagrams, graphs, explainer storyboards, answer grader &amp; formula maps), Study Planner with Pomodoro, and persistent account memory.
        </p>
        <div class="cta-group">
          <a class="btn-primary" href="${apkDirectUrl}" download="${RELEASE_INFO.apkFileName}">
            Download Android APK (${RELEASE_INFO.apkSizeLabel})
          </a>
          <button class="btn-secondary" type="button" onclick="copyText('${apkDirectUrl}', this)">
            Copy Live APK Link
          </button>
          <a class="btn-secondary" href="${RELEASE_INFO.githubReleaseUrl}" target="_blank" rel="noopener">
            Release Notes
          </a>
        </div>
      </div>

      <div class="release-box">
        <div class="release-row"><span>Version</span><strong>v${RELEASE_INFO.versionName} (Build ${RELEASE_INFO.versionCode})</strong></div>
        <div class="release-row"><span>Build Type</span><strong>Debug APK (Signed)</strong></div>
        <div class="release-row"><span>Android Support</span><strong>Android 7.0+ (API ${RELEASE_INFO.minSdk}–${RELEASE_INFO.targetSdk})</strong></div>
        <div class="release-row"><span>File Size</span><strong>${RELEASE_INFO.apkSizeLabel}</strong></div>
        <div class="release-row"><span>Package ID</span><strong>${RELEASE_INFO.packageId}</strong></div>
      </div>
    </section>

    <h2 class="section-title">What's New in v${RELEASE_INFO.versionName}</h2>
    <div class="grid">
      <div class="card">
        <span class="badge b-lav">Brand &amp; AI Engine</span>
        <h3>CampusMind Rebrand &amp; Model Presets</h3>
        <p>Restored CampusMind branding everywhere with 1-tap Gemini &amp; free OpenRouter presets in Settings, 404/unsupported model auto-failover, and automatic thinkingConfig fallback.</p>
      </div>
      <div class="card">
        <span class="badge b-mint">Notes &amp; Quiz</span>
        <h3>Configurable MCQs &amp; Live Decks</h3>
        <p>Pick 5, 10, or 15 MCQs and 6, 10, or 12 Flashcards per generation, with live Firestore state updates while practicing.</p>
      </div>
      <div class="card">
        <span class="badge b-blue">Dashboard &amp; UX</span>
        <h3>Studio Shortcuts &amp; Copy Feedback</h3>
        <p>Quick Models switcher pill on the Dashboard, AI Studio &amp; Answer Grader cards on wide screens, and instant clipboard copy feedback.</p>
      </div>
    </div>

    <h2 class="section-title">Core Capabilities</h2>
    <div class="grid">
      <div class="card">
        <span class="badge b-lav">6 AI Personas</span>
        <h3>Campus, Python, Writing, Planner, Research &amp; Coding</h3>
        <p>Supports English, Hinglish, and Hindi with tailored system prompts and starter workflows.</p>
      </div>
      <div class="card">
        <span class="badge b-peach">PDF RAG Q&amp;A</span>
        <h3>Grounded Page Citations</h3>
        <p>Upload course PDFs, inspect pages with the built-in viewer, compare documents side by side, and export revision notes.</p>
      </div>
      <div class="card">
        <span class="badge b-pink">AI Studio</span>
        <h3>Diagrams, Graphs, Grader &amp; Mind Maps</h3>
        <p>Plot math functions, grade 10-mark exam answers against rubrics, generate formula sheets, and play narrated storyboards.</p>
      </div>
      <div class="card">
        <span class="badge b-amber">Planner &amp; Voice</span>
        <h3>Pomodoro Focus &amp; Neural Voice</h3>
        <p>Track exam countdowns, 7-day focus minutes, daily revision notifications, and listen to answers in natural voice.</p>
      </div>
    </div>

    <h2 class="section-title">Install Guide &amp; Checksum</h2>
    <div class="card">
      <ol class="steps">
        <li>Tap <strong>Download Android APK</strong> above to download <code>${RELEASE_INFO.apkFileName}</code>.</li>
        <li>Open the downloaded file on your Android phone and allow <em>Install unknown apps</em> for your browser/files app if prompted.</li>
        <li>Sign in with Google inside <strong>CampusMind</strong> to sync your profile, memories, PDFs, and study progress.</li>
      </ol>
      <div class="mono-box">
        <span>SHA-256: ${RELEASE_INFO.sha256}</span>
        <button class="copy-btn" type="button" onclick="copyText('${RELEASE_INFO.sha256}', this)">Copy SHA-256</button>
      </div>
    </div>

    <footer>
      <span>CampusMind v${RELEASE_INFO.versionName} • Edge-delivered via Cloudflare Workers</span>
      <span><a href="${apkDirectUrl}">Direct APK</a> · <a href="${manifestUrl}">JSON Manifest</a> · <a href="${RELEASE_INFO.githubReleaseUrl}" target="_blank" rel="noopener">GitHub Release</a></span>
    </footer>
  </div>

  <script>
    async function copyText(value, btn) {
      const original = btn.textContent;
      try {
        await navigator.clipboard.writeText(value);
        btn.textContent = "Copied!";
      } catch {
        btn.textContent = "Copy failed";
      }
      setTimeout(() => { btn.textContent = original; }, 1600);
    }
  </script>
</body>
</html>`;
}

async function streamApkFromRelease(request) {
  const upstreamHeaders = new Headers();
  const range = request.headers.get("Range");
  if (range) upstreamHeaders.set("Range", range);
  upstreamHeaders.set("User-Agent", "CampusMind-Cloudflare-Worker/1.2.0");

  const upstream = await fetch(RELEASE_INFO.githubApkUrl, {
    method: request.method === "HEAD" ? "HEAD" : "GET",
    headers: upstreamHeaders,
    redirect: "follow",
  });

  if (!upstream.ok && upstream.status !== 206) {
    console.error(JSON.stringify({
      message: "apk upstream fetch failed",
      status: upstream.status,
      url: RELEASE_INFO.githubApkUrl,
    }));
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

  return new Response(request.method === "HEAD" ? null : upstream.body, {
    status: upstream.status,
    headers,
  });
}

export default {
  async fetch(request, env, ctx) {
    const url = new URL(request.url);
    const path = url.pathname;

    console.log(JSON.stringify({
      message: "incoming request",
      method: request.method,
      path,
    }));

    try {
      if (request.method !== "GET" && request.method !== "HEAD") {
        return Response.json(
          { error: "Method not allowed" },
          { status: 405, headers: securityHeaders({ Allow: "GET, HEAD" }) },
        );
      }

      if (path === "/health") {
        return Response.json(
          {
            ok: true,
            service: "campusmind",
            versionName: RELEASE_INFO.versionName,
            versionCode: RELEASE_INFO.versionCode,
            timestamp: new Date().toISOString(),
          },
          { headers: securityHeaders({ "Cache-Control": "no-store" }) },
        );
      }

      if (path === "/latest.json") {
        return Response.json(
          {
            ...RELEASE_INFO,
            livePortalUrl: url.origin,
            directApkUrl: `${url.origin}/${RELEASE_INFO.apkFileName}`,
          },
          { headers: securityHeaders({ "Cache-Control": "public, max-age=300" }) },
        );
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

      return Response.json(
        {
          error: "Not found",
          routes: ["/", "/download", `/${RELEASE_INFO.apkFileName}`, "/latest.json", "/health"],
        },
        { status: 404, headers: securityHeaders() },
      );
    } catch (error) {
      const msg = error instanceof Error ? error.message : String(error);
      console.error(JSON.stringify({ message: "request failed", path, error: msg }));
      return Response.json(
        { error: "Internal server error" },
        { status: 500, headers: securityHeaders() },
      );
    }
  },
};
