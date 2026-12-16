export function memoryPair(slides, page) {
  if (slides.length <= 2) return slides
  const start = (page * 2) % slides.length
  return [slides[start], slides[(start + 1) % slides.length]]
}

export function memorySlides(memories, recent, failed) {
  const excluded = new Set([...failed, ...recent.map(item => item.id)])
  return memories.filter(item => {
    if (!item.id || excluded.has(item.id)) return false
    excluded.add(item.id)
    return true
  })
}

export function memoryDate(localDateTime) {
  // Immich already supplies the camera's local calendar date.
  const date = new Date(localDateTime?.slice(0, 10))
  if (Number.isNaN(date.getTime())) return 'Looking back'
  return date.toLocaleDateString('en-GB', { month: 'short', year: 'numeric', timeZone: 'UTC' })
}
