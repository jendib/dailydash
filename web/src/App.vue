<template>
  <main class="dashboard">
    <header class="masthead">
      <h1>{{ greeting }}<span>.</span></h1>
      <svg class="horizon" viewBox="0 0 760 80" preserveAspectRatio="none" aria-hidden="true">
        <defs>
          <linearGradient id="ridge">
            <stop stop-color="#648aff" stop-opacity="0" />
            <stop offset=".35" stop-color="#648aff" />
            <stop offset=".66" stop-color="#af93ef" />
            <stop offset="1" stop-color="#f8ae86" stop-opacity="0" />
          </linearGradient>
        </defs>
        <path fill="url(#ridge)" opacity=".21" d="M0 66 112 49 148 53 239 22 266 33 288 29 373 54 469 36 517 45 592 28 760 66Z"/>
        <path fill="#080d16" d="M0 66 151 60 256 50 326 58 412 40 458 50 539 34 608 54 760 66V80H0Z"/>
        <path stroke="url(#ridge)" fill="none" stroke-width="1.5" d="M0 66 151 60 256 50 326 58 412 40 458 50 539 34 608 54 760 66"/>
        <path fill="#bba9fa" d="m329 10 1.6 5.4L336 17l-5.4 1.6L329 24l-1.6-5.4L322 17l5.4-1.6Z"/>
        <path stroke="#87cfea" stroke-width="3" stroke-linecap="round" d="M170 28h0M297 10h0M390 25h0M510 17h0M576 9h0"/>
      </svg>
      <div class="clock"><p>{{ today }}</p><time>{{ clock }}</time></div>
    </header>

    <div class="dashboard-grid">
      <div class="column conditions-column">
        <section class="panel weather-panel" aria-labelledby="weather-title">
          <div class="panel-heading"><h2 id="weather-title"><CloudIcon />Outside today</h2><span class="tag"><component :is="currentWeather?.is_day === 1 ? SunIcon : MoonIcon" />{{ currentWeather ? (currentWeather.is_day === 1 ? 'Daytime' : 'Nighttime') : 'Waiting' }}</span></div>
          <div class="weather-hero"><div><p class="temperature">{{ number(currentWeather?.temperature_2m) }}<span>°</span></p><p class="weather-description">{{ condition.label }}</p><p class="weather-inline">Wind <strong>{{ number(currentWeather?.wind_speed_10m) }} km/h</strong><span>Balcony <strong>{{ number(homeAssistant?.outdoorTemperature, 1) }}°C</strong></span></p></div><WeatherIcon :condition="condition" class="weather-icon" /></div>
          <div class="rain-forecast" aria-label="Hourly rain forecast">
            <span class="rain-caption">Rain<small>mm / hour</small></span>
            <div v-for="hour in rainForecast" :key="hour.time" class="rain-hour" :class="{ wet: hour.amount > 0, heavy: hour.amount >= 2 }" :title="`${hour.range}: ${rainLabel(hour.amount)}${hour.amount == null ? '' : ' · ' + hour.amount.toFixed(1) + ' mm'}`">
              <span class="rain-hour-label">{{ hour.label }}<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" role="img" :aria-label="rainLabel(hour.amount)">
                <path v-if="hour.amount == null" d="M8 12h8" />
                <circle v-else-if="hour.amount <= 0" cx="12" cy="12" r="4" />
                <template v-else><path d="M6 14a4 4 0 1 1 0-8 6 6 0 0 1 11 1 3.5 3.5 0 1 1 1 7Z" /><path d="m12 18-1 3" /><path v-if="hour.amount >= 2" d="m6 18-1 3m13-3-1 3" /></template>
              </svg></span><strong>{{ number(hour.amount, 1) }}</strong>
            </div>
            <span v-if="!rainForecast.length" class="rain-unavailable">Hourly forecast unavailable</span>
          </div>
          <p v-if="errors.weather" class="status">{{ errors.weather }}</p>
        </section>

        <section class="panel home-panel" :class="{ 'red-day': isRedDay }" aria-labelledby="home-title">
          <div class="panel-heading"><h2 id="home-title"><HomeIcon />At home</h2><span class="live-dot" :class="{ muted: !homeAssistant || errors.home }"></span></div>
          <div class="home-readings"><div><p class="label">Indoor</p><p class="reading">{{ number(homeAssistant?.indoorTemperature, 1) }}<small> °C</small></p></div><div><p class="label">Air quality · CO₂</p><p class="reading" :class="co2Class">{{ number(homeAssistant?.co2Level) }}<small> ppm</small></p></div></div>
          <div class="tempo-row">
            <div class="tempo-day" :class="tempoClass(homeAssistant?.tempoToday)"><span class="label">Now · until 06:00</span><strong class="tempo"><ExclamationTriangleIcon v-if="isRedDay" />{{ homeAssistant?.tempoToday || '—' }}<small v-if="isRedDay">RED DAY</small></strong></div>
            <div class="tempo-day" :class="tempoClass(homeAssistant?.tempoTomorrow)"><span class="label">Next · from 06:00</span><strong class="tempo"><ExclamationTriangleIcon v-if="isRedTomorrow" />{{ homeAssistant?.tempoTomorrow || '—' }}<small v-if="isRedTomorrow">RED DAY</small></strong></div>
          </div>
          <div class="tempo-totals"><span class="label">Since 06:00</span><strong>{{ tempoCost }}</strong><span>{{ number(homeAssistant?.tempoDailyEnergy, 1) }} <small>kWh</small></span></div>
          <p v-if="errors.home" class="status">{{ errors.home }}</p>
        </section>

        <section class="panel shopping-panel" aria-labelledby="shopping-title">
          <div class="panel-heading"><h2 id="shopping-title"><ShoppingBagIcon />Pick up</h2><span class="count">{{ shoppingList.length }}</span></div>
          <ul class="shopping-list"><li v-for="(item, index) in shoppingList" :key="`${index}-${item}`"><span class="check-circle"></span>{{ item }}</li></ul>
          <p v-if="!shoppingList.length" class="empty">{{ loaded.shopping ? 'All stocked up.' : 'Loading your list…' }}</p>
          <p v-if="errors.shopping" class="status">{{ errors.shopping }}</p>
        </section>
      </div>

      <div class="column agenda-column">
        <section class="panel agenda-panel" aria-labelledby="agenda-title">
          <div class="panel-heading"><h2 id="agenda-title"><CalendarDaysIcon />Coming up</h2><span class="tag">Family agenda</span></div>
          <div class="agenda-list"><article v-for="(event, index) in calendar" :key="`${event.startDate}-${event.title}-${index}`" class="event">
            <div class="date-tile"><span>{{ eventMonth(event.startDate) }}</span><strong>{{ eventDay(event.startDate) }}</strong></div>
            <div class="event-content"><p class="event-date">{{ formatEventRange(event.startDate, event.endDate) }}</p><h3>{{ event.title || 'Untitled event' }}</h3><p v-if="event.description" class="event-description">{{ event.description }}</p><p v-if="event.location" class="event-location"><MapPinIcon />{{ event.location }}</p></div>
          </article></div>
          <p v-if="!calendar.length" class="empty">{{ loaded.calendar ? 'A little room to slow down. No upcoming events.' : 'Loading your agenda…' }}</p>
          <p v-if="errors.calendar" class="status">{{ errors.calendar }}</p>
        </section>

        <section v-if="departures.length || transitError" class="panel transit-panel" aria-labelledby="transit-title">
          <div class="panel-heading"><h2 id="transit-title"><img class="tcl-logo" src="./assets/tcl/tcl-sytral.svg" alt="TCL" />Next departures</h2></div>
          <p v-if="transitError" class="status">Departures unavailable · retrying automatically</p>
          <div v-for="ride in liveDepartures" :key="ride.line + ride.destination" class="departure">
            <span class="line-badge">
              <img class="line-logo" :src="lineLogos[ride.line]" :alt="ride.line" />
              <span v-if="alertLines.has(ride.line)" class="line-warning" role="img" aria-label="Traffic alert">!</span>
            </span>
            <div>{{ ride.destination }}<small>{{ ride.stop }}</small></div>
            <div class="departure-times">
              <b>{{ ride.times[0] || '—' }}</b>
              <span v-if="ride.times[1]">{{ ride.times[1] }}</span>
            </div>
          </div>
          <div v-if="transitAlerts.length" class="transit-alerts">
            <aside v-for="(alert, index) in transitAlerts" :key="index" class="transit-alert" :aria-hidden="index !== alertIndex">
              <div>
                <ExclamationTriangleIcon />
                <img :src="lineLogos[alert.line]" :alt="alert.line" />
                <strong>{{ alert.title }}</strong>
                <span v-if="transitAlerts.length > 1">{{ index + 1 }}/{{ transitAlerts.length }}</span>
              </div>
              <p>{{ alert.message }}</p>
            </aside>
          </div>
          <p v-else-if="alertsError" class="status">Traffic alerts unavailable</p>
        </section>
      </div>

      <section class="panel photos-panel" aria-label="Memories and recent photos and videos">
        <aside v-if="pair.length" class="memory-strip" aria-label="Memories">
          <figure v-for="memory in pair" :key="memory.id" class="memory-frame">
            <img :src="mediaUrl(memory.id, 'preview')" alt="Family memory" @error="failedMemories.add(memory.id)" />
            <template v-if="memory.type === 'VIDEO'">
              <span class="video-badge" aria-label="Video">▶</span>
              <VideoPreview v-if="activeVideo === memory.id" :src="mediaUrl(memory.id, 'video')" @done="stopVideo" />
            </template>
            <figcaption class="memory-caption">{{ memoryDate(memory.localDateTime) }}</figcaption>
          </figure>
        </aside>
        <div v-if="photos.length" class="photo-wall">
          <figure v-for="({ id, type }, index) in visibleMedia" :key="id">
            <img :src="mediaUrl(id, 'preview')" :alt="`Recent family memory ${index + 1}`" @error="onPhotoError" />
            <template v-if="type === 'VIDEO'">
              <span class="video-badge" aria-label="Video">▶</span>
              <VideoPreview v-if="activeVideo === id" :src="mediaUrl(id, 'video')" @done="activeVideo = null" />
            </template>
          </figure>
        </div>
        <div v-else class="photo-empty"><PhotoIcon /><p>{{ loaded.photos ? 'New memories will appear here.' : 'Gathering your memories…' }}</p></div>
        <p v-if="errors.photos" class="status">{{ errors.photos }}</p>
      </section>
    </div>
  </main>
