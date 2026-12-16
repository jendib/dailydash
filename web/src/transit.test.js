import test from 'node:test'
import assert from 'node:assert/strict'
import { departureTimes } from './transit.js'

const ride = {
  departureAtMs: 61000, waitTime: '1 min',
  secondDepartureAtMs: 301000, secondWaitTime: '5 min', secondScheduled: true,
}

test('both columns count down from absolute times even after a delayed tick', () => {
  assert.deepEqual(departureTimes(ride, 0), ['1:01', '~5:01'])
  assert.deepEqual(departureTimes(ride, 1000), ['1:00', '~5:00'])
  assert.deepEqual(departureTimes(ride, 23500), ['0:38', '~4:38'])
})

test('promotes the following departure and drops expired times', () => {
  assert.deepEqual(departureTimes(ride, 61000), ['Now', '~4:00'])
  assert.deepEqual(departureTimes(ride, 62000), ['~3:59'])
  assert.deepEqual(departureTimes(ride, 302000), [])
})

test('keeps the original wait label when an older API omits timestamps', () => {
  assert.deepEqual(departureTimes({ waitTime: 'Proche' }, 1000), ['Proche'])
})
