import { useLanguage } from '../context/useLanguage.js';

function LanguageSelect() {
  const { language, setLanguage } = useLanguage();

  return (
    <label className="language-select">
      <span className="language-select__label">Language</span>
      <select value={language} onChange={(event) => setLanguage(event.target.value)}>
        <option value="auto">Auto</option>
        <option value="en">English</option>
        <option value="hi">हिन्दी</option>
        <option value="mr">मराठी</option>
      </select>
    </label>
  );
}

export default LanguageSelect;