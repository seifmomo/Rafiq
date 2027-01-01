require('dotenv').config();

const express = require('express');
const cors = require('cors');
const helmet = require('helmet');
const rateLimit = require('express-rate-limit');

const authRoutes = require('./routes/auth');
const userRoutes = require('./routes/users');
const scoreboardRoutes = require('./routes/scoreboard');
const chatRoutes = require('./routes/chat');
const aiRoutes = require('./routes/ai');
const assistantsRoutes = require('./routes/assistants');
const bookingsRoutes = require('./routes/bookings');
const adminRoutes = require('./routes/admin');

const app = express();

// Behind a reverse proxy (Render/Fly/nginx) so rate-limiting sees real client IPs.
app.set('trust proxy', 1);

// Security middleware
app.use(helmet({ contentSecurityPolicy: false }));
app.use(cors({ origin: process.env.CORS_ORIGIN || '*', credentials: true }));
app.use(express.json({ limit: '1mb' }));

// Rate limiting
const limiter = rateLimit({
  windowMs: parseInt(process.env.RATE_LIMIT_WINDOW_MS) || 900000,
  max: parseInt(process.env.RATE_LIMIT_MAX) || 100,
  message: { error: 'Too many requests, please try again later' },
});
app.use('/api/auth', limiter);

// AI calls cost money per request, so they get their own small budget.
const aiLimiter = rateLimit({
  windowMs: parseInt(process.env.AI_RATE_LIMIT_WINDOW_MS) || 900000,
  max: parseInt(process.env.AI_RATE_LIMIT_MAX) || 30,
  message: { error: 'Too many AI requests, please try again later' },
});
app.use('/api/ai', aiLimiter);

// Writes that create rows get their own (higher) budget so a busy marketplace
// still has abuse protection on login/registration.
const writeLimiter = rateLimit({
  windowMs: parseInt(process.env.WRITE_RATE_LIMIT_WINDOW_MS) || 60000,
  max: parseInt(process.env.WRITE_RATE_LIMIT_MAX) || 60,
  message: { error: 'Too many requests, please try again later' },
});
app.use('/api/bookings', writeLimiter);
app.use('/api/assistants/apply', writeLimiter);
app.use('/api/admin', writeLimiter);
app.use('/api/scoreboard/points', writeLimiter);

// Health check
app.get('/api/health', (req, res) => {
  res.json({ status: 'ok', timestamp: new Date().toISOString(), version: '1.2.0' });
});

// API routes
app.use('/api/auth', authRoutes);
app.use('/api/users', userRoutes);
app.use('/api/scoreboard', scoreboardRoutes);
app.use('/api/chat', chatRoutes);
app.use('/api/ai', aiRoutes);
app.use('/api/assistants', assistantsRoutes);
app.use('/api/bookings', bookingsRoutes);
app.use('/api/admin', adminRoutes);

// 404 handler
app.use((req, res) => {
  res.status(404).json({ error: 'Route not found' });
});

// Global error handler
app.use((err, req, res, next) => {
  console.error('Unhandled error:', err);
  res.status(500).json({ error: 'Internal server error' });
});

const PORT = process.env.PORT || 3000;
const server = app.listen(PORT, () => {
  console.log('');
  console.log('----------------------------------------');
  console.log('  RAFIQ Backend Server v1.2.0');
  console.log(`  Port: ${PORT}`);
  console.log(`  Environment: ${process.env.NODE_ENV || 'development'}`);
  console.log('----------------------------------------');
  console.log(`REST API:   http://localhost:${PORT}/api`);
  console.log(`Health:     http://localhost:${PORT}/api/health`);
  console.log('');
});

// Graceful shutdown
function shutdown(signal) {
  console.log(`${signal} received. Shutting down gracefully...`);
  server.close(() => {
    console.log('Server closed');
    process.exit(0);
  });
}

process.on('SIGTERM', () => shutdown('SIGTERM'));
process.on('SIGINT', () => shutdown('SIGINT'));

module.exports = app;
