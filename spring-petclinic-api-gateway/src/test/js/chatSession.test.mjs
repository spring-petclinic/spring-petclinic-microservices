import assert from 'node:assert/strict';
import { test } from 'node:test';
import { jsonRequest } from '../../main/resources/static/scripts/api/client.js';
import { chatSessionId } from '../../main/resources/static/scripts/utils/chatSession.js';

function fakeStorage(entries = {}) {
    const values = new Map(Object.entries(entries));
    return {
        getItem: (key) => values.get(key) ?? null,
        setItem: (key, value) => values.set(key, value)
    };
}

test('the session id is created once per browser', () => {
    const storage = fakeStorage();
    const sessionId = chatSessionId(storage);

    assert.match(sessionId, /^[0-9a-f-]{36}$/);
    assert.equal(storage.getItem('petclinic.chat.sessionId'), sessionId);
    assert.equal(chatSessionId(storage), sessionId);
    assert.notEqual(chatSessionId(fakeStorage()), sessionId);
});

test('a saved session id is reused', () => {
    assert.equal(chatSessionId(fakeStorage({ 'petclinic.chat.sessionId': 'saved' })), 'saved');
});

test('the session id does not need a secure context', (t) => {
    t.mock.getter(globalThis, 'crypto', () => ({
        getRandomValues: (bytes) => bytes.fill(10)
    }));

    assert.equal(chatSessionId(fakeStorage()), '0a'.repeat(16));
});

test('jsonRequest adds the given headers', () => {
    assert.deepEqual(jsonRequest('POST', 'Hello', { 'X-Session-Id': 'abc' }).headers, {
        'Content-Type': 'application/json',
        'X-Session-Id': 'abc'
    });
    assert.deepEqual(jsonRequest('POST', 'Hello').headers, { 'Content-Type': 'application/json' });
});
