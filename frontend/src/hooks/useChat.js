import { useCallback, useEffect, useRef, useState } from 'react';
import { ApiError } from '../api/client.js';
import { sendChat } from '../api/assistant.js';

const MAX_QUESTION_LENGTH = 2000;

function createMessageId() {
  return `${Date.now()}-${Math.random().toString(36).slice(2, 8)}`;
}

export function useChat() {
  const [messages, setMessages] = useState([]);
  const [isLoading, setIsLoading] = useState(false);
  const [error, setError] = useState(null);
  const [lastRequest, setLastRequest] = useState(null);
  const abortRef = useRef(null);
  const requestIdRef = useRef(0);

  const abortActiveRequest = useCallback(() => {
    if (abortRef.current) {
      abortRef.current.abort();
      abortRef.current = null;
    }
  }, []);

  useEffect(() => () => abortActiveRequest(), [abortActiveRequest]);

  const sendMessage = useCallback(async ({ question, language, addUserMessage = true }) => {
    const trimmedQuestion = question.trim();

    if (!trimmedQuestion) {
      setError(new ApiError('Please enter a question before sending.', { status: 0 }));
      return false;
    }

    if (trimmedQuestion.length > MAX_QUESTION_LENGTH) {
      setError(new ApiError('Question must be 2000 characters or fewer.', {
        status: 0,
        fieldErrors: { question: 'Question must be 2000 characters or fewer.' },
      }));
      return false;
    }

    abortActiveRequest();

    const controller = new AbortController();
    abortRef.current = controller;
    const requestId = requestIdRef.current + 1;
    requestIdRef.current = requestId;

    setIsLoading(true);
    setError(null);
    setLastRequest({ question: trimmedQuestion, language });

    if (addUserMessage) {
      const userMessage = {
        id: createMessageId(),
        role: 'user',
        content: trimmedQuestion,
        createdAt: new Date().toISOString(),
      };

      setMessages((current) => [...current, userMessage]);
    }

    try {
      const data = await sendChat({ question: trimmedQuestion, language }, controller.signal);

      if (requestId !== requestIdRef.current) return false;

      const assistantMessage = {
        id: createMessageId(),
        role: 'assistant',
        content: data?.answer ?? '',
        language: data?.language ?? 'en',
        citations: Array.isArray(data?.citations) ? data.citations : [],
        needsClarification: Boolean(data?.needsClarification),
        needsEscalation: Boolean(data?.needsEscalation),
        retrievalInfo: data?.retrievalInfo ?? null,
        createdAt: new Date().toISOString(),
      };

      setMessages((current) => [...current, assistantMessage]);
      return true;
    } catch (requestError) {
      if (requestError?.name === 'AbortError') return false;
      if (requestId !== requestIdRef.current) return false;

      setError(requestError instanceof ApiError
        ? requestError
        : new ApiError('Unable to send your question. Please try again.', { status: 0 }));

      return false;
    } finally {
      if (requestId === requestIdRef.current) {
        abortRef.current = null;
        setIsLoading(false);
      }
    }
  }, [abortActiveRequest]);

  const retry = useCallback((overrideRequest) => {
    const request = overrideRequest ?? lastRequest;

    if (!request?.question) return false;

    return sendMessage({ ...request, addUserMessage: false });
  }, [sendMessage, lastRequest]);

  const clearError = useCallback(() => setError(null), []);

  return {
    messages,
    isLoading,
    error,
    lastRequest,
    sendMessage,
    retry,
    clearError,
  };
}