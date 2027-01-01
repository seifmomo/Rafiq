const { Pool } = require('pg');

// Managed Postgres providers that are not reached over a private network
// (Neon, Supabase, Railway public URLs, etc.) usually require TLS. Set
// DATABASE_SSL=true for those; leave it unset for local Postgres or Render's
// internal database URL.
const useSsl = ['1', 'true', 'require'].includes(
  String(process.env.DATABASE_SSL || '').trim().toLowerCase()
);

const pool = new Pool({
  connectionString: process.env.DATABASE_URL,
  ssl: useSsl ? { rejectUnauthorized: false } : undefined,
  max: 20,
  idleTimeoutMillis: 30000,
  connectionTimeoutMillis: 5000,
});

pool.on('error', (err) => {
  console.error('Unexpected database error:', err);
});

pool.on('connect', () => {
  console.log('Connected to PostgreSQL database');
});

/** Runs fn(client) inside a BEGIN/COMMIT transaction, rolling back on any error. */
async function withTransaction(fn) {
  const client = await pool.connect();
  try {
    await client.query('BEGIN');
    const result = await fn(client);
    await client.query('COMMIT');
    return result;
  } catch (error) {
    await client.query('ROLLBACK');
    throw error;
  } finally {
    client.release();
  }
}

module.exports = {
  query: (text, params) => pool.query(text, params),
  withTransaction,
  pool,
};
