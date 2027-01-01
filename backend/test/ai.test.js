const test = require('node:test');
const assert = require('node:assert/strict');

const {
  SYSTEM_PROMPT,
  MAX_PROMPT_CHARS,
  MAX_HISTORY_ITEMS,
  normalizeHistory,
  buildMessages,
  aiConfig,
  parseReply,
  requestReply,
} = require('../src/services/ai');

test('normalizeHistory keeps valid turns, bounds length and count', () => {
  const history = Array.from({ length: 15 }, (_, i) => ({
    role: i % 2 === 0 ? 'user' : 'assistant',
    content: `turn ${i}`,
  }));
  const normalized = normalizeHistory(history);
  assert.equal(normalized.length, MAX_HISTORY_ITEMS);
  assert.equal(normalized[0].content, 'turn 5');
  assert.equal(normalized[normalized.length - 1].content, 'turn 14');

  assert.deepEqual(normalizeHistory('nope'), []);
  assert.deepEqual(
    normalizeHistory([
      { role: 'user', content: '   ' },
      { role: 'system', content: 'ignored role becomes assistant' },
      null,
      { role: 'user', content: 42 },
    ]),
    [{ role: 'assistant', content: 'ignored role becomes assistant' }]
  );
});

test('normalizeHistory truncates overly long turns', () => {
  const long = 'a'.repeat(MAX_PROMPT_CHARS + 50);
  const [item] = normalizeHistory([{ role: 'user', content: long }]);
  assert.equal(item.content.length, MAX_PROMPT_CHARS);
});

test('buildMessages puts system prompt first, history in the middle, prompt last', () => {
  const messages = buildMessages('  Hello  ', [{ role: 'user', content: 'hi' }]);
  assert.deepEqual(messages, [
    { role: 'system', content: SYSTEM_PROMPT },
    { role: 'user', content: 'hi' },
    { role: 'user', content: 'Hello' },
  ]);
});

test('aiConfig prefers OpenAI, falls back to Gemini, returns null when unset', () => {
  assert.equal(aiConfig({}), null);
  assert.equal(aiConfig({ OPENAI_API_KEY: '   ' }), null);

  const openai = aiConfig({ OPENAI_API_KEY: 'sk-test', GEMINI_API_KEY: 'gm-test' });
  assert.equal(openai.key, 'sk-test');
  assert.equal(openai.model, 'gpt-4o-mini');
  assert.match(openai.url, /^https:\/\/api\.openai\.com/);

  const gemini = aiConfig({ GEMINI_API_KEY: 'gm-test' });
  assert.equal(gemini.key, 'gm-test');
  assert.equal(gemini.model, 'gemini-2.5-flash');
  assert.match(gemini.url, /generativelanguage\.googleapis\.com/);

  const custom = aiConfig({
    GEMINI_API_KEY: 'gm-test',
    GEMINI_BASE_URL: 'https://proxy.example/v1/chat',
    GEMINI_MODEL: 'custom-model',
  });
  assert.equal(custom.url, 'https://proxy.example/v1/chat');
  assert.equal(custom.model, 'custom-model');
});

test('parseReply extracts trimmed content and rejects malformed replies', () => {
  assert.equal(parseReply({ choices: [{ message: { content: '  Hi there  ' } }] }), 'Hi there');
  assert.equal(parseReply({ choices: [{ message: { content: '   ' } }] }), null);
  assert.equal(parseReply({ choices: [] }), null);
  assert.equal(parseReply(null), null);
});

test('requestReply posts messages and returns the parsed reply', async () => {
  let captured;
  const fakeFetch = async (url, options) => {
    captured = { url, options };
    return {
      ok: true,
      status: 200,
      json: async () => ({ choices: [{ message: { content: 'Stay hydrated.' } }] }),
    };
  };

  const reply = await requestReply({
    prompt: 'Any advice?',
    history: [{ role: 'assistant', content: 'Hello!' }],
    config: { key: 'sk-test', url: 'https://api.example/v1/chat', model: 'test-model' },
    fetchImpl: fakeFetch,
  });

  assert.equal(reply, 'Stay hydrated.');
  assert.equal(captured.url, 'https://api.example/v1/chat');
  assert.equal(captured.options.headers.Authorization, 'Bearer sk-test');
  const body = JSON.parse(captured.options.body);
  assert.equal(body.model, 'test-model');
  assert.equal(body.messages[0].role, 'system');
  assert.equal(body.messages.at(-1).content, 'Any advice?');
});

test('requestReply surfaces provider HTTP errors with status', async () => {
  const fakeFetch = async () => ({ ok: false, status: 429, json: async () => ({}) });
  await assert.rejects(
    () =>
      requestReply({
        prompt: 'Hi',
        config: { key: 'k', url: 'https://api.example/v1/chat', model: 'm' },
        fetchImpl: fakeFetch,
      }),
    (error) => error.status === 429
  );
});

test('requestReply rejects an empty reply', async () => {
  const fakeFetch = async () => ({
    ok: true,
    status: 200,
    json: async () => ({ choices: [{ message: { content: '' } }] }),
  });
  await assert.rejects(
    () =>
      requestReply({
        prompt: 'Hi',
        config: { key: 'k', url: 'https://api.example/v1/chat', model: 'm' },
        fetchImpl: fakeFetch,
      }),
    /empty reply/
  );
});
