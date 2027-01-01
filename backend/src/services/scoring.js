/**
 * Companion Score rules. The Android app awards the same points locally and
 * reports the action name so the server stays the source of truth for the
 * leaderboard. Clients never send raw point values.
 */
const SCORE_ACTIONS = Object.freeze({
  chat_message: 10,
  voice_command: 15,
  add_place: 50,
});

/** Returns the points for a known action name, or null when unknown. */
function pointsForAction(action) {
  if (typeof action !== 'string') return null;
  return Object.prototype.hasOwnProperty.call(SCORE_ACTIONS, action)
    ? SCORE_ACTIONS[action]
    : null;
}

module.exports = { SCORE_ACTIONS, pointsForAction };
