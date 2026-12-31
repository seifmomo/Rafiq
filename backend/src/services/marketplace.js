/**
 * RAFIQ marketplace domain logic (pure functions, no database access).
 * Mirrors the Android client's matching & pricing rules so the server is the
 * single source of truth for who is recommended and what a booking costs.
 */

const COMMISSION_RATE = 0.15; // platform take rate (15-20% band)

const NEEDS = ['WHEELCHAIR', 'HEARING', 'SIGN_LANGUAGE', 'VISUAL', 'ELDERLY', 'MULTIPLE'];

const NEED_KEYWORDS = {
  WHEELCHAIR: ['wheelchair', 'mobility'],
  HEARING: ['hearing'],
  SIGN_LANGUAGE: ['sign language'],
  VISUAL: ['visual', 'vision'],
  ELDERLY: ['elderly', 'senior'],
};

const BOOKING_STATUSES = [
  'requested',
  'accepted',
  'in_progress',
  'completed',
  'declined',
  'cancelled',
];

const ALLOWED_TRANSITIONS = {
  requested: ['accepted', 'declined', 'cancelled'],
  accepted: ['in_progress', 'cancelled'],
  in_progress: ['completed'],
  completed: [],
  declined: [],
  cancelled: [],
};

function round2(value) {
  return Math.round((Number(value) + Number.EPSILON) * 100) / 100;
}

/** Accepts enum names from the app ("WHEELCHAIR") or loose text ("sign language"). */
function normalizeNeeds(needs) {
  if (!Array.isArray(needs)) return [];
  const out = [];
  for (const raw of needs) {
    if (typeof raw !== 'string') continue;
    const normalized = raw.trim().toUpperCase().replace(/[\s-]+/g, '_');
    if (NEEDS.includes(normalized) && !out.includes(normalized)) out.push(normalized);
  }
  return out;
}

function supportsNeed(skills, need) {
  if (need === 'MULTIPLE') return true;
  const keywords = NEED_KEYWORDS[need] || [];
  return (skills || []).some((skill) => {
    const text = String(skill).toLowerCase();
    return keywords.some((keyword) => text.includes(keyword));
  });
}

function matchedNeedsFor(skills, needs) {
  const active = needs && needs.length ? needs : ['MULTIPLE'];
  return active.filter((need) => supportsNeed(skills, need));
}

/** 15 km per hour of assistance, minimum 1 hour, rounded to the nearest half hour. */
function estimateHours(distanceKm) {
  const km = Number.isFinite(Number(distanceKm)) ? Math.max(0, Number(distanceKm)) : 0;
  const tripHours = Math.max(km / 15, 1);
  return Math.round(tripHours * 2) / 2;
}

/** Great-circle distance in km. */
function haversineKm(lat1, lng1, lat2, lng2) {
  const toRad = (deg) => (Number(deg) * Math.PI) / 180;
  const R = 6371;
  const dLat = toRad(lat2 - lat1);
  const dLng = toRad(lng2 - lng1);
  const a =
    Math.sin(dLat / 2) ** 2 +
    Math.cos(toRad(lat1)) * Math.cos(toRad(lat2)) * Math.sin(dLng / 2) ** 2;
  return R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
}

/** Authoritative pricing: what the user pays, the platform fee and the assistant payout. */
function computeCharges(hourlyRate, hours, commissionRate = COMMISSION_RATE) {
  const rate = Number(hourlyRate);
  const totalAmount = round2(rate * hours);
  const platformFee = round2(totalAmount * commissionRate);
  return {
    hourlyRate: round2(rate),
    estimatedHours: hours,
    totalAmount,
    commissionRate,
    platformFee,
    assistantPayout: round2(totalAmount - platformFee),
  };
}

/**
 * Scores assistants against the requested needs (same ordering as the app):
 * most matched needs first, then highest rating, then nearest.
 * If nothing fits the budget the budget filter is relaxed instead of hiding results.
 */
function matchAssistants(assistants, { needs = [], budgetPerHour = null } = {}) {
  const activeNeeds = normalizeNeeds(needs);
  const hasBudget = budgetPerHour !== null && budgetPerHour !== undefined && budgetPerHour !== '';
  const budget = hasBudget ? Number(budgetPerHour) : null;

  const scored = (assistants || [])
    .map((assistant) => {
      const matchedNeeds = matchedNeedsFor(assistant.skills, activeNeeds);
      const price = Number(assistant.hourlyPrice);
      return {
        assistant,
        score: matchedNeeds.length,
        matchedNeeds,
        matchesBudget: budget === null ? true : price <= budget,
      };
    })
    .filter((entry) => entry.score > 0)
    .sort(
      (a, b) =>
        b.score - a.score ||
        Number(b.assistant.ratingAvg || 0) - Number(a.assistant.ratingAvg || 0) ||
        Number(a.assistant.distanceKm || 0) - Number(b.assistant.distanceKm || 0)
    );

  if (budget !== null) {
    const withinBudget = scored.filter((entry) => entry.matchesBudget);
    if (withinBudget.length > 0) return withinBudget;
  }
  return scored;
}

function canTransition(fromStatus, toStatus) {
  return (ALLOWED_TRANSITIONS[fromStatus] || []).includes(toStatus);
}

const UUID_RE = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

function isUuid(value) {
  return typeof value === 'string' && UUID_RE.test(value);
}

module.exports = {
  COMMISSION_RATE,
  NEEDS,
  BOOKING_STATUSES,
  ALLOWED_TRANSITIONS,
  round2,
  normalizeNeeds,
  supportsNeed,
  matchedNeedsFor,
  estimateHours,
  haversineKm,
  computeCharges,
  matchAssistants,
  canTransition,
  isUuid,
};
