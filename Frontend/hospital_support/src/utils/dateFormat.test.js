import test from 'node:test'
import assert from 'node:assert/strict'
import { formatVietnameseDate } from './dateFormat.js'

test('formats an ISO appointment date without timezone conversion', () => {
  assert.equal(formatVietnameseDate('2026-09-02'), '02/09/2026')
})

test('returns a safe placeholder for an empty appointment date', () => {
  assert.equal(formatVietnameseDate(''), '---')
})
