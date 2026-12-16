function countdown(atMs, fallback, scheduled, nowMs) {
  const prefix = scheduled ? '~' : ''
  if (atMs == null) return fallback ? prefix + fallback : null
  const seconds = Math.ceil((atMs - nowMs) / 1000)
  if (seconds < 0) return null
  if (seconds === 0) return prefix + 'Now'
  return prefix + Math.floor(seconds / 60) + ':' + String(seconds % 60).padStart(2, '0')
}

export function departureTimes(ride, nowMs) {
  return [
    countdown(ride.departureAtMs, ride.waitTime, ride.scheduled, nowMs),
    countdown(ride.secondDepartureAtMs, ride.secondWaitTime, ride.secondScheduled, nowMs),
  ].filter(Boolean)
}