</template>

<script setup>
import { computed, onMounted, onUnmounted, reactive, ref } from 'vue'
import axios from 'axios'
import { CalendarDaysIcon, CloudIcon, ExclamationTriangleIcon, HomeIcon, MapPinIcon, MoonIcon, PhotoIcon, ShoppingBagIcon, SunIcon } from '@heroicons/vue/24/outline'
import WeatherIcon from './components/WeatherIcon.vue'
import VideoPreview from './components/VideoPreview.vue'
import { departureTimes } from './transit.js'
import metroD from './assets/tcl/D.svg'
import tramT6 from './assets/tcl/T6.svg'
import busC25 from './assets/tcl/C25.svg'
import { memoryDate, memoryPair, memorySlides } from './memories.js'
import { createDeploymentChecker } from './deployment.js'
import { formatEventRange, hourlyRainForecast, parseEventDate, weatherCondition } from './dashboard.js'

const zone = 'Europe/Paris'
const now = ref(new Date())
const homeAssistant = ref(null)
const shoppingList = ref([])
const calendar = ref([])
const weather = ref(null)
const photos = ref([])
const memories = ref([])
const failedMemories = reactive(new Set())
const slideNumber = ref(0)
const slides = computed(() => memorySlides(memories.value, visibleMedia.value, failedMemories))
const pair = computed(() => memoryPair(slides.value, slideNumber.value))
const errors = reactive({})
const loaded = reactive({})
const refreshing = ref(false)
const currentWeather = computed(() => weather.value?.current)
const rainForecast = computed(() => hourlyRainForecast(weather.value?.hourly, now.value.getTime()))
// Compact visual buckets, in mm/hour; exact amounts remain visible below.
const rainLabel = amount => amount == null ? 'Forecast unavailable' : amount <= 0 ? 'No rain' : amount < 2 ? 'Light rain' : 'Heavier rain'
const condition = computed(() => weatherCondition(currentWeather.value?.weather_code, currentWeather.value?.is_day))
const clock = computed(() => now.value.toLocaleTimeString('en-GB', { hour: '2-digit', minute: '2-digit', timeZone: zone }))
const today = computed(() => now.value.toLocaleDateString('en-GB', { weekday: 'long', day: 'numeric', month: 'long', timeZone: zone }))
const greeting = computed(() => {
  const hour = Number(new Intl.DateTimeFormat('en-GB', { hour: '2-digit', hourCycle: 'h23', timeZone: zone }).format(now.value))
  return hour < 12 ? 'Good morning' : hour < 18 ? 'Good afternoon' : 'Good evening'
})
const co2Class = computed(() => homeAssistant.value?.co2Level >= 1500 ? 'air-high' : homeAssistant.value?.co2Level >= 1000 ? 'air-medium' : '')
const number = (value, digits = 0) => value == null || !Number.isFinite(Number(value)) ? '—' : Number(value).toFixed(digits)
const isRedDay = computed(() => homeAssistant.value?.tempoToday?.toLowerCase() === 'rouge')
const isRedTomorrow = computed(() => homeAssistant.value?.tempoTomorrow?.toLowerCase() === 'rouge')
const tempoCost = computed(() => homeAssistant.value?.tempoDailyCost == null ? '— €' : new Intl.NumberFormat('fr-FR', { style: 'currency', currency: 'EUR' }).format(homeAssistant.value.tempoDailyCost))
const tempoClass = value => ({ bleu: 'tempo-blue', blanc: 'tempo-white', rouge: 'tempo-red' })[value?.toLowerCase()] || ''
const eventMonth = value => { const date = parseEventDate(value); return date ? date.toLocaleDateString('en-GB', { month: 'short', timeZone: zone }) : 'TBC' }
const eventDay = value => { const date = parseEventDate(value); return date ? date.toLocaleDateString('en-GB', { day: '2-digit', timeZone: zone }) : '—' }
const mediaUrl = (id, endpoint) => `${(window.API_URL || '').replace(/\/$/, '')}/photos/${encodeURIComponent(id)}/${endpoint}`
const visibleMedia = computed(() => photos.value.slice(0, 9).map(item => typeof item === 'string' ? { id: item } : item))
const activeVideo = ref(null)
let lastVideo, videoTimer, memoryTurn = false
function rotateMedia() {
  if (document.hidden) return
  memoryTurn = !memoryTurn
  if (memoryTurn) {
    if (!slides.value.length) return
    slideNumber.value++
    const videos = pair.value.filter(item => item.type === 'VIDEO')
    const round = Math.floor(slideNumber.value * 2 / slides.value.length)
    if (!activeVideo.value && videos.length) activeVideo.value = videos[round % videos.length].id
    return
  }
  if (activeVideo.value) return
  const videos = visibleMedia.value.filter(item => item.type === 'VIDEO')
  if (!videos.length) return
  const next = videos.findIndex(item => item.id === lastVideo) + 1
  lastVideo = videos[next % videos.length].id
  activeVideo.value = lastVideo
}
function stopVideo() {
  activeVideo.value = null
}
const onPhotoError = event => { event.target.style.visibility = 'hidden' }
const controller = new AbortController()
// Official pictograms from https://www.tcl.fr/lignes
const lineLogos = { D: metroD, T6: tramT6, C25: busC25 }
const departures = ref([])
const liveDepartures = computed(() => departures.value.map(ride => ({
  ...ride, times: departureTimes(ride, now.value.getTime()),
})))
const transitError = ref(false)
const transitAlerts = ref([])
const alertLines = computed(() => new Set(transitAlerts.value.map(alert => alert.line)))
const alertsError = ref(false)
const alertIndex = computed(() => Math.floor(now.value.getTime() / 15000) % (transitAlerts.value.length || 1))
let transitTimer, alertsTimer
async function loadAlerts() {
  try {
    const { data } = await axios.get('transit/alerts', { timeout: 10000, signal: controller.signal })
    if (!Array.isArray(data)) throw new Error('Invalid traffic alerts')
    transitAlerts.value = data
    alertsError.value = false
  } catch (error) {
    if (axios.isCancel(error)) return
    transitAlerts.value = []
    alertsError.value = true
  }
}
async function loadTransit() {
  try {
    const { data } = await axios.get('transit', { timeout: 22000, signal: controller.signal })
    if (!Array.isArray(data)) throw new Error('Invalid departures')
    departures.value = data
    transitError.value = false
    if (!data.length) {
      clearInterval(transitTimer)
      clearInterval(alertsTimer)
    }
  } catch (error) {
    if (axios.isCancel(error)) return
    departures.value = []
    transitError.value = true
  }
}
let refreshTimer, clockTimer
let deploymentTimer
const checkDeployment = import.meta.env.PROD ? createDeploymentChecker(__APP_VERSION__) : null

