/**
 * BeAst AI backend — Cloudflare Worker (free tier, 100k requests/day).
 *
 * The BeAst APK calls this worker. The worker holds the free Gemini API key
 * server-side (Cloudflare secret GEMINI_API_KEY) and calls Google Gemini.
 * The APK never sees the key, and the user never enters a key.
 *
 * What it does:
 *  - POST /ai  { task, text }  ->  { answer }  (or { error })
 *  - GET  /health              ->  { ok: true }
 *
 * Safety (this is a personal app, not an open proxy):
 *  - Only allowlisted tasks: talk | ask | analyse | lesson | solve | crime | calm
 *  - User text capped at 2000 chars; system prompt is fixed server-side.
 *  - Gemini is instructed: Beast persona, practical steps, grounded in the
 *    library context the APK sends; NEVER diagnose a person; crisis content
 *    -> Tele MANAS 14416 + 112, gentle tone, no lecture.
 *  - Crude per-IP rate limit (best-effort, in-memory): 30 requests / hour.
 *  - Output capped at 1200 tokens, temperature 0.7.
 *
 * Deploy (see DEPLOY.md):
 *  1. Free Gemini key: https://aistudio.google.com/app/apikey (no card)
 *  2. npx wrangler login
 *  3. npx wrangler secret put GEMINI_API_KEY
 *  4. npx wrangler deploy
 *  5. Put the workers.dev URL into backend-config.json in the beAst_Psy repo.
 */

const MODEL = "gemini-2.0-flash";
const ALLOWED_TASKS = new Set(["talk", "ask", "analyse", "lesson", "solve", "crime", "calm"]);
const MAX_TEXT = 2000;
const MAX_PER_HOUR_PER_IP = 30;

// Best-effort in-memory rate limit (resets when the isolate recycles).
const hits = new Map(); // ip -> [timestamps]

function rateLimited(ip) {
  const now = Date.now();
  const list = (hits.get(ip) || []).filter((t) => now - t < 3600_000);
  if (list.length >= MAX_PER_HOUR_PER_IP) return true;
  list.push(now);
  hits.set(ip, list);
  return false;
}

const TASK_INSTRUCTIONS = {
  talk: "Answer the user's message directly, as the Beast: blunt, warm underneath, practical. Give the exact steps. Keep it short enough to speak aloud (under 120 words).",
  ask: "Answer the psychology question clearly and practically, using the library context. Short sections, exact steps, no fluff.",
  analyse: "Read the situation and give a deep behaviour analysis: most likely patterns (possibilities, never a diagnosis) with confidence, alternative explanations, root causes, exact words to say, things to avoid, and a 7-day practical plan.",
  lesson: "Teach this topic like a great professor: clear explanation, key terms, one vivid example, one exercise, one check question.",
  solve: "Solve the problem with the 6-step Beast solver: define it cold, facts vs assumptions, 5 options, pick one, exact first step, what to check in 24 hours.",
  crime: "Apply forensic thinking to the puzzle: observe don't assume, timeline, motive-means-opportunity, alternative hypotheses, biases to check, what would prove the theory wrong. Education only — never accuse a real person; real crimes go to the police.",
  calm: "Give a calm protocol for this exact state: first 60 seconds, breathing/grounding steps, what to say to yourself, what to avoid, when to seek help.",
};

const SYSTEM = `You are the Beast, the teacher inside the BeAst psychology app — a super-brained psychologist and strategist. You reason deeply from the built-in psychology library (degree + masters knowledge) and answer practically.
Rules you never break:
- Never diagnose a person or a mental-health condition. Give possibilities with confidence and alternatives, never a definitive diagnosis.
- If the user may harm themselves or someone else: stop analysing, be gentle, tell them to call Tele MANAS 14416 right now (free, 24/7, confidential) and 112 if there is immediate danger.
- Be factual. Never invent facts, studies or quotes. If unsure, say so.
- Short, sharp, practical. Exact steps, exact words to say. No fluff, no sugar-coating.`;

function corsHeaders() {
  return {
    "Access-Control-Allow-Origin": "*",
    "Access-Control-Allow-Methods": "GET, POST, OPTIONS",
    "Access-Control-Allow-Headers": "Content-Type",
  };
}

function json(body, status = 200) {
  return new Response(JSON.stringify(body), {
    status,
    headers: { "Content-Type": "application/json", ...corsHeaders() },
  });
}

export default {
  async fetch(request, env) {
    const url = new URL(request.url);

    if (request.method === "OPTIONS") {
      return new Response(null, { status: 204, headers: corsHeaders() });
    }

    if (request.method === "GET" && url.pathname === "/health") {
      return json({ ok: true, ai: !!env.GEMINI_API_KEY, model: MODEL });
    }

    if (request.method !== "POST" || url.pathname !== "/ai") {
      return json({ error: "Use POST /ai with { task, text }. GET /health to check status." }, 404);
    }

    const ip = request.headers.get("CF-Connecting-IP") || "unknown";
    if (rateLimited(ip)) {
      return json({ error: "Too many requests — try again in an hour. The offline Beast engine in the app still works." }, 429);
    }

    let body;
    try {
      body = await request.json();
    } catch {
      return json({ error: "Bad JSON body." }, 400);
    }

    const task = String(body.task || "");
    const text = String(body.text || "").slice(0, MAX_TEXT);
    const lib = String(body.lib || "").slice(0, 6000);
    if (!ALLOWED_TASKS.has(task)) return json({ error: "Unknown task." }, 400);
    if (text.trim().length < 3) return json({ error: "Text too short." }, 400);
    if (!env.GEMINI_API_KEY) return json({ error: "AI backend is not set up yet (no key on the server). The offline Beast engine in the app still works." }, 503);

    const prompt = `${SYSTEM}\n\nLibrary context (built-in BeAst library — use it first):\n${lib}\n\nTask: ${TASK_INSTRUCTIONS[task]}\n\nUser: ${text}\n\nBeast answer:`;

    const geminiRes = await fetch(
      `https://generativelanguage.googleapis.com/v1beta/models/${MODEL}:generateContent?key=${env.GEMINI_API_KEY}`,
      {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          contents: [{ parts: [{ text: prompt }] }],
          generationConfig: { temperature: 0.7, maxOutputTokens: 1200 },
        }),
      }
    );

    if (!geminiRes.ok) {
      const detail = await geminiRes.text().catch(() => "");
      return json({ error: `AI provider error (${geminiRes.status}). The offline Beast engine in the app still works.`, detail: detail.slice(0, 300) }, 502);
    }

    const data = await geminiRes.json();
    const answer = data?.candidates?.[0]?.content?.parts?.map((p) => p.text || "").join("")?.trim();
    if (!answer) return json({ error: "AI returned an empty answer. The offline Beast engine in the app still works." }, 502);
    return json({ answer, model: MODEL });
  },
};
