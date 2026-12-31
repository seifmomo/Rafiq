/** Database row -> API JSON mappers (camelCase for the mobile client). */

function num(value, fallback = 0) {
  if (value === null || value === undefined) return fallback;
  const n = Number(value);
  return Number.isFinite(n) ? n : fallback;
}

function nullableNum(value) {
  if (value === null || value === undefined) return null;
  const n = Number(value);
  return Number.isFinite(n) ? n : null;
}

function assistantJson(row) {
  return {
    id: row.id,
    userId: row.user_id,
    displayName: row.display_name,
    specialization: row.specialization,
    bio: row.bio,
    skills: row.skills || [],
    hourlyPrice: num(row.hourly_price),
    city: row.city,
    latitude: nullableNum(row.latitude),
    longitude: nullableNum(row.longitude),
    serviceRadiusKm: num(row.service_radius_km),
    status: row.status,
    verified: Boolean(row.verified),
    available: Boolean(row.available),
    ratingAvg: num(row.rating_avg),
    ratingCount: num(row.rating_count),
    createdAt: row.created_at,
    updatedAt: row.updated_at,
  };
}

/**
 * Expects a bookings row joined with assistant columns
 * (assistant_display_name, assistant_specialization, assistant_hourly_price,
 * assistant_verified, assistant_rating_avg, assistant_rating_count) and
 * optional my_rating / my_comment / customer_display_name.
 */
function bookingJson(row) {
  const json = {
    id: row.id,
    reference: row.reference,
    status: row.status,
    userId: row.user_id,
    assistantId: row.assistant_id,
    assistant: {
      id: row.assistant_id,
      displayName: row.assistant_display_name,
      specialization: row.assistant_specialization,
      hourlyPrice: num(row.assistant_hourly_price),
      verified: Boolean(row.assistant_verified),
      ratingAvg: num(row.assistant_rating_avg),
      ratingCount: num(row.assistant_rating_count),
    },
    needs: row.needs || [],
    fromLocation: row.from_location,
    toLocation: row.to_location,
    preferredDate: row.preferred_date,
    preferredTime: row.preferred_time,
    isRecurring: Boolean(row.is_recurring),
    distanceKm: num(row.distance_km),
    estimatedHours: num(row.estimated_hours),
    hourlyRate: num(row.hourly_rate),
    totalAmount: num(row.total_amount),
    commissionRate: num(row.commission_rate),
    platformFee: num(row.platform_fee),
    assistantPayout: num(row.assistant_payout),
    notes: row.notes,
    createdAt: row.created_at,
    updatedAt: row.updated_at,
    acceptedAt: row.accepted_at,
    startedAt: row.started_at,
    completedAt: row.completed_at,
    cancelledAt: row.cancelled_at,
    myRating: row.my_rating === undefined ? null : row.my_rating,
    myComment: row.my_comment === undefined ? null : row.my_comment,
  };
  if (row.customer_display_name !== undefined) {
    json.customerName = row.customer_display_name;
  }
  return json;
}

module.exports = { assistantJson, bookingJson };
