const test = require('node:test');
const assert = require('node:assert/strict');

const { SCORE_ACTIONS, pointsForAction } = require('../src/services/scoring');

test('SCORE_ACTIONS matches the points awarded in the Android app', () => {
  assert.deepEqual(SCORE_ACTIONS, {
    chat_message: 10,
    voice_command: 15,
    add_place: 50,
  });
});

test('pointsForAction returns points for known actions only', () => {
  assert.equal(pointsForAction('chat_message'), 10);
  assert.equal(pointsForAction('voice_command'), 15);
  assert.equal(pointsForAction('add_place'), 50);
  assert.equal(pointsForAction('toString'), null);
  assert.equal(pointsForAction('__proto__'), null);
  assert.equal(pointsForAction('unknown'), null);
  assert.equal(pointsForAction(''), null);
  assert.equal(pointsForAction(null), null);
  assert.equal(pointsForAction(10), null);
});