async function load() {
  if (refreshing.value) return
  refreshing.value = true
  const sources = [
    ['shopping', 'shopping-list', shoppingList], ['calendar', 'calendar', calendar],
    ['home', 'home-assistant', homeAssistant], ['photos', 'photos/latest', photos],
    ['memories', 'photos/memories', memories],
    ['weather', 'https://api.open-meteo.com/v1/forecast?latitude=45.7485&longitude=4.8467&current=precipitation,weather_code,temperature_2m,wind_speed_10m,is_day&hourly=rain,showers&forecast_days=2&timeformat=unixtime&timezone=Europe%2FParis', weather],
  ]
  await Promise.allSettled(sources.map(async ([key, url, target]) => {
    try {
      const { data } = await axios.get(url, { timeout: 20000, signal: controller.signal })
      if (key === 'memories') {
        failedMemories.clear()
        if (!Array.isArray(data)) throw new Error('Invalid memory list')
      }
      target.value = data
      loaded[key] = true
      errors[key] = ''
    } catch (error) {
      if (key === 'memories') memories.value = []
      if (!axios.isCancel(error)) errors[key] = loaded[key] ? 'Connection interrupted · showing last available data' : 'Temporarily unavailable · retrying automatically'
    }
  }))
  refreshing.value = false
}
onMounted(() => {
  loadTransit()
  transitTimer = setInterval(loadTransit, 30000)
  loadAlerts()
  alertsTimer = setInterval(loadAlerts, 60000)
  load()
  // Stagger the two 12-second rotations so they share a single decoder.
  videoTimer = setInterval(rotateMedia, 6000)
  document.addEventListener('visibilitychange', stopVideo)
  if (checkDeployment) {
    checkDeployment()
    deploymentTimer = setInterval(checkDeployment, 60000)
  }
  refreshTimer = setInterval(load, 600000)
  clockTimer = setInterval(() => { now.value = new Date() }, 1000)
})
onUnmounted(() => {
  clearInterval(alertsTimer)
  clearInterval(transitTimer)
  clearInterval(videoTimer)
  document.removeEventListener('visibilitychange', stopVideo)
  clearInterval(refreshTimer)
  clearInterval(clockTimer)
  clearInterval(deploymentTimer)
  controller.abort()
})
</script>

