import { useMemo } from 'react';
import { LanguageContext } from './languageContext.js';
import { useLocalStorage } from '../hooks/useLocalStorage.js';

const LANGUAGES = ['auto', 'en', 'hi', 'mr'];

export function LanguageProvider({ children }) {
  const [storedLanguage, setStoredLanguage] = useLocalStorage('krishisarthi-language', 'auto');
  const language = LANGUAGES.includes(storedLanguage) ? storedLanguage : 'auto';

  const value = useMemo(
    () => ({ language, setLanguage: setStoredLanguage }),
    [language, setStoredLanguage],
  );

  return <LanguageContext.Provider value={value}>{children}</LanguageContext.Provider>;
}