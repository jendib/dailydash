import test from 'node:test'
import assert from 'node:assert/strict'
import { memoryDate, memoryPair, memorySlides } from './memories.js'

test('pairs wrap around odd lists without repeating a single memory', () => {
  assert.deepEqual(memoryPair([], 1), [])
  assert.deepEqual(memoryPair(['a'], 2), ['a'])
  assert.deepEqual(memoryPair(['a', 'b'], 3), ['a', 'b'])
  assert.deepEqual(memoryPair(['a', 'b', 'c'], 1), ['c', 'a'])
  assert.deepEqual(memoryPair(['a', 'b', 'c', 'd'], 1), ['c', 'd'])
})

test('keeps memory order and skips recent, duplicate and failed assets', () => {
  const items = ['a', 'b', 'c', 'a', 'd'].map(id => ({ id }))
  assert.deepEqual(memorySlides(items, [{ id: 'b' }], new Set(['c'])), [{ id: 'a' }, { id: 'd' }])
  assert.deepEqual(memorySlides(items, items, new Set()), [])
})

test('uses the original local month even near midnight', () => {
  assert.equal(memoryDate('2020-12-31T23:59:00Z'), 'Dec 2020')
  assert.equal(memoryDate(null), 'Looking back')
})
