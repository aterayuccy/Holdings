import test from 'node:test'
import assert from 'node:assert/strict'
import { rateToBase, rebalance } from './rebalance.js'
import { pieSlices, signedCashFlow, splitCashFlow } from './portfolio-view.js'
const stock = (symbol, weight, quantity, price, fx = 1) => ({ symbol, weight, quantity, price, fx, currency: 'TWD' })
const rows = [stock('AAA', 50, 10, 100), stock('BBB', 50, 0, 50)]
test('rebalance existing holdings without cash flow', () => {
  const result = rebalance(rows, 0)
  assert.deepEqual(result.rows.map(row => row.deltaShares), [-5, 10])
  assert.equal(result.remainingCash, 0)
})
test('positive cash flow adds to target assets', () => {
  const result = rebalance(rows, 500)
  assert.equal(result.targetTotal, 1500)
  assert.deepEqual(result.rows.map(row => row.targetShares), [7.5, 15])
  assert.equal(result.remainingCash, 0)
  assert.equal(result.buys - result.sells + result.remainingCash, 500)
})
test('negative cash flow withdraws from target assets', () => {
  const result = rebalance(rows, -200)
  assert.equal(result.targetTotal, 800)
  assert.deepEqual(result.rows.map(row => row.deltaShares), [-6, 8])
  assert.equal(result.buys - result.sells + result.remainingCash, -200)
})
test('switching valuation currency keeps target share counts consistent', () => {
  const twd = [stock('2330.TW', 50, 10, 100, 1), { ...stock('AAPL', 50, 2, 50, 32.5), currency: 'USD' }]
  const usd = twd.map(row => ({ ...row, fx: rateToBase(row.fx, 'USD', 32.5, row.currency) }))
  assert.equal(rateToBase(1, 'TWD', null, 'TWD'), 1)
  assert.equal(rateToBase(32.5, 'USD', 32.5, 'USD'), 1)
  assert.equal(rateToBase(32.934, 'USD', 32.93, 'USD'), 1)
  for (const cash of [325, -325]) {
    const twdResult = rebalance(twd, cash)
    const usdResult = rebalance(usd, cash / 32.5)
    assert.ok(Math.abs(twdResult.targetTotal / 32.5 - usdResult.targetTotal) < 1e-8)
    twdResult.rows.forEach((row, index) => assert.ok(Math.abs(row.deltaShares - usdResult.rows[index].deltaShares) < 1e-8))
  }
  assert.throws(() => rateToBase(1, 'USD', null, 'TWD'), /匯率/)
  assert.throws(() => rateToBase(0, 'TWD', null, 'TWD'), /匯率/)
})
test('foreign exchange and complete withdrawal', () => {
  const result = rebalance([stock('AAA', 100, 2, 10, 30)], -600)
  assert.equal(result.currentTotal, 600)
  assert.equal(result.rows[0].deltaShares, -2)
  assert.equal(result.rows[0].actualWeight, 0)
})
test('zero target exits position; new portfolio can use deposits', () => {
  assert.equal(rebalance([stock('AAA', 0, 10, 100), stock('BBB', 100, 0, 50)], 0).rows[0].targetShares, 0)
  assert.equal(rebalance([stock('AAA', 100, 0, 100)], 350).rows[0].targetShares, 3.5)
})
test('invalid inputs are rejected', () => {
  for (const invalid of [[], [stock('AAA', 90, 0, 10)], [stock('AAA', 100, -1, 10)], [stock('AAA', 100, 1, 0)], [stock('AAA', 100, 1, 10, '')], [stock('2330', 50, 0, 10), stock('2330.TW', 50, 0, 10)]]) assert.throws(() => rebalance(invalid, 0))
  assert.throws(() => rebalance(rows, -1001))
  assert.throws(() => rebalance(rows, ''))
  assert.throws(() => rebalance(rows, 'abc'))
})
test('fractional shares match target weights and conserve cash', () => {
  for (let cashFlow = 0; cashFlow < 1000; cashFlow += 17) {
    const result = rebalance([stock('AAA', 37, 3, 137), stock('BBB', 63, 5, 61)], cashFlow)
    assert.ok(result.remainingCash >= 0)
    assert.ok(result.rows.every(row => row.targetShares >= 0 && Math.abs(row.actualWeight - row.weight) < 1e-8))
    assert.ok(Math.abs(result.buys - result.sells + result.remainingCash - cashFlow) < 1e-8)
  }
})
test('cash flow selector preserves saved withdrawals, decimals and blank drafts', () => {
  assert.deepEqual(splitCashFlow('-500.50'), { withdrawal: true, amount: '500.50' })
  assert.deepEqual(splitCashFlow('0'), { withdrawal: false, amount: '0' })
  for (const raw of ['-500.50', '0', '0.25', '-0', '', '-1e-4']) {
    const { amount, withdrawal } = splitCashFlow(raw)
    assert.equal(signedCashFlow(amount, withdrawal), raw)
  }
  assert.equal(signedCashFlow('', true), '')
  assert.equal(rebalance(rows, signedCashFlow('200', true)).targetTotal, 800)
  assert.equal(rebalance(rows, signedCashFlow('200', false)).targetTotal, 1200)
})
test('pie percentages use converted values and keep colors aligned with zero-weight holdings', () => {
  const result = rebalance([stock('AAA', 0, 3, 10, 30), stock('BBB', 40, 1, 100), stock('CCC', 60, 0, 50)], -200)
  const before = pieSlices(result.rows.map(row => row.currentValue))
  const after = pieSlices(result.rows.map(row => row.finalValue))
  assert.deepEqual(before.map(s => s.percent), [90, 10, 0])
  assert.deepEqual(after.map(s => s.percent), [0, 40, 60])
  assert.deepEqual(after.map(s => s.color), before.map(s => s.color))
  assert.match(before[0].path, /A50 50 0 1 1/)
  assert.match(after[1].path, /A50 50 0 0 1/)
})
test('pies distinguish an entire position from unavailable values and a full withdrawal', () => {
  for (const values of [[], [0, 0], [1, null], [-1, 3], [NaN], [Infinity]]) assert.deepEqual(pieSlices(values), [])
  const [one] = pieSlices([200])
  assert.equal(one.percent, 100)
  assert.equal(one.path, '')
  assert.deepEqual(pieSlices(rebalance(rows, -1000).rows.map(row => row.finalValue)), [])
})
