const STORAGE_KEY = 'petclinic.chat.sessionId';

function newSessionId() {
    // randomUUID() only exists in secure contexts: not over plain HTTP on another host than localhost.
    if (typeof crypto.randomUUID === 'function') {
        return crypto.randomUUID();
    }
    return Array.from(crypto.getRandomValues(new Uint8Array(16)), (byte) => byte.toString(16).padStart(2, '0')).join('');
}

/**
 * Identifies the conversation of this browser, so that the chatbot does not mix it with the ones of other users.
 */
export function chatSessionId(storage = localStorage) {
    let sessionId = storage.getItem(STORAGE_KEY);
    if (!sessionId) {
        sessionId = newSessionId();
        storage.setItem(STORAGE_KEY, sessionId);
    }
    return sessionId;
}
