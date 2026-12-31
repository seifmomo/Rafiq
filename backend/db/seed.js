require('dotenv').config();

const bcrypt = require('bcryptjs');
const { v4: uuidv4 } = require('uuid');
const { pool } = require('../src/config/database');

// Demo assistant pool (Cairo coordinates). Real supply onboards through
// POST /api/assistants/apply and is approved from the admin routes.
const DEMO_ASSISTANTS = [
  {
    email: 'assistant1@rafiq.app', displayName: 'Hassan Abdo', specialization: 'Mobility Support',
    skills: ['Wheelchair', 'Mobility', 'Physical Support'], hourlyPrice: 150, lat: 30.0444, lng: 31.2357,
    ratingAvg: 4.9, ratingCount: 132, verified: true,
  },
  {
    email: 'assistant2@rafiq.app', displayName: 'Mona El-Sayed', specialization: 'Sign Language Interpreter',
    skills: ['Sign Language', 'Deaf Culture', 'Hearing'], hourlyPrice: 180, lat: 30.0626, lng: 31.2497,
    ratingAvg: 4.8, ratingCount: 98, verified: true,
  },
  {
    email: 'assistant3@rafiq.app', displayName: 'Omar Fathy', specialization: 'Vision Guide',
    skills: ['Visual', 'Vision', 'Reading Assistance'], hourlyPrice: 140, lat: 30.0131, lng: 31.2089,
    ratingAvg: 4.7, ratingCount: 214, verified: true,
  },
  {
    email: 'assistant4@rafiq.app', displayName: 'Salma Hassan', specialization: 'Elderly Care',
    skills: ['Elderly', 'Senior', 'Medical Companion'], hourlyPrice: 200, lat: 29.9602, lng: 31.2569,
    ratingAvg: 4.9, ratingCount: 76, verified: true,
  },
  {
    email: 'assistant5@rafiq.app', displayName: 'Ahmed Salah', specialization: 'All-Round Assistant',
    skills: ['Wheelchair', 'Hearing', 'Visual', 'Elderly', 'Sign Language'], hourlyPrice: 220, lat: 30.0912, lng: 31.3117,
    ratingAvg: 4.6, ratingCount: 54, verified: false,
  },
  {
    email: 'assistant6@rafiq.app', displayName: 'Nour Adel', specialization: 'Hearing Support',
    skills: ['Hearing', 'Telecoil', 'Lip Reading'], hourlyPrice: 160, lat: 30.0561, lng: 31.3301,
    ratingAvg: 4.8, ratingCount: 41, verified: true,
  },
  {
    email: 'assistant7@rafiq.app', displayName: 'Karim Mostafa', specialization: 'Mobility Companion',
    skills: ['Wheelchair', 'Mobility', 'Driving Support'], hourlyPrice: 190, lat: 30.0276, lng: 31.2625,
    ratingAvg: 4.7, ratingCount: 67, verified: true,
  },
  {
    email: 'assistant8@rafiq.app', displayName: 'Dina Ashraf', specialization: 'Companion & Care',
    skills: ['Elderly', 'Visual', 'Companion'], hourlyPrice: 170, lat: 30.0764, lng: 31.2222,
    ratingAvg: 4.9, ratingCount: 120, verified: true,
  },
];

