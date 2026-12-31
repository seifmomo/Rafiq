const express = require('express');
const db = require('../config/database');
const { authenticateToken, requireRole } = require('../middleware/auth');
const { assistantJson, bookingJson } = require('../services/serializers');
const { BOOKING_SELECT } = require('../services/bookingSelect');
const { isUuid } = require('../services/marketplace');

const router = express.Router();

// Every admin route requires a valid token AND role = 'admin' in the database.
router.use(authenticateToken, requireRole('admin'));

const ASSISTANT_STATUSES = ['pending', 'approved', 'rejected', 'suspended'];

// GET /api/admin/assistants?status=pending (or approved|rejected|suspended|all)
router.get('/assistants', async (req, res, next) => {
  try {
    const status = typeof req.query.status === 'string' ? req.query.status : 'pending';
    if (status !== 'all' && !ASSISTANT_STATUSES.includes(status)) {
      return res.status(400).json({ error: `status must be one of: all, ${ASSISTANT_STATUSES.join(', ')}` });
    }
    const params = [];
    let where = '';
    if (status !== 'all') {
      params.push(status);
      where = 'WHERE a.status = $1';
    }
    const result = await db.query(
      `SELECT a.*, u.email AS user_email
       FROM assistant_profiles a
       JOIN users u ON u.id = a.user_id
       ${where}
       ORDER BY a.created_at DESC
       LIMIT 200`,
      params
    );
    res.json({
      assistants: result.rows.map((row) => ({ ...assistantJson(row), userEmail: row.user_email })),
    });
  } catch (error) {
    next(error);
  }
});

function reviewAction(status, verified) {
  return async (req, res, next) => {
    try {
      if (!isUuid(req.params.id)) {
        return res.status(404).json({ error: 'Assistant not found' });
      }
      const result = await db.query(
        `UPDATE assistant_profiles
         SET status = $2, verified = $3, updated_at = NOW()
         WHERE id = $1
         RETURNING *`,
        [req.params.id, status, verified]
      );
      if (result.rows.length === 0) {
        return res.status(404).json({ error: 'Assistant not found' });
      }
      const profile = result.rows[0];
      if (status === 'approved') {
        await db.query(`UPDATE users SET role = 'assistant', updated_at = NOW() WHERE id = $1`, [
          profile.user_id,
        ]);
      }
      await db.query(
        `INSERT INTO activity_log (user_id, activity_type, description, metadata)
         VALUES ($1, 'admin_assistant_review', $2, $3)`,
        [
          profile.user_id,
          `Assistant profile ${status}`,
          JSON.stringify({ assistantId: profile.id, status, reviewedBy: req.user.id }),
        ]
      );
      res.json({ assistant: assistantJson(profile) });
    } catch (error) {
      next(error);
    }
  };
}

// POST /api/admin/assistants/:id/verify - approve the profile and grant the verified badge
router.post('/assistants/:id/verify', reviewAction('approved', true));
// POST /api/admin/assistants/:id/reject - send the application back to the assistant
router.post('/assistants/:id/reject', reviewAction('rejected', false));
// POST /api/admin/assistants/:id/suspend - take an approved assistant off the marketplace
router.post('/assistants/:id/suspend', reviewAction('suspended', false));

// GET /api/admin/bookings?status=requested (or any status, or all)
router.get('/bookings', async (req, res, next) => {
  try {
    const status = typeof req.query.status === 'string' ? req.query.status : 'all';
    const params = [];
    let where = '';
    if (status !== 'all') {
      params.push(status);
      where = 'WHERE b.status = $1';
    }
    const result = await db.query(
      `${BOOKING_SELECT} ${where} ORDER BY b.created_at DESC LIMIT 200`,
      params
    );
    res.json({
      bookings: result.rows.map((row) => ({
        ...bookingJson(row),
        customerEmail: row.customer_email,
      })),
    });
  } catch (error) {
    next(error);
  }
});

// GET /api/admin/stats - lightweight operations dashboard counters
router.get('/stats', async (req, res, next) => {
  try {
    const [users, assistants, bookings, revenue] = await Promise.all([
      db.query('SELECT COUNT(*)::int AS total FROM users'),
      db.query('SELECT status, COUNT(*)::int AS count FROM assistant_profiles GROUP BY status'),
      db.query('SELECT status, COUNT(*)::int AS count FROM bookings GROUP BY status'),
      db.query(
        `SELECT COALESCE(SUM(total_amount), 0) AS gmv,
                COALESCE(SUM(platform_fee), 0) AS platform_fees,
                COALESCE(SUM(assistant_payout), 0) AS assistant_payouts
         FROM bookings WHERE status = 'completed'`
      ),
    ]);

    const toMap = (rows) => Object.fromEntries(rows.map((r) => [r.status, r.count]));
    res.json({
      users: users.rows[0].total,
      assistants: toMap(assistants.rows),
      bookings: toMap(bookings.rows),
      completedGmv: Number(revenue.rows[0].gmv),
      completedPlatformFees: Number(revenue.rows[0].platform_fees),
      completedAssistantPayouts: Number(revenue.rows[0].assistant_payouts),
    });
  } catch (error) {
    next(error);
  }
});

module.exports = router;
