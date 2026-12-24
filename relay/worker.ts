// Cookie Vault sync relay — stores one encrypted payload per room id, read-once-ish with TTL.
// The payload is AES-GCM ciphertext (opaque to the relay); the key lives only in the QR.
interface Env {
  KV: KVNamespace;
}

const TTL_SECONDS = 3600;
const MAX_BODY = 512 * 1024;
const ROOM = /^[a-zA-Z0-9-]{6,64}$/;
const CORS = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Methods": "GET, POST, OPTIONS",
  "Access-Control-Allow-Headers": "Content-Type",
};

function json(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: { "Content-Type": "application/json", ...CORS },
  });
}

export default {
  async fetch(request: Request, env: Env): Promise<Response> {
    const url = new URL(request.url);
    if (request.method === "OPTIONS") {
      return new Response(null, { headers: CORS });
    }
    if (url.pathname === "/publish" && request.method === "POST") {
      const body = await request.text();
      if (body.length > MAX_BODY) return json({ error: "too large" }, 413);
      let parsed: { id?: string; payload?: string };
      try {
        parsed = JSON.parse(body);
      } catch {
        return json({ error: "bad json" }, 400);
      }
      const id = parsed.id ?? "";
      const payload = parsed.payload ?? "";
      if (!ROOM.test(id) || !payload) return json({ error: "bad id or payload" }, 400);
      await env.KV.put(id, payload, { expirationTtl: TTL_SECONDS });
      return json({ ok: true, id });
    }
    if (url.pathname === "/fetch" && request.method === "GET") {
      const id = url.searchParams.get("id") ?? "";
      if (!ROOM.test(id)) return json({ error: "bad id" }, 400);
      const payload = await env.KV.get(id);
      if (payload === null) return json({ error: "not found or expired" }, 404);
      return json({ id, payload });
    }
    if (url.pathname === "/" || url.pathname === "/health") {
      return json({ service: "cookievault-relay", ok: true });
    }
    return json({ error: "not found" }, 404);
  },
};
