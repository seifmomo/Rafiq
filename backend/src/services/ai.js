/**
 * Server-side AI proxy helpers. Provider keys stay in backend environment
 * variables (OPENAI_API_KEY or GEMINI_API_KEY); the Android APK never holds
 * an AI key. Both providers are called through their OpenAI-compatible
 * chat-completions endpoint.
 */

const SYSTEM_PROMPT =
  'You are RAFIQ, a warm AI accessibility assistant for people with disabilities. Keep answers clear, empathetic, and concise.';
const MAX_PROMPT_CHARS = 2000;
const MAX_HISTORY_ITEMS = 10;

/** Keeps only valid, non-empty history entries (role user/assistant) with bounded length. */
function normalizeHistory(history) {
  if (!Array.isArray(history)) return [];
  return history
    .filter((item) => item && typeof item.content === 'string' && item.content.trim())
    .map((item) => ({
      role: item.role === 'user' ? 'user' : 'assistant',
      content: item.content.trim().slice(0, MAX_PROMPT_CHARS),
    }))
    .slice(-MAX_HISTORY_ITEMS);
}

function buildMessages(prompt, history) {
  return [
    { role: 'system', content: SYSTEM_PROMPT },
    ...normalizeHistory(history),
    { role: 'user', content: prompt.trim() },
  ];
}

/** Chooses the configured provider (OpenAI first, then Gemini). Returns null when none is set. */
function aiConfig(env = process.env) {
  const openAiKey = (env.OPENAI_API_KEY || '').trim();
  const geminiKey = (env.GEMINI_API_KEY || '').trim();

  if (openAiKey) {
    return {
      key: openAiKey,
      url: env.OPENAI_BASE_URL || 'https://api.openai.com/v1/chat/completions',
      model: env.OPENAI_MODEL || 'gpt-4o-mini',
    };
  }
  if (geminiKey) {
    return {
      key: geminiKey,
      url:
        env.GEMINI_BASE_URL ||
        'https://generativelanguage.googleapis.com/v1beta/openai/chat/completions',
      model: env.GEMINI_MODEL || 'gemini-2.5-flash',
    };
  }
  return null;
}

/** Extracts the assistant reply text from an OpenAI-compatible response body. */
function parseReply(data) {
  const content = data && data.choices && data.choices[0] && data.choices[0].message
    ? data.choices[0].message.content
    : null;
  return typeof content === 'string' && content.trim() ? content.trim() : null;
}

async function requestReply({ prompt, history, config, fetchImpl = fetch }) {
  const response = await fetchImpl(config.url, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      Authorization: `Bearer ${config.key}`,
    },
    body: JSON.stringify({
      model: config.model,
      messages: buildMessages(prompt, history),
      max_tokens: 250,
    }),
  });

  if (!response.ok) {
    const error = new Error(`AI provider returned ${response.status}`);
    error.status = response.status;
    throw error;
  }

  const reply = parseReply(await response.json());
  if (!reply) throw new Error('AI provider returned an empty reply');
  return reply;
}

module.exports = {
  SYSTEM_PROMPT,
  MAX_PROMPT_CHARS,
  MAX_HISTORY_ITEMS,
  normalizeHistory,
  buildMessages,
  aiConfig,
  parseReply,
  requestReply,
};
