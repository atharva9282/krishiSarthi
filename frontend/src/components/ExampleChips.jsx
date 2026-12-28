const EXAMPLES = [
  'What is the recommended cropping pattern for maize?',
  'How do I check PM-KISAN eligibility?',
  'What should I do if rainfall is below normal?',
];

function ExampleChips({ onAsk }) {
  return (
    <div className="example-chips">
      {EXAMPLES.map((example) => (
        <button
          key={example}
          type="button"
          className="example-chip"
          onClick={() => onAsk(example)}
        >
          {example}
        </button>
      ))}
    </div>
  );
}

export default ExampleChips;