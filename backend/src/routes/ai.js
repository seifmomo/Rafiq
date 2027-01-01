const express = require('express');
const { authenticateToken } = require('../middleware/auth');
const { aiConfig, requestReply, MAX_PROMPT_CHARS } = require('../services/ai');

const router = express.Router();

// POST /api/ai/chat  { prompt, history?: [{ role, content }] }
router.post('/chat', authenticateToken, async (req, res) => {
  const prompt = typeof req.body?.prompt === 'string' ? req.body.prompt.trim() : '';
  if (!prompt) {
    return res.status(400).json({ error: 'Prompt is required' });
  }
  if (prompt.length > MAX_PROMPT_CHARS) {
    return res.status(400).json({ error: `Prompt must be ${MAX_PROMPT_CHARS} characters or fewer` });
  }

  const config = aiConfig();
  if (!config) {
    return res.status(503).json({ error: 'AI assistant is not configured on the server' });
  }

  try {
    const reply = await requestReply({ prompt, history: req.body?.history, config });
    res.json({ reply });
  } catch (error) {
    console.error('AI chat error:', error.message);
    const status = error.status === 429 ? 429 : 502;
    res.status(status).json({ error: 'AI assistant is temporarily unavailable' });
  }
});

module.exports = router;
