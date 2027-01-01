const express = require('express');
const db = require('../config/database');
const { authenticateToken } = require('../middleware/auth');

const router = express.Router();

// GET /api/users/profile
router.get('/profile', authenticateToken, async (req, res) => {
  try {
    const result = await db.query(
      `SELECT id, email, display_name, disability_type, disability_other,
              emergency_contact, language, dark_theme,
              font_size, font_family, speech_rate, total_points, is_guest,
              created_at, last_login_at
       FROM users WHERE id = $1`,
      [req.user.id]
    );

    if (result.rows.length === 0) {
      return res.status(404).json({ error: 'User not found' });
    }

    res.json({ user: result.rows[0] });
  } catch (error) {
    console.error('Get profile error:', error);
    res.status(500).json({ error: 'Failed to fetch profile' });
  }
});

// PUT /api/users/profile
router.put('/profile', authenticateToken, async (req, res) => {
  try {
    const {
      displayName, disabilityType, disabilityOther,
      emergencyContact, language, darkTheme,
      fontSize, fontFamily, speechRate
    } = req.body;

    const result = await db.query(
      `UPDATE users SET
        display_name = COALESCE($1, display_name),
        disability_type = COALESCE($2, disability_type),
        disability_other = COALESCE($3, disability_other),
        emergency_contact = COALESCE($4, emergency_contact),
        language = COALESCE($5, language),
        dark_theme = COALESCE($6, dark_theme),
        font_size = COALESCE($7, font_size),
        font_family = COALESCE($8, font_family),
        speech_rate = COALESCE($9, speech_rate),
        updated_at = NOW()
       WHERE id = $10
       RETURNING id, email, display_name, disability_type, disability_other,
                 emergency_contact, language, dark_theme,
                 font_size, font_family, speech_rate, total_points, is_guest`,
      [
        displayName, disabilityType, disabilityOther,
        emergencyContact, language, darkTheme,
        fontSize, fontFamily, speechRate,
        req.user.id
      ]
    );

    if (result.rows.length === 0) {
      return res.status(404).json({ error: 'User not found' });
    }

    res.json({ user: result.rows[0] });
  } catch (error) {
    console.error('Update profile error:', error);
    res.status(500).json({ error: 'Failed to update profile' });
  }
});

module.exports = router;
