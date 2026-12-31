const express = require('express');
const crypto = require('crypto');
const db = require('../config/database');
const { authenticateToken } = require('../middleware/auth');
const { bookingJson } = require('../services/serializers');
const { BOOKING_SELECT } = require('../services/bookingSelect');
const {
  COMMISSION_RATE,
  normalizeNeeds,
  estimateHours,
  computeCharges,
  canTransition,
  isUuid,
} = require('../services/marketplace');

const router = express.Router();

function makeReference(date = new Date()) {
  const ymd = date.toISOString().slice(0, 10).replace(/-/g, '');
  return `RAFIQ-${ymd}-${crypto.randomBytes(3).toString('hex').toUpperCase()}`;
}

async function loadBooking(id) {
  if (!isUuid(id)) return null;
  const result = await db.query(`${BOOKING_SELECT} WHERE b.id = $1`, [id]);
  return result.rows[0] || null;
}

async function recordEvent(client, bookingId, eventType, actorId, note = '') {
  await client.query(
    `INSERT INTO booking_events (booking_id, event_type, actor_id, note)
     VALUES ($1, $2, $3, $4)`,
    [bookingId, eventType, actorId, note]
  );
}

/**
 * Builds a handler for state transitions performed by the assigned assistant.
 * timestampColumn is always one of the literals below, never user input.
 */
function assistantAction({ action, targetStatus, timestampColumn }) {
  return async (req, res, next) => {
    try {
      const row = await loadBooking(req.params.id);
      if (!row) return res.status(404).json({ error: 'Booking not found' });
      if (row.assistant_user_id !== req.user.id) {
        return res.status(403).json({ error: 'Only the assigned assistant can do this' });
      }
      if (!canTransition(row.status, targetStatus)) {
        return res
          .status(409)
          .json({ error: `Cannot ${action} a booking that is ${row.status}` });
      }
      await db.withTransaction(async (client) => {
        await client.query(
          `UPDATE bookings
           SET status = $2, ${timestampColumn} = NOW(), updated_at = NOW()
           WHERE id = $1`,
          [row.id, targetStatus]
        );
        await recordEvent(client, row.id, targetStatus, req.user.id);
      });
      res.json({ booking: bookingJson(await loadBooking(row.id)) });
    } catch (error) {
      next(error);
    }
  };
}

// POST /api/bookings - request a booking. The server prices it authoritatively.
router.post('/', authenticateToken, async (req, res, next) => {
  try {
    const body = req.body || {};

    if (!isUuid(body.assistantId)) {
      return res.status(400).json({ error: 'assistantId must be a valid assistant id' });
    }
    const needs = normalizeNeeds(body.needs);
    if (needs.length === 0) {
      return res.status(400).json({ error: 'Select at least one valid assistance need' });
    }
    const fromLocation = typeof body.fromLocation === 'string' ? body.fromLocation.trim() : '';
    const toLocation = typeof body.toLocation === 'string' ? body.toLocation.trim() : '';
    if (!fromLocation || !toLocation) {
      return res.status(400).json({ error: 'fromLocation and toLocation are required' });
    }
    if (fromLocation.length > 255 || toLocation.length > 255) {
      return res.status(400).json({ error: 'Locations must be 255 characters or fewer' });
    }

    const rawDistance =
      body.distanceKm === undefined || body.distanceKm === null ? 0 : Number(body.distanceKm);
    if (!Number.isFinite(rawDistance) || rawDistance < 0 || rawDistance > 500) {
      return res.status(400).json({ error: 'distanceKm must be between 0 and 500' });
    }

    const preferredDate =
      typeof body.preferredDate === 'string' ? body.preferredDate.trim().slice(0, 10) : '';
    const preferredTime =
      typeof body.preferredTime === 'string' ? body.preferredTime.trim().slice(0, 5) : '';
    const notes = typeof body.notes === 'string' ? body.notes.trim().slice(0, 1000) : '';
    const isRecurring = Boolean(body.isRecurring);

    const assistantResult = await db.query('SELECT * FROM assistant_profiles WHERE id = $1', [
      body.assistantId,
    ]);
    if (assistantResult.rows.length === 0) {
      return res.status(404).json({ error: 'Assistant not found' });
    }
    const assistant = assistantResult.rows[0];
    if (assistant.status !== 'approved') {
      return res.status(409).json({ error: 'This assistant is not approved for bookings yet' });
    }
    if (!assistant.available) {
      return res.status(409).json({ error: 'This assistant is not accepting bookings right now' });
    }
    if (assistant.user_id === req.user.id) {
      return res.status(400).json({ error: 'You cannot book yourself' });
    }

    const hours = estimateHours(rawDistance);
    const charges = computeCharges(Number(assistant.hourly_price), hours, COMMISSION_RATE);
    const reference = makeReference();

    const bookingId = await db.withTransaction(async (client) => {
      const inserted = await client.query(
        `INSERT INTO bookings
           (reference, user_id, assistant_id, needs, from_location, to_location,
            preferred_date, preferred_time, is_recurring, distance_km, estimated_hours,
            hourly_rate, total_amount, commission_rate, platform_fee, assistant_payout,
            notes, status)
         VALUES ($1, $2, $3, $4, $5, $6, $7, $8, $9, $10, $11, $12, $13, $14, $15, $16, $17, 'requested')
         RETURNING id`,
        [
          reference,
          req.user.id,
          assistant.id,
          needs,
          fromLocation,
          toLocation,
          preferredDate,
          preferredTime,
          isRecurring,
          rawDistance,
          charges.estimatedHours,
          charges.hourlyRate,
          charges.totalAmount,
          charges.commissionRate,
          charges.platformFee,
          charges.assistantPayout,
          notes,
        ]
      );
      const id = inserted.rows[0].id;
      await recordEvent(client, id, 'requested', req.user.id);
      return id;
    });

    res.status(201).json({ booking: bookingJson(await loadBooking(bookingId)) });
  } catch (error) {
    next(error);
  }
});

