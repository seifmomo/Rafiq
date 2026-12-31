const express = require('express');
const db = require('../config/database');
const { authenticateToken } = require('../middleware/auth');
const { assistantJson, bookingJson } = require('../services/serializers');
const { BOOKING_SELECT } = require('../services/bookingSelect');
const {
  matchAssistants,
  haversineKm,
  estimateHours,
  isUuid,
} = require('../services/marketplace');

const router = express.Router();

function parseCoord(value) {
  if (value === null || value === undefined || value === '') return null;
  const n = Number(value);
  if (!Number.isFinite(n)) return null;
  return n;
}

function validLatLng(lat, lng) {
  return (
    lat === null ||
    lng === null ||
    (lat >= -90 && lat <= 90 && lng >= -180 && lng <= 180)
  );
}

/** Validates an assistant profile payload. With partial=true only supplied fields are checked. */
function validateProfilePayload(body, { partial = false } = {}) {
  const errors = [];
  const out = {};

  if (!partial || body.displayName !== undefined) {
    const value = typeof body.displayName === 'string' ? body.displayName.trim() : '';
    if (value.length < 2 || value.length > 100) {
      errors.push('displayName must be 2-100 characters');
    } else {
      out.displayName = value;
    }
  }

  if (!partial || body.specialization !== undefined) {
    out.specialization =
      typeof body.specialization === 'string' ? body.specialization.trim().slice(0, 120) : '';
  }

  if (!partial || body.bio !== undefined) {
    out.bio = typeof body.bio === 'string' ? body.bio.trim().slice(0, 2000) : '';
  }

  if (!partial || body.skills !== undefined) {
    const skills = Array.isArray(body.skills)
      ? body.skills
          .filter((s) => typeof s === 'string')
          .map((s) => s.trim().slice(0, 60))
          .filter(Boolean)
          .slice(0, 20)
      : [];
    if (skills.length === 0) errors.push('At least one skill is required');
    else out.skills = skills;
  }

  if (!partial || body.hourlyPrice !== undefined) {
    const price = Number(body.hourlyPrice);
    if (!Number.isFinite(price) || price <= 0 || price > 10000) {
      errors.push('hourlyPrice must be a number between 1 and 10000');
    } else {
      out.hourlyPrice = price;
    }
  }

  if (!partial || body.city !== undefined) {
    out.city =
      typeof body.city === 'string' && body.city.trim()
        ? body.city.trim().slice(0, 100)
        : 'Cairo';
  }

  if (!partial || body.latitude !== undefined || body.longitude !== undefined) {
    out.latitude = parseCoord(body.latitude);
    out.longitude = parseCoord(body.longitude);
    if (!validLatLng(out.latitude, out.longitude)) {
      errors.push('latitude/longitude are out of range');
    }
  }

  if (!partial || body.serviceRadiusKm !== undefined) {
    const radius = body.serviceRadiusKm === undefined ? 25 : Number(body.serviceRadiusKm);
    if (!Number.isFinite(radius) || radius <= 0 || radius > 200) {
      errors.push('serviceRadiusKm must be between 1 and 200');
    } else {
      out.serviceRadiusKm = radius;
    }
  }

  return { errors, out };
}

const COLUMN_BY_FIELD = {
  displayName: 'display_name',
  specialization: 'specialization',
  bio: 'bio',
  skills: 'skills',
  hourlyPrice: 'hourly_price',
  city: 'city',
  latitude: 'latitude',
  longitude: 'longitude',
  serviceRadiusKm: 'service_radius_km',
};

// GET /api/assistants - public list of approved, available assistants
router.get('/', async (req, res, next) => {
  try {
    const limit = Math.min(Math.max(parseInt(req.query.limit, 10) || 50, 1), 100);
    const result = await db.query(
      `SELECT * FROM assistant_profiles
       WHERE status = 'approved' AND available = true
       ORDER BY rating_avg DESC, rating_count DESC
       LIMIT $1`,
      [limit]
    );
    res.json({ assistants: result.rows.map(assistantJson) });
  } catch (error) {
    next(error);
  }
});

