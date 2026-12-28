import { useCallback } from 'react';
import { useLanguage } from '../context/useLanguage.js';
import { useChat } from '../hooks/useChat.js';
import ChatWindow from '../components/ChatWindow.jsx';
import Composer from '../components/Composer.jsx';
import LanguageSelect from '../components/LanguageSelect.jsx';

function ChatPage() {
  const { language } = useLanguage();
  const {
    messages,
    isLoading,
    error,
    lastRequest,
    sendMessage,
    retry,
    clearError,
  } = useChat();

  const handleSend = useCallback(
    async (question) => sendMessage({ question, language }),
    [sendMessage, language],
  );

  const handleRetry = useCallback(() => {
    if (lastRequest) retry({ question: lastRequest.question, language });
  }, [lastRequest, language, retry]);

  return (
    <div className="chat-page">
      <header className="chat-page__header">
        <div>
          <p className="eyebrow">Multilingual farmer assistance</p>
          <h1>Ask about crops, weather, schemes, and more</h1>
          <p className="chat-page__subtitle">Get grounded guidance from official agricultural knowledge.</p>
        </div>
        <LanguageSelect />
      </header>

      <ChatWindow
        messages={messages}
        isLoading={isLoading}
        error={error}
        onRetry={handleRetry}
        onClearError={clearError}
        onAsk={handleSend}
      />

      <Composer onSend={handleSend} disabled={isLoading} />
    </div>
  );
}

export default ChatPage;