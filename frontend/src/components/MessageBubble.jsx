import CitationList from './CitationList.jsx';
import EscalationBanner from './EscalationBanner.jsx';
import StatusBadge from './StatusBadge.jsx';

function MessageBubble({ message }) {
  if (message.role === 'user') {
    return (
      <article className="message message--user">
        <div className="message-bubble">
          <p className="message__text">{message.content}</p>
        </div>
      </article>
    );
  }

  return (
    <article className="message message--assistant">
      <div className="message-bubble">
        <div className="message__meta">
          <span>KrishiSaarthi</span>
          {message.language ? <span className="message__lang">{message.language}</span> : null}
        </div>

        {message.isTyping ? (
          <p className="message__text">{message.content}</p>
        ) : (
          <>
            <div className="message__answer" lang={message.language || 'en'}>
              {message.content}
            </div>

            {message.needsClarification ? (
              <div className="clarification-note" role="note">
                <strong>Clarification needed:</strong> The assistant may need more details to give a reliable answer.
              </div>
            ) : null}

            {message.needsEscalation ? <EscalationBanner /> : null}

            <StatusBadge grounded={message.retrievalInfo?.grounded} />
            <CitationList citations={message.citations} />
          </>
        )}
      </div>
    </article>
  );
}

export default MessageBubble;