// POST /api/assistants/match - AI matching engine (needs + optional budget & user coordinates)
router.post('/match', async (req, res, next) => {
  try {
    const { needs, budgetPerHour, latitude, longitude } = req.body || {};
    const lat = parseCoord(latitude);
    const lng = parseCoord(longitude);
    if (!validLatLng(lat, lng)) {
      return res.status(400).json({ error: 'latitude/longitude are out of range' });
    }

    const hasBudget =
      budgetPerHour !== undefined && budgetPerHour !== null && budgetPerHour !== '';
    const budget = hasBudget ? Number(budgetPerHour) : null;
    if (hasBudget && (!Number.isFinite(budget) || budget <= 0)) {
      return res.status(400).json({ error: 'budgetPerHour must be a positive number' });
    }

    const result = await db.query(
      `SELECT * FROM assistant_profiles WHERE status = 'approved' AND available = true`
    );

    const pool = result.rows.map((row) => {
      const assistant = assistantJson(row);
      let distanceKm = 0;
      if (
        lat !== null &&
        lng !== null &&
        assistant.latitude !== null &&
        assistant.longitude !== null
      ) {
        distanceKm = Math.round(haversineKm(lat, lng, assistant.latitude, assistant.longitude) * 10) / 10;
      }
      return { ...assistant, distanceKm };
    });

    const ranked = matchAssistants(pool, { needs, budgetPerHour: budget }).slice(0, 20);
    res.json({
      assistants: ranked.map((entry) => ({
        ...entry.assistant,
        score: entry.score,
        matchedNeeds: entry.matchedNeeds,
        matchesBudget: entry.matchesBudget,
        estimatedHours: estimateHours(entry.assistant.distanceKm),
      })),
    });
  } catch (error) {
    next(error);
  }
});

// POST /api/assistants/apply - become an assistant (creates a pending profile for admin review)
router.post('/apply', authenticateToken, async (req, res, next) => {
  try {
    const { errors, out } = validateProfilePayload(req.body || {});
    if (errors.length > 0) {
      return res.status(400).json({ error: errors[0], errors });
    }

    const existing = await db.query(
      'SELECT id, status FROM assistant_profiles WHERE user_id = $1',
      [req.user.id]
    );

    let profile;
    if (existing.rows.length === 0) {
      const inserted = await db.query(
        `INSERT INTO assistant_profiles
           (user_id, display_name, specialization, bio, skills, hourly_price, city,
            latitude, longitude, service_radius_km, status)
         VALUES ($1, $2, $3, $4, $5, $6, $7, $8, $9, $10, 'pending')
         RETURNING *`,
        [
          req.user.id,
          out.displayName,
          out.specialization,
          out.bio,
          out.skills,
          out.hourlyPrice,
          out.city,
          out.latitude,
          out.longitude,
          out.serviceRadiusKm,
        ]
      );
      profile = inserted.rows[0];
    } else {
      // Rejected/pending profiles go back into the review queue; approved ones stay approved;
      // a suspended profile stays suspended (only an admin can lift that).
      const currentStatus = existing.rows[0].status;
      const nextStatus = ['pending', 'rejected'].includes(currentStatus)
        ? 'pending'
        : currentStatus;
      const updated = await db.query(
        `UPDATE assistant_profiles SET
           display_name = $2, specialization = $3, bio = $4, skills = $5,
           hourly_price = $6, city = $7, latitude = $8, longitude = $9,
           service_radius_km = $10, status = $11, updated_at = NOW()
         WHERE user_id = $1
         RETURNING *`,
        [
          req.user.id,
          out.displayName,
          out.specialization,
          out.bio,
          out.skills,
          out.hourlyPrice,
          out.city,
          out.latitude,
          out.longitude,
          out.serviceRadiusKm,
          nextStatus,
        ]
      );
      profile = updated.rows[0];
    }

    await db.query(
      `UPDATE users SET role = 'assistant', updated_at = NOW() WHERE id = $1 AND role = 'user'`,
      [req.user.id]
    );

    res.status(201).json({ assistant: assistantJson(profile) });
  } catch (error) {
    next(error);
  }
});