// GET /api/bookings - the caller's bookings (as a customer), newest first
router.get('/', authenticateToken, async (req, res, next) => {
  try {
    const result = await db.query(
      `${BOOKING_SELECT} WHERE b.user_id = $1 ORDER BY b.created_at DESC LIMIT 100`,
      [req.user.id]
    );
    res.json({ bookings: result.rows.map(bookingJson) });
  } catch (error) {
    next(error);
  }
});

// GET /api/bookings/:id - visible to the customer and the assigned assistant
router.get('/:id', authenticateToken, async (req, res, next) => {
  try {
    const row = await loadBooking(req.params.id);
    if (!row) return res.status(404).json({ error: 'Booking not found' });
    if (row.user_id !== req.user.id && row.assistant_user_id !== req.user.id) {
      return res.status(403).json({ error: 'Not allowed to view this booking' });
    }
    res.json({ booking: bookingJson(row) });
  } catch (error) {
    next(error);
  }
});

// Assistant actions: requested -> accepted | declined, accepted -> in_progress, in_progress -> completed
router.post(
  '/:id/accept',
  authenticateToken,
  assistantAction({ action: 'accept', targetStatus: 'accepted', timestampColumn: 'accepted_at' })
);
router.post(
  '/:id/decline',
  authenticateToken,
  assistantAction({ action: 'decline', targetStatus: 'declined', timestampColumn: 'cancelled_at' })
);
router.post(
  '/:id/start',
  authenticateToken,
  assistantAction({ action: 'start', targetStatus: 'in_progress', timestampColumn: 'started_at' })
);
router.post(
  '/:id/complete',
  authenticateToken,
  assistantAction({ action: 'complete', targetStatus: 'completed', timestampColumn: 'completed_at' })
);

// POST /api/bookings/:id/cancel - customer or assistant cancels before the service starts
router.post('/:id/cancel', authenticateToken, async (req, res, next) => {
  try {
    const row = await loadBooking(req.params.id);
    if (!row) return res.status(404).json({ error: 'Booking not found' });
    const isCustomer = row.user_id === req.user.id;
    const isAssistant = row.assistant_user_id === req.user.id;
    if (!isCustomer && !isAssistant) {
      return res.status(403).json({ error: 'Not allowed to cancel this booking' });
    }
    if (!canTransition(row.status, 'cancelled')) {
      return res.status(409).json({ error: `Cannot cancel a booking that is ${row.status}` });
    }
    const reason =
      typeof req.body?.reason === 'string' ? req.body.reason.trim().slice(0, 500) : '';

    await db.withTransaction(async (client) => {
      await client.query(
        `UPDATE bookings
         SET status = 'cancelled', cancelled_at = NOW(), cancelled_by = $2, updated_at = NOW()
         WHERE id = $1`,
        [row.id, req.user.id]
      );
      await recordEvent(client, row.id, 'cancelled', req.user.id, reason);
    });

    res.json({ booking: bookingJson(await loadBooking(row.id)) });
  } catch (error) {
    next(error);
  }
});

// POST /api/bookings/:id/rate - customer rates a completed booking (1-5 stars, once)
router.post('/:id/rate', authenticateToken, async (req, res, next) => {
  try {
    const row = await loadBooking(req.params.id);
    if (!row) return res.status(404).json({ error: 'Booking not found' });
    if (row.user_id !== req.user.id) {
      return res.status(403).json({ error: 'Only the customer can rate this booking' });
    }
    if (row.status !== 'completed') {
      return res.status(409).json({ error: 'You can rate a booking once it is completed' });
    }
    if (row.my_rating !== null && row.my_rating !== undefined) {
      return res.status(409).json({ error: 'This booking has already been rated' });
    }

    const rating = Number(req.body?.rating);
    if (!Number.isInteger(rating) || rating < 1 || rating > 5) {
      return res.status(400).json({ error: 'rating must be an integer from 1 to 5' });
    }
    const comment =
      typeof req.body?.comment === 'string' ? req.body.comment.trim().slice(0, 1000) : '';

    await db.withTransaction(async (client) => {
      await client.query(
        `INSERT INTO reviews (booking_id, user_id, assistant_id, rating, comment)
         VALUES ($1, $2, $3, $4, $5)`,
        [row.id, req.user.id, row.assistant_id, rating, comment]
      );
      await client.query(
        `UPDATE assistant_profiles a
         SET rating_avg = COALESCE(
               (SELECT ROUND(AVG(r.rating)::numeric, 2) FROM reviews r WHERE r.assistant_id = a.id), 0),
             rating_count = (SELECT COUNT(*) FROM reviews r WHERE r.assistant_id = a.id),
             updated_at = NOW()
         WHERE a.id = $1`,
        [row.assistant_id]
      );
      await recordEvent(client, row.id, 'rated', req.user.id, `${rating} stars`);
    });

    res.status(201).json({ booking: bookingJson(await loadBooking(row.id)) });
  } catch (error) {
    next(error);
  }
});

module.exports = router;