async function seedDemoUser(client) {
  const existing = await client.query('SELECT id FROM users WHERE email = $1', ['demo@rafiq.app']);
  if (existing.rows.length > 0) {
    console.log('Demo user already exists, skipping user seed.');
    return;
  }

  const userId = uuidv4();
  const passwordHash = await bcrypt.hash('demo1234', 12);
  await client.query(
    `INSERT INTO users (id, email, password_hash, display_name, disability_type, emergency_contact)
     VALUES ($1, $2, $3, $4, $5, $6)`,
    [userId, 'demo@rafiq.app', passwordHash, 'Demo User', 'Mobility impaired', '+1234567890']
  );

  await client.query(
    `INSERT INTO places (id, user_id, name, description, latitude, longitude,
      is_wheelchair_accessible, has_sign_language_support, has_braille_signage, is_public)
     VALUES ($1, $2, $3, $4, $5, $6, true, true, true, true)`,
    [uuidv4(), userId, 'Central Library', 'Wheelchair ramp and braille signage available', 24.7136, 46.6753]
  );

  await client.query(
    `INSERT INTO places (id, user_id, name, description, latitude, longitude,
      is_wheelchair_accessible, has_sign_language_support, has_braille_signage, is_public)
     VALUES ($1, $2, $3, $4, $5, $6, false, true, false, true)`,
    [uuidv4(), userId, 'City Mall', 'Sign language interpreters available at help desks', 24.7356, 46.6853]
  );

  await client.query(
    `INSERT INTO contacts (id, user_id, name, phone_number) VALUES ($1, $2, $3, $4)`,
    [uuidv4(), userId, 'Emergency Service', '+1999']
  );

  await client.query(
    `INSERT INTO medications (id, user_id, name, dosage, time) VALUES ($1, $2, $3, $4, $5)`,
    [uuidv4(), userId, 'Vitamin D', '5000 IU', '08:00']
  );

  console.log('Seeded demo user and sample data.');
}

async function seedAdmin(client) {
  const email = (process.env.ADMIN_EMAIL || 'admin@rafiq.app').toLowerCase();
  const password = process.env.ADMIN_PASSWORD || 'admin1234';
  const existing = await client.query('SELECT id, role FROM users WHERE email = $1', [email]);

  if (existing.rows.length > 0) {
    if (existing.rows[0].role !== 'admin') {
      await client.query(`UPDATE users SET role = 'admin' WHERE id = $1`, [existing.rows[0].id]);
    }
    console.log(`Admin account ready: ${email}`);
    return;
  }

  const passwordHash = await bcrypt.hash(password, 12);
  await client.query(
    `INSERT INTO users (id, email, password_hash, display_name, role)
     VALUES ($1, $2, $3, $4, 'admin')`,
    [uuidv4(), email, passwordHash, 'RAFIQ Admin']
  );
  console.log(`Seeded admin account: ${email} (change ADMIN_PASSWORD in production!)`);
}

async function seedAssistants(client) {
  const passwordHash = await bcrypt.hash('rafiq1234', 12);
  let created = 0;

  for (const a of DEMO_ASSISTANTS) {
    const userResult = await client.query(
      `INSERT INTO users (id, email, password_hash, display_name, role)
       VALUES ($1, $2, $3, $4, 'assistant')
       ON CONFLICT (email) DO UPDATE SET role = 'assistant'
       RETURNING id`,
      [uuidv4(), a.email, passwordHash, a.displayName]
    );
    const userId = userResult.rows[0].id;

    const profile = await client.query(
      `INSERT INTO assistant_profiles
         (id, user_id, display_name, specialization, bio, skills, hourly_price, city,
          latitude, longitude, service_radius_km, status, verified, available, rating_avg, rating_count)
       VALUES ($1, $2, $3, $4, $5, $6, $7, 'Cairo', $8, $9, 25, 'approved', $10, true, $11, $12)
       ON CONFLICT (user_id) DO NOTHING
       RETURNING id`,
      [
        uuidv4(), userId, a.displayName, a.specialization,
        `${a.specialization} assistant in Cairo.`, a.skills, a.hourlyPrice,
        a.lat, a.lng, a.verified, a.ratingAvg, a.ratingCount,
      ]
    );
    if (profile.rows.length > 0) created += 1;
  }

  console.log(`Seeded ${created} demo assistant profile(s) (${DEMO_ASSISTANTS.length - created} already existed).`);
}

async function seed() {
  const client = await pool.connect();
  try {
    await client.query('BEGIN');
    await seedDemoUser(client);
    await seedAdmin(client);
    await seedAssistants(client);
    await client.query('COMMIT');
    console.log('Seed completed successfully!');
  } catch (error) {
    await client.query('ROLLBACK');
    console.error('Seed failed:', error.message);
    process.exitCode = 1;
  } finally {
    client.release();
    await pool.end();
  }
}

seed();
