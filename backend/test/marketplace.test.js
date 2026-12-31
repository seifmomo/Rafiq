const test = require('node:test');
const assert = require('node:assert/strict');

const {
  normalizeNeeds,
  supportsNeed,
  estimateHours,
  haversineKm,
  computeCharges,
  matchAssistants,
  canTransition,
  isUuid,
} = require('../src/services/marketplace');

const assistants = [
  {
    id: 'a1', displayName: 'Hassan', ratingAvg: 4.9,
    skills: ['Wheelchair', 'Mobility', 'Physical Support'],
    hourlyPrice: 150, distanceKm: 2.0,
  },
  {
    id: 'a2', displayName: 'Mona', ratingAvg: 4.8,
    skills: ['Sign Language', 'Deaf Culture', 'Hearing'],
    hourlyPrice: 180, distanceKm: 3.0,
  },
  {
    id: 'a3', displayName: 'Omar', ratingAvg: 4.7,
    skills: ['Visual', 'Vision', 'Reading Assistance'],
    hourlyPrice: 140, distanceKm: 1.0,
  },
];

test('normalizeNeeds accepts enum names and loose text, drops junk', () => {
  assert.deepEqual(
    normalizeNeeds(['wheelchair', 'sign language', 'WHEELCHAIR', 'nonsense', 42]),
    ['WHEELCHAIR', 'SIGN_LANGUAGE']
  );
  assert.deepEqual(normalizeNeeds('not-an-array'), []);
});

test('supportsNeed mirrors the client skill keywords', () => {
  assert.equal(supportsNeed(['Wheelchair'], 'WHEELCHAIR'), true);
  assert.equal(supportsNeed(['Mobility Companion'], 'WHEELCHAIR'), true);
  assert.equal(supportsNeed(['Mobility Companion'], 'VISUAL'), false);
  assert.equal(supportsNeed(['Anything'], 'MULTIPLE'), true);
});

test('estimateHours: minimum one hour, rounds to nearest half hour', () => {
  assert.equal(estimateHours(0), 1);
  assert.equal(estimateHours(1.8), 1);
  assert.equal(estimateHours(15), 1);
  assert.equal(estimateHours(22.5), 1.5);
  assert.equal(estimateHours(30), 2);
  assert.equal(estimateHours(60), 4);
});

test('computeCharges splits total into platform fee and assistant payout', () => {
  const charges = computeCharges(150, 1.5);
  assert.equal(charges.totalAmount, 225);
  assert.equal(charges.platformFee, 33.75);
  assert.equal(charges.assistantPayout, 191.25);
  assert.equal(charges.commissionRate, 0.15);
});

test('matchAssistants ranks by matched needs, then rating, then distance', () => {
  const results = matchAssistants(assistants, {
    needs: ['WHEELCHAIR', 'SIGN_LANGUAGE'],
    budgetPerHour: 200,
  });
  // Hassan matches only WHEELCHAIR, Mona only SIGN_LANGUAGE -> tie on score, Hassan higher rating.
  assert.deepEqual(results.map((r) => r.assistant.id), ['a1', 'a2']);
  assert.deepEqual(results[0].matchedNeeds, ['WHEELCHAIR']);
  assert.equal(results[0].matchesBudget, true);
});

test('matchAssistants filters by budget when possible and relaxes otherwise', () => {
  const within = matchAssistants(assistants, { needs: ['VISUAL'], budgetPerHour: 150 });
  assert.deepEqual(within.map((r) => r.assistant.id), ['a3']);

  const relaxed = matchAssistants(assistants, { needs: ['VISUAL'], budgetPerHour: 100 });
  assert.deepEqual(relaxed.map((r) => r.assistant.id), ['a3']);
  assert.equal(relaxed[0].matchesBudget, false);
});

test('matchAssistants returns nothing when no assistant covers the need', () => {
  const mobilityOnly = [assistants[0]];
  assert.deepEqual(matchAssistants(mobilityOnly, { needs: ['HEARING'] }), []);
  // Mona covers hearing, so she is the only match for that need.
  assert.deepEqual(matchAssistants(assistants, { needs: ['HEARING'] }).map((r) => r.assistant.id), ['a2']);
});

test('booking state machine allows only valid transitions', () => {
  assert.equal(canTransition('requested', 'accepted'), true);
  assert.equal(canTransition('requested', 'completed'), false);
  assert.equal(canTransition('accepted', 'in_progress'), true);
  assert.equal(canTransition('in_progress', 'completed'), true);
  assert.equal(canTransition('completed', 'cancelled'), false);
  assert.equal(canTransition('cancelled', 'accepted'), false);
});

test('haversineKm returns ~0 for the same point and a sensible city distance', () => {
  assert.equal(haversineKm(30.0444, 31.2357, 30.0444, 31.2357), 0);
  const km = haversineKm(30.0444, 31.2357, 30.0626, 31.2497); // downtown -> Heliopolis
  assert.ok(km > 1.5 && km < 4, `expected 1.5-4 km, got ${km}`);
});

test('isUuid validates UUID strings', () => {
  assert.equal(isUuid('11111111-2222-3333-4444-555555555555'), true);
  assert.equal(isUuid('a1'), false);
  assert.equal(isUuid(null), false);
});
