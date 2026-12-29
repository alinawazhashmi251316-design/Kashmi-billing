export default {
  async fetch(request, env) {
    const cors = {
      "Access-Control-Allow-Origin": "*",
      "Access-Control-Allow-Methods": "POST, OPTIONS",
      "Access-Control-Allow-Headers": "Content-Type"
    };
    if (request.method === "OPTIONS") return new Response(null, { headers: cors });

    const url = new URL(request.url);
    if (request.method !== "POST" || !url.pathname.endsWith("/scan")) {
      return new Response(JSON.stringify({ error: "POST /scan expected" }), {
        status: 404,
        headers: { ...cors, "Content-Type": "application/json" }
      });
    }

    try {
      const { imageBase64, mimeType = "image/jpeg" } = await request.json();
      if (!imageBase64 || !env.GEMINI_API_KEY) {
        return new Response(JSON.stringify({ error: "Missing image or GEMINI_API_KEY" }), {
          status: 400,
          headers: { ...cors, "Content-Type": "application/json" }
        });
      }

      const prompt = 'Extract from this electrical store bill image and return ONLY JSON: {"hsnCodes":["8414"],"billNo":"","nug":0,"amount":0,"cancelled":false}';
      const res = await fetch(
        `https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=${env.GEMINI_API_KEY}`,
        {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({
            contents: [{
              parts: [
                { text: prompt },
                { inlineData: { mimeType, data: imageBase64 } }
              ]
            }],
            generationConfig: { responseMimeType: "application/json" }
          })
        }
      );

      const raw = await res.json();
      const text = raw?.candidates?.[0]?.content?.parts?.[0]?.text || "{}";
      return new Response(text, {
        status: res.ok ? 200 : res.status,
        headers: { ...cors, "Content-Type": "application/json" }
      });
    } catch (err) {
      return new Response(JSON.stringify({ error: err.message || "Scan failed" }), {
        status: 500,
        headers: { ...cors, "Content-Type": "application/json" }
      });
    }
  }
};
