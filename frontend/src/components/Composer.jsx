import { useRef, useState } from 'react';

const MAX_QUESTION_LENGTH = 2000;

function Composer({ onSend, disabled }) {
  const [draft, setDraft] = useState('');
  const [localError, setLocalError] = useState('');
  const textareaRef = useRef(null);

  const handleSubmit = async () => {
    if (disabled) return;

    const trimmedDraft = draft.trim();

    if (!trimmedDraft) {
      setLocalError('Please enter a question before sending.');
      textareaRef.current?.focus();
      return;
    }

    if (trimmedDraft.length > MAX_QUESTION_LENGTH) {
      setLocalError(`Question must be ${MAX_QUESTION_LENGTH} characters or fewer.`);
      return;
    }

    setLocalError('');

    try {
      const sent = await onSend(trimmedDraft);
      if (sent) setDraft('');
    } catch {
      setLocalError('Unable to send your question. Please try again.');
    }
  };

  const handleKeyDown = (event) => {
    if (event.key === 'Enter' && !event.shiftKey && !event.nativeEvent.isComposing) {
      event.preventDefault();
      handleSubmit();
    }
  };

  return (
    <form
      className="composer"
      onSubmit={(event) => {
        event.preventDefault();
        handleSubmit();
      }}
    >
      <div className="composer__field">
        <label className="visually-hidden" htmlFor="chat-input">Your question</label>
        <textarea
          id="chat-input"
          ref={textareaRef}
          value={draft}
          onChange={(event) => {
            setDraft(event.target.value);
            setLocalError('');
          }}
          onKeyDown={handleKeyDown}
          placeholder="Ask about crops, weather, schemes, or farm management..."
          rows={2}
          disabled={disabled}
        />
      </div>

      <div className="composer__footer">
        <span className={`composer__counter ${draft.length > MAX_QUESTION_LENGTH ? 'composer__counter--error' : ''}`}>
          {draft.length}/{MAX_QUESTION_LENGTH}
        </span>
        {localError ? <span className="composer__error" role="alert">{localError}</span> : null}
        <button className="button button--primary" type="submit" disabled={disabled}>
          {disabled ? 'Sending…' : 'Send'}
        </button>
      </div>
    </form>
  );
}

export default Composer;