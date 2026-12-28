import { apiRequest } from './client.js';
import { mockChatResponse } from './mock.js';

export async function sendChat({ question, language }, signal) {
  if (import.meta.env.VITE_USE_MOCK === 'true') {
    if (signal?.aborted) throw new DOMException('Aborted', 'AbortError');
    return mockChatResponse({ question, language });
  }

  const payload = { question };

  if (language && language !== 'auto') {
    payload.language = language;
  }

  return apiRequest('/api/v1/assistant/chat', {
    method: 'POST',
    body: JSON.stringify(payload),
    signal,
  });
}