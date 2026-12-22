import assert from 'node:assert/strict';
import { afterEach, test } from 'node:test';
import { formatDate, toDateInputValue } from '../../main/resources/static/scripts/utils/dates.js';

const originalTimeZone = process.env.TZ;
afterEach(() => {
    if (originalTimeZone === undefined) {
        delete process.env.TZ;
    } else {
        process.env.TZ = originalTimeZone;
    }
});

for (const timeZone of ['America/Los_Angeles', 'UTC', 'Asia/Shanghai']) {
    test(`calendar dates keep their day in ${timeZone}`, () => {
        process.env.TZ = timeZone;
        for (const [date, label] of [
            ['2024-01-01', '2024 Jan 01'],
            ['2024-02-29', '2024 Feb 29'],
            ['2024-03-01', '2024 Mar 01']
        ]) {
            assert.equal(formatDate(date), label);
            assert.equal(toDateInputValue(date), date);
        }
    });
}

test('timestamps and Date objects use the local day', () => {
    process.env.TZ = 'America/Los_Angeles';
    const timestamp = '2024-03-01T00:00:00.000Z';
    for (const value of [timestamp, new Date(timestamp)]) {
        assert.equal(formatDate(value), '2024 Feb 29');
        assert.equal(toDateInputValue(value), '2024-02-29');
    }
});
