import { useEffect, useRef } from 'react';
import ExampleChips from './ExampleChips.jsx';
import MessageBubble from './MessageBubble.jsx';

function ChatWindow({ messages, isLoading, error, onRetry, onClearError, onAsk }) {
  const scrollRef = useRef(null);

  useEffect(() => {
    const element = scrollRef.current;

    if (element) {
      element.scrollTop = element.scrollHeight;
    }
  }, [messages, isLoading]);

  const showExamples = messages.length === 0 && !isLoading;

  return (
    <section className="chat-window" aria-label="Conversation">
      <div
        className="chat-window__scroll"
        ref={scrollRef}
        role="log"
        aria-live="polite"
        aria-relevant="additions text"
      >
        {showExamples ? (
          <div className="chat-empty">
            <h2>How can I help you today?</h2>
            <p>Ask a question about crops, weather, schemes, or farm management. You can also choose a suggested question.</p>
            <ExampleChips onAsk={onAsk} />
          </div>
        ) : (
          <div className="message-list">
            {messages.map((message) => (
              <MessageBubble key={message.id} message={message} />
            ))}
            {isLoading ? (
              <MessageBubble
                message={{
                  id: 'typing-indicator',
                  role: 'assistant',
                  content: 'Assistant is thinking…',
                  language: 'en',
                  isTyping: true,
                }}
              />
            ) : null}
          </div>
        )}
      </div>

      {error ? (
        <div className="banner banner--error" role="alert">
          <p className="banner__text">{error.message}</p>
          <div className="banner__actions">
            <button className="button button--primary button--small" type="button" onClick={onRetry}>
              Try again
            </button>
            <button className="button button--ghost button--small" type="button" onClick={onClearError}>
              Dismiss
            </button>
          </div>
        </div>
      ) : null}
    </section>
  );
}

export default ChatWindow;