// GET /api/assistants/me - the caller's own assistant profile
router.get('/me', authenticateToken, async (req, res, next) => {
  try {
    const result = await db.query(
      'SELECT * FROM assistant_profiles WHERE user_id = $1',
      [req.user.id]
    );
    if (result.rows.length === 0) {
      return res.status(404).json({ error: 'No assistant profile yet' });
    }
    res.json({ assistant: assistantJson(result.rows[0]) });
  } catch (error) {
    next(error);
  }
});

// PUT /api/assistants/me - update own profile (partial update)
router.put('/me', authenticateToken, async (req, res, next) => {
  try {
    const { errors, out } = validateProfilePayload(req.body || {}, { partial: true });
    if (errors.length > 0) {
      return res.status(400).json({ error: errors[0], errors });
    }
    const fields = Object.keys(out);
    if (fields.length === 0) {
      return res.status(400).json({ error: 'No fields to update' });
    }

    const values = [req.user.id];
    const sets = fields.map((field) => {
      values.push(out[field]);
      return `${COLUMN_BY_FIELD[field]} = $${values.length}`;
    });

    const result = await db.query(
      `UPDATE assistant_profiles SET ${sets.join(', ')}, updated_at = NOW()
       WHERE user_id = $1 RETURNING *`,
      values
    );
    if (result.rows.length === 0) {
      return res.status(404).json({ error: 'No assistant profile yet' });
    }
    res.json({ assistant: assistantJson(result.rows[0]) });
  } catch (error) {
    next(error);
  }
});

// PUT /api/assistants/me/availability - pause/resume receiving new booking requests
router.put('/me/availability', authenticateToken, async (req, res, next) => {
  try {
    const { available } = req.body || {};
    if (typeof available !== 'boolean') {
      return res.status(400).json({ error: 'available must be true or false' });
    }
    const result = await db.query(
      `UPDATE assistant_profiles SET available = $1, updated_at = NOW()
       WHERE user_id = $2 RETURNING *`,
      [available, req.user.id]
    );
    if (result.rows.length === 0) {
      return res.status(404).json({ error: 'No assistant profile yet' });
    }
    res.json({ assistant: assistantJson(result.rows[0]) });
  } catch (error) {
    next(error);
  }
});

// GET /api/assistants/me/bookings - bookings assigned to the caller's assistant profile
router.get('/me/bookings', authenticateToken, async (req, res, next) => {
  try {
    const result = await db.query(
      `${BOOKING_SELECT} WHERE a.user_id = $1 ORDER BY b.created_at DESC LIMIT 100`,
      [req.user.id]
    );
    res.json({ bookings: result.rows.map(bookingJson) });
  } catch (error) {
    next(error);
  }
});

// GET /api/assistants/:id/reviews - public reviews for an approved assistant
router.get('/:id/reviews', async (req, res, next) => {
  try {
    if (!isUuid(req.params.id)) {
      return res.status(404).json({ error: 'Assistant not found' });
    }
    const result = await db.query(
      `SELECT r.rating, r.comment, r.created_at, u.display_name AS user_name
       FROM reviews r
       JOIN assistant_profiles a ON a.id = r.assistant_id
       JOIN users u ON u.id = r.user_id
       WHERE r.assistant_id = $1 AND a.status = 'approved'
       ORDER BY r.created_at DESC LIMIT 50`,
      [req.params.id]
    );
    res.json({
      reviews: result.rows.map((row) => ({
        rating: row.rating,
        comment: row.comment,
        userName: row.user_name,
        createdAt: row.created_at,
      })),
    });
  } catch (error) {
    next(error);
  }
});

// GET /api/assistants/:id - public profile of an approved assistant
router.get('/:id', async (req, res, next) => {
  try {
    if (!isUuid(req.params.id)) {
      return res.status(404).json({ error: 'Assistant not found' });
    }
    const result = await db.query(
      `SELECT * FROM assistant_profiles WHERE id = $1 AND status = 'approved'`,
      [req.params.id]
    );
    if (result.rows.length === 0) {
      return res.status(404).json({ error: 'Assistant not found' });
    }
    res.json({ assistant: assistantJson(result.rows[0]) });
  } catch (error) {
    next(error);
  }
});

module.exports = router;
