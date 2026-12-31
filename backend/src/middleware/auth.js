const jwt = require('jsonwebtoken');
const db = require('../config/database');

function authenticateToken(req, res, next) {
  const authHeader = req.headers['authorization'];
  const token = authHeader && authHeader.split(' ')[1];

  if (!token) {
    return res.status(401).json({ error: 'Authentication required' });
  }

  try {
    const decoded = jwt.verify(token, process.env.JWT_SECRET);
    req.user = decoded;
    next();
  } catch (error) {
    if (error.name === 'TokenExpiredError') {
      return res.status(401).json({ error: 'Token expired', code: 'TOKEN_EXPIRED' });
    }
    return res.status(403).json({ error: 'Invalid token' });
  }
}

/**
 * Guards a route by the user's role in the database (never trust a role claim
 * in the token, so revocation/demotion takes effect immediately).
 * Usage: router.get('/admin-only', authenticateToken, requireRole('admin'), handler)
 */
function requireRole(...roles) {
  return async (req, res, next) => {
    try {
      const result = await db.query('SELECT role FROM users WHERE id = $1', [req.user.id]);
      if (result.rows.length === 0) {
        return res.status(401).json({ error: 'User not found' });
      }
      const role = result.rows[0].role || 'user';
      if (!roles.includes(role)) {
        return res.status(403).json({ error: 'Insufficient permissions' });
      }
      req.userRole = role;
      next();
    } catch (error) {
      next(error);
    }
  };
}

function generateToken(user) {
  return jwt.sign(
    {
      id: user.id,
      email: user.email,
      isGuest: user.is_guest || false,
    },
    process.env.JWT_SECRET,
    { expiresIn: process.env.JWT_EXPIRES_IN || '30d' }
  );
}

module.exports = { authenticateToken, requireRole, generateToken };
