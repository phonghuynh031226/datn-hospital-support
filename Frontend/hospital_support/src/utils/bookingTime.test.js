import test from 'node:test'
import assert from 'node:assert/strict'
import { isSlotOpenAt } from './bookingTime.js'

test('keeps a time slot available until its ending time', () => {
  assert.equal(isSlotOpenAt('15:30 - 16:30', 16, 2), true)
  assert.equal(isSlotOpenAt('15:30 - 16:30', 16, 29), true)
})

test('closes a time slot when its ending time is reached', () => {
  assert.equal(isSlotOpenAt('15:30 - 16:30', 16, 30), false)
  assert.equal(isSlotOpenAt('15:30 - 16:30', 17, 0), false)
})
