const express = require('express');
const db = require('../config/database');
const { authenticateToken } = require('../middleware/auth');
const { pointsForAction } = require('../services/scoring');

const router = express.Router();

// GET /api/scoreboard
router.get('/', async (req, res) => {
  try {
    const limit = Math.min(parseInt(req.query.limit) || 50, 200);
    const offset = parseInt(req.query.offset) || 0;

    const result = await db.query(
      `SELECT id, display_name, total_points
       FROM users
       ORDER BY total_points DESC, created_at ASC
       LIMIT $1 OFFSET $2`,
      [limit, offset]
    );

    const countResult = await db.query('SELECT COUNT(*) FROM users');
    const total = parseInt(countResult.rows[0].count, 10);

    res.json({
      leaderboard: result.rows,
      total,
      limit,
      offset,
    });
  } catch (error) {
    console.error('Scoreboard error:', error);
    res.status(500).json({ error: 'Failed to fetch leaderboard' });
  }
});

// GET /api/scoreboard/my-rank
router.get('/my-rank', authenticateToken, async (req, res) => {
  try {
    const rankResult = await db.query(
      `SELECT COUNT(*) + 1 AS rank FROM users
       WHERE total_points > (SELECT total_points FROM users WHERE id = $1)`,
      [req.user.id]
    );

    const userResult = await db.query(
      'SELECT total_points FROM users WHERE id = $1',
      [req.user.id]
    );

    if (userResult.rows.length === 0) {
      return res.status(404).json({ error: 'User not found' });
    }

    const rank = parseInt(rankResult.rows[0].rank, 10);
    const totalPoints = userResult.rows[0].total_points;

    const aboveResult = await db.query(
      `SELECT id, display_name, total_points FROM users
       WHERE total_points > $1
       ORDER BY total_points ASC, created_at ASC
       LIMIT 2`,
      [totalPoints]
    );

    const belowResult = await db.query(
      `SELECT id, display_name, total_points FROM users
       WHERE total_points < $1
       ORDER BY total_points DESC, created_at ASC
       LIMIT 2`,
      [totalPoints]
    );

    res.json({
      rank,
      totalPoints,
      nearbyAbove: aboveResult.rows.reverse(),
      nearbyBelow: belowResult.rows,
    });
  } catch (error) {
    console.error('My rank error:', error);
    res.status(500).json({ error: 'Failed to fetch rank' });
  }
});

// POST /api/scoreboard/points  { action: "chat_message" | "voice_command" | "add_place" }
// Clients report what they did, never how many points to add.
router.post('/points', authenticateToken, async (req, res) => {
  try {
    const action = req.body?.action;
    const points = pointsForAction(action);
    if (points === null) {
      return res.status(400).json({ error: 'Unknown score action' });
    }

    const result = await db.withTransaction(async (client) => {
      const updated = await client.query(
        'UPDATE users SET total_points = total_points + $1 WHERE id = $2 RETURNING total_points',
        [points, req.user.id]
      );
      if (updated.rows.length === 0) return null;

      await client.query(
        `INSERT INTO score_events (user_id, points, reason)
         VALUES ($1, $2, $3)`,
        [req.user.id, points, action]
      );
      return updated.rows[0].total_points;
    });

    if (result === null) {
      return res.status(404).json({ error: 'User not found' });
    }

    res.json({ totalPoints: result, pointsAdded: points });
  } catch (error) {
    console.error('Add points error:', error);
    res.status(500).json({ error: 'Failed to add points' });
  }
});

module.exports = router;