<style scoped>
.photo-wall figure { position: relative; }
.memory-strip { display: flex; gap: 10px; margin-bottom: 10px; height: clamp(135px, 26vh, 300px); }
.memory-frame { flex: 1; min-width: 0; position: relative; margin: 0; overflow: hidden; border-radius: 12px; background: #10191e; }
.memory-frame img { position: absolute; inset: 0; width: 100%; height: 100%; }
.memory-frame img, .memory-frame :deep(video) { object-fit: cover; }
.memory-caption { position: absolute; bottom: 8px; left: 8px; padding: 4px 8px; border-radius: 7px; background: #060b16d9; font-size: 14px; font-weight: 500; }
@media (prefers-reduced-motion: no-preference) {
  .memory-frame { animation: reveal-memory .45s ease-out; }
  @keyframes reveal-memory { from { opacity: 0; transform: translateX(12px); } }
}
.video-badge { position: absolute; bottom: 7px; right: 7px; background: #0009; border-radius: 50%; width: 24px; line-height: 24px; text-align: center; color: white; font-size: 12px; }
.tempo-row .tempo-day { padding: 8px; border-radius: 9px; background: #ffffff05; gap: 5px; }
.tempo-day.tempo-red { background: #eb645b2b; box-shadow: inset 0 0 0 1px #ff928b80; }
.tempo-day.tempo-red .label { color: #ffbeb6; }
.tempo-day .tempo { font-weight: 500; }
.tempo-day .tempo::before { background: #81929e; }
.tempo-day.tempo-blue .tempo::before { background: #83b7ff; }
.tempo-day.tempo-white .tempo::before { background: #eff2f4; }
.tempo-day.tempo-red .tempo { color: #ffb1a6; font-weight: 700; }
.tempo-day.tempo-red .tempo::before { display: none; }
.tempo svg { width: 16px; height: 16px; flex-shrink: 0; }
.tempo small { font-size: 8px; color: inherit; letter-spacing: .04em; }
.tempo-totals { display: flex; align-items: baseline; flex-wrap: wrap; gap: 6px 12px; margin-top: 10px; }
.tempo-totals strong { font-size: 20px; font-weight: 500; color: var(--accent); }
.tempo-totals > span:last-child { color: #b6c8c3; font-size: 13px; }
.weather-inline { display: flex; flex-wrap: wrap; gap: 4px 12px; color: #a6bac5; font-size: 12px; line-height: 18px; margin-top: 2px; }
.weather-inline strong { color: #dbe7ed; font-weight: 500; }
.rain-forecast { display: grid; grid-template-columns: 38px repeat(6, minmax(0, 1fr)); gap: 3px; padding-top: 16px; border-top: 1px solid #ffffff12; align-items: center; }
.rain-caption { color: #c5d6df; font-size: 11px; }
.rain-caption small { display: block; font-size: 8px; color: #9eb0bc; white-space: nowrap; margin-top: 4px; }
.rain-hour { text-align: center; font-variant-numeric: tabular-nums; }
.rain-hour > .rain-hour-label { display: flex; justify-content: center; align-items: center; gap: 2px; color: #a6bac5; font-size: 10px; line-height: 15px; }
.rain-hour-label svg { width: 12px; height: 12px; flex-shrink: 0; }
.rain-hour.wet .rain-hour-label svg { color: #8fd1ff; }
.rain-hour.heavy .rain-hour-label svg { color: #b4a5ff; }
.rain-hour strong { display: block; color: #b3c4ce; font-size: 14px; line-height: 20px; font-weight: 500; margin-top: 4px; }
.rain-hour.wet strong { color: #8fd1ff; }
.rain-hour.heavy strong { color: #b4a5ff; }
.rain-hour.wet { background: #78baff10; border-radius: 8px; }
@media (min-width: 1800px) {
  .rain-hour > .rain-hour-label, .rain-caption { font-size: 13px; }
  .rain-hour strong { font-size: 16px; }
  .rain-caption small { font-size: 10px; }
  .event .event-location { font-size: 14px; }
}
.rain-unavailable { grid-column: 2 / -1; color: #9eb0bc; font-size: 11px; line-height: 36px; text-align: center; }
small { font-size: 11px; color: #9eb0bc; font-weight: 400; letter-spacing: 0; }
.dashboard { min-height: 100dvh; padding: clamp(14px, 1.5vw, 28px); color: #dce4ef; background: #080d16; color-scheme: dark; font-family: 'Segoe UI', system-ui, sans-serif; }
.masthead { display: flex; justify-content: space-between; align-items: center; margin-bottom: 18px; }
.horizon { flex: 1; min-width: 0; max-width: 850px; height: clamp(44px, 6.5vh, 76px); margin: 0 4vw; }
@media (max-width: 800px) { .horizon { display: none; } }
@media (min-width: 1100px) {
  .clock { display: flex; align-items: center; gap: 24px; }
  .masthead .clock p { margin: 0; font-size: clamp(15px, 1.05vw, 21px); }
  .clock time { padding-left: 24px; border-left: 1px solid #293447; }
}
h1 { font-size: clamp(28px, 2.5vw, 46px); font-weight: 600; letter-spacing: -.045em; line-height: 1.15; } h1 span { color: #6edbc5; }
.clock { text-align: right; } .clock time { font-size: clamp(30px, 3vw, 56px); color: #88dfd0; font-weight: 500; letter-spacing: -.04em; font-variant-numeric: tabular-nums; line-height: 1; } .clock p { color: #acb9d1; margin-top: 9px; font-size: 14px; }
.dashboard-grid { display: grid; grid-template-columns: minmax(270px, 1fr) minmax(290px, 1.12fr) minmax(400px, 1.8fr); gap: 16px; align-items: start; }
.column { display: grid; gap: 16px; } .panel { background: linear-gradient(135deg, var(--tint), transparent 58%), #101722; border: 1px solid #ffffff10; border-radius: 22px; padding: 18px; overflow: hidden; }
.weather-panel { --accent: #82ccff; --tint: #183454; }
.home-panel { --accent: #6cdcc1; --tint: #10302f; --scene: url('./assets/home.webp'); }
.home-panel.red-day { --accent: #ff9a89; --tint: #43272b; --shade: #25232c; border-color: #fa8c7880; }
.shopping-panel { --accent: #f5bc7b; --tint: #2b211e; --scene: url('./assets/shopping.webp'); }
.agenda-panel { --accent: #bca6ff; --tint: #221e39; --scene: url('./assets/agenda.webp'); }
.home-panel, .shopping-panel, .agenda-panel {
  background:
    linear-gradient(145deg, var(--tint), color-mix(in srgb, var(--shade, #101722) 89%, transparent) 75%),
    var(--scene) center bottom / 100% auto no-repeat #101722;
}
.transit-panel {
  --accent: #85d9ef;
  container-type: inline-size;
  background:
    linear-gradient(145deg, rgb(9 34 49 / 92%), rgb(7 16 28 / 87%) 60%, rgb(7 16 28 / 93%)),
    url('./assets/tcl/background.webp') center bottom / 100% auto no-repeat #101722;
}
.transit-panel .departure small { color: #c1ced7; }
.transit-panel .panel-heading { margin-bottom: 6px; }
/* All notices size the same grid cell, including the ones hidden during rotation. */
.transit-alerts { display: grid; margin-top: 8px; }
.transit-alert { grid-area: 1 / 1; min-width: 0; padding: 10px 12px; border-radius: 12px; background: #ffba4312; color: #ffcd80; font-size: 13px; overflow-wrap: anywhere; }
.transit-alert[aria-hidden="true"] { visibility: hidden; }
.transit-alert div { display: flex; align-items: center; gap: 7px; }
.transit-alert svg { width: 17px; flex: none; }
.transit-alert img { height: 17px; width: auto; flex: none; }
.transit-alert span { margin-left: auto; font-size: 11px; white-space: nowrap; }
.transit-alert p { margin-top: 5px; line-height: 1.4; color: #f0dfc8; }
.tcl-logo { width: 46px; filter: invert(1); }
.departure { display: grid; grid-template-columns: 66px minmax(0, 1fr) auto; align-items: center; gap: 10px; padding: 7px 0; font-size: 14px; overflow-wrap: anywhere; }
.line-badge { position: relative; justify-self: start; }
.line-logo { display: block; height: 22px; width: auto; }
.line-warning {
  position: absolute;
  right: -5px;
  bottom: -5px;
  display: grid;
  place-items: center;
  width: 15px;
  height: 15px;
  border: 1px solid white;
  border-radius: 50%;
  background: #f66b00;
  color: white;
  font: 800 12px/1 sans-serif;
}
.departure + .departure { border-top: 1px solid #ffffff0d; }
.departure:last-child { padding-bottom: 0; }
.departure small { display: block; color: #a7b5c0; margin-top: 2px; }
.departure-times { display: grid; grid-template-columns: 72px 62px; align-items: baseline; gap: 8px; text-align: right; white-space: nowrap; font-variant-numeric: tabular-nums; }
.departure-times b { font-size: 16px; color: var(--accent); }
.departure-times span { color: #b4c6d3; font-size: 13px; }
@container (max-width: 360px) {
  .departure { grid-template-columns: 54px minmax(0, 1fr) auto; gap: 6px; }
  .line-logo { height: 18px; }
  .departure-times { grid-template-columns: 62px 58px; gap: 5px; }
  .departure-times b { font-size: 14px; }
}
@container (max-width: 285px) {
  .departure { grid-template-columns: 54px minmax(0, 1fr); }
  .departure-times { grid-column: 2; justify-self: end; }
}
.panel-heading { display: flex; align-items: center; justify-content: space-between; gap: 12px; margin-bottom: 18px; } h2 { display: flex; align-items: center; gap: 10px; font-size: 16px; font-weight: 600; letter-spacing: -.02em; } h2 svg { width: 30px; height: 30px; padding: 5px; border-radius: 10px; background: color-mix(in srgb, var(--accent) 12%, transparent); color: var(--accent); flex-shrink: 0; }
.tag { display: inline-flex; align-items: center; gap: 5px; color: var(--accent); font-size: 12px; white-space: nowrap; } .tag svg { width: 14px; height: 14px; }
.weather-hero { display: flex; align-items: center; justify-content: space-between; margin-bottom: 12px; } .temperature { font-size: clamp(56px, 4.4vw, 84px); letter-spacing: -.07em; font-weight: 300; line-height: 1; } .temperature span { color: var(--accent); } .weather-description { color: var(--accent); margin-top: 10px; font-size: 16px; } .weather-icon { width: 92px; height: 92px; flex-shrink: 0; }

.live-dot { width: 7px; height: 7px; border-radius: 50%; background: var(--accent); box-shadow: 0 0 0 5px #73e5cb12; } .live-dot.muted { background: #a7adb3; }
.home-readings { display: grid; grid-template-columns: 1fr 1fr; gap: 20px; } .label { color: #9eafbb; font-size: 11px; } .reading { font-size: 30px; font-weight: 400; letter-spacing: -.04em; margin-top: 7px; white-space: nowrap; } .reading.air-medium { color: #efcc87; } .reading.air-high { color: #ffa292; }
.tempo-row { display: grid; grid-template-columns: 1fr 1fr; gap: 14px; border-top: 1px solid #ffffff0d; margin-top: 22px; padding-top: 18px; } .tempo-row > div { display: flex; flex-direction: column; gap: 9px; } .tempo { display: inline-flex; align-items: center; gap: 8px; font-size: 13px; } .tempo::before { content: ''; width: 8px; height: 8px; border-radius: 50%; background: #81929e; } .tempo-blue::before { background: #83b7ff; } .tempo-white::before { background: #eff2f4; } .tempo-red::before { background: #f7938d; }
.count { background: #f5bc7b18; border-radius: 20px; padding: 3px 10px; font-size: 13px; font-weight: 600; color: var(--accent); } .shopping-list { list-style: none; display: grid; gap: 13px; } .shopping-list li { display: flex; align-items: start; gap: 12px; font-size: 15px; color: #dbe3e8; line-height: 1.4; overflow-wrap: anywhere; } .check-circle { width: 13px; height: 13px; border: 1px solid #b98b60; border-radius: 4px; margin-top: 4px; flex-shrink: 0; }
.agenda-panel { min-height: 390px; } .agenda-list { display: grid; } .event { display: flex; align-items: start; gap: 16px; padding: 20px 0; border-bottom: 1px solid #ffffff0b; } .event:first-child { padding-top: 0; } .event:last-child { border: 0; padding-bottom: 0; } .date-tile { background: #ae8fff13; border: 1px solid #bca6ff24; color: var(--accent); border-radius: 14px; width: 51px; min-width: 51px; text-align: center; padding: 8px 4px; } .date-tile span { display: block; font-size: 10px; color: inherit; text-transform: uppercase; letter-spacing: .1em; } .date-tile strong { font-size: 25px; font-weight: 400; line-height: 1.3; } .event-content { min-width: 0; } .event-date { font-size: 11px; color: var(--accent); margin: 1px 0 7px; line-height: 1.5; } h3 { font-size: 17px; font-weight: 500; line-height: 1.4; overflow-wrap: anywhere; } .event-description { color: #a7b5c0; font-size: 13px; line-height: 1.6; margin-top: 7px; white-space: pre-line; overflow-wrap: anywhere; display: -webkit-box; -webkit-line-clamp: 3; -webkit-box-orient: vertical; overflow: hidden; } .event-location { display: flex; align-items: center; gap: 4px; color: #9eafc6; font-size: 11px; margin-top: 9px; overflow-wrap: anywhere; } .event:first-child .date-tile { background: #352a54; border-color: #bca6ff66; color: #d3c3ff; }
.event-location svg { color: var(--accent); width: 13px; height: 13px; flex-shrink: 0; }
.panel.photos-panel { background: #0e1520; padding: 10px; }
.memory-caption, .video-badge { z-index: 1; } .photo-wall { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 10px; } .photo-wall figure { aspect-ratio: 1; border-radius: 12px; overflow: hidden; background: #192333; margin: 0; } .photo-wall img { width: 100%; height: 100%; object-fit: cover; } .photo-empty { min-height: 350px; display: flex; flex-direction: column; justify-content: center; align-items: center; gap: 16px; color: #9aafb7; text-align: center; font-size: 14px; } .photo-empty svg { width: 48px; height: 48px; opacity: .4; }
.empty { color: #9bafb9; font-size: 14px; line-height: 1.6; } .status { color: #e6bc86; font-size: 11px; line-height: 1.5; margin-top: 16px; }
@media (min-width: 1100px) {
  .dashboard { height: 100dvh; display: flex; flex-direction: column; overflow: hidden; }
  .masthead { flex-shrink: 0; }
  .dashboard-grid { flex: 1; min-height: 0; align-items: stretch; }
  .column { grid-template-rows: auto auto minmax(0, 1fr); min-height: 0; }
  .agenda-column { grid-template-rows: minmax(0, 1fr); }
  .transit-panel { max-height: 58dvh; overflow-y: auto; }
  .agenda-panel { min-height: 0; overflow-y: auto; }
  .shopping-panel { min-height: 0; display: flex; flex-direction: column; }
  .shopping-list { overflow-y: auto; min-height: 0; }
  .shopping-panel .panel-heading { flex-shrink: 0; }
  .photos-panel { display: flex; flex-direction: column; min-height: 0; }
  .memory-strip { flex: .52; min-height: 0; }
  .photo-wall { flex: 1; min-height: 0; grid-template-rows: repeat(3, minmax(0, 1fr)); }
  .photo-wall figure { aspect-ratio: auto; min-height: 0; }
  .agenda-panel, .shopping-list { scrollbar-width: thin; scrollbar-color: #42535c transparent; }
}
@media (min-width: 1100px) and (max-height: 850px) {
  .dashboard { padding: 14px 18px; }
  .masthead { margin-bottom: 14px; }
  .panel { padding: 14px; border-radius: 18px; }
  .column, .dashboard-grid { gap: 12px; }
  .panel-heading { margin-bottom: 10px; }
  .weather-hero { margin-bottom: 0; }
  .temperature { font-size: 48px; }
  .weather-description { margin-top: 4px; }
  .weather-icon { width: 56px; height: 56px; }

  .tempo-row { margin-top: 8px; padding-top: 8px; }
  .tempo-row > div { gap: 5px; }
  .reading { font-size: 24px; margin-top: 3px; }

}
@media (min-width: 1800px) { .dashboard-grid { gap: 18px; } .column { gap: 18px; } .panel { padding: 22px; } h2 { font-size: 19px; } .label, .event-date { font-size: 13px; } h3 { font-size: 20px; } .event-description, .shopping-list li { font-size: 16px; } }
@media (max-width: 1099px) { .dashboard-grid { grid-template-columns: 1fr 1.2fr; } .photos-panel { grid-column: 1 / -1; } .photo-wall { grid-template-columns: repeat(5, minmax(0, 1fr)); } }
@media (max-width: 650px) { .dashboard { padding: 14px 12px; } .masthead { align-items: start; gap: 12px; } .clock p { font-size: 11px; max-width: 130px; } .eyebrow { font-size: 9px; } .dashboard-grid { grid-template-columns: minmax(0, 1fr); } .panel { padding: 16px; } .photo-wall { grid-template-columns: repeat(3, minmax(0, 1fr)); } }
</style>
