/**
 * Base SELECT for booking queries: joins the assistant profile, the customer
 * and the booking's review. Callers append WHERE / ORDER BY / LIMIT.
 */
const BOOKING_SELECT = `
  SELECT b.*,
         a.display_name AS assistant_display_name,
         a.specialization AS assistant_specialization,
         a.hourly_price AS assistant_hourly_price,
         a.verified AS assistant_verified,
         a.rating_avg AS assistant_rating_avg,
         a.rating_count AS assistant_rating_count,
         a.user_id AS assistant_user_id,
         r.rating AS my_rating,
         r.comment AS my_comment,
         u.display_name AS customer_display_name,
         u.email AS customer_email
  FROM bookings b
  JOIN assistant_profiles a ON a.id = b.assistant_id
  JOIN users u ON u.id = b.user_id
  LEFT JOIN reviews r ON r.booking_id = b.id
`;

module.exports = { BOOKING_SELECT };
