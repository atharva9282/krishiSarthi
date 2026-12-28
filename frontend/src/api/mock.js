const answers = {
  general: {
    en: 'Good question. For most kharif crops, choose a recommended seed variety, apply the recommended basal fertilizer, and monitor pest pressure weekly. Use the sources below for region-specific guidance.',
    hi: 'आपका प्रश्न सही है। अधिकांश खरीफ फसलों के लिए अनुशंसित बीज वैरायटी चुनें, आधार खाद का सही मात्रा में प्रयोग करें, और साप्ताहिक रूप से कीट हमले की निगरानी करें। क्षेत्र के अनुसार मार्गदर्शन के लिए नीचे दिए स्रोत देखें।',
    mr: 'तुमचे प्रश्न बरोबर आहे. बहुतांश खादी पीक पिकांसाठी सुशीलित बीज वैरायटी निवडा, आधार खाद योग्य प्रमाणात वापरा, आणि साप्ताहिकपणे कीटकण प्रभावाचा मोंडन करा. प्रदेशानुसार मार्गदर्शनासाठी खाली दिलेले स्रोत बघा.',
  },
  clarification: {
    en: 'To give you an accurate answer, could you share your district, the crop you are asking about, and the current stage of the crop?',
    hi: 'सही उत्तर देने के लिए क्या आप अपने जिले, उस फसल जिसके बारे में आप पूछ रहे हैं, और फसल के वर्तमान चरण की जानकारी दे सकते हैं?',
    mr: 'योग्य उत्तर देण्यासाठी काय तुम्ही तुमचा जिल्हा, ती पीक ज्यावर तुम्हाला काही विचारायची आहे आणि पिकाचा सध्याचा टप्पा याची माहिती देऊ शकता?',
  },
  escalation: {
    en: 'This situation needs local expert review. Please contact your local agriculture officer or Krishi Vigyan Kendra (KVK) promptly. Do not wait if there is an immediate risk.',
    hi: 'यह स्थिति स्थानीय विशेषज्ञ की समीक्षा की आवश्यकता रखती है। कृपया तुरंत स्थानीय कृषि अधिकारी या कृषि विज्ञान केंद्र (KVK) से संपर्क करें। यदि तत्काल जोखिम है तो प्रतीक्षा नहीं करें।',
    mr: 'ही स्थिती स्थानिक तज्ञांची समीक्षा आवश्यक करते. कृपया लवकर स्थानिक शेतकरी अधिकारी किंवा कृषी विज्ञान केंद्र (KVK) कडे संपर्क साधा. तात्काळ धोका असल्यास थांबा नाही.',
  },
  ungrounded: {
    en: 'I could not retrieve enough verified information to answer this reliably. Please contact your local agriculture officer or Krishi Vigyan Kendra (KVK) for guidance.',
    hi: 'मुझे इस पर पर्याप्त सत्यापित जानकारी प्राप्त नहीं हो सकी। कृपया स्थानीय कृषि अधिकारी या कृषि विज्ञान केंद्र (KVK) से मार्गदर्शन लें।',
    mr: 'मला यावर पुरेसे सत्यापित माहिती मिळाली नाही. कृपया स्थानिक शेतकरी अधिकारी किंवा कृषी विज्ञान केंद्र (KVK) पासून मार्गदर्शन घ्या.',
  },
};

export const mockDocuments = [
  {
    documentId: 'doc-icar-kharif-001',
    title: 'Kharif Crop Production Guidelines',
    sourceName: 'ICAR',
    officialSourceUrl: 'https://www.icar.org.in/',
    category: 'Crop production',
    language: 'en',
    publicationDate: '2025-06-01',
    lastVerifiedDate: '2026-01-15',
    documentVersion: '1.0',
    active: true,
    chunkCount: 42,
    contentChecksum: 'mock-icar-kharif-001',
    indexedAt: '2026-01-20T00:00:00.000Z',
  },
  {
    documentId: 'doc-imd-rainfall-001',
    title: 'Seasonal Rainfall Outlook',
    sourceName: 'IMD',
    officialSourceUrl: 'https://mausam.imd.gov.in/',
    category: 'Weather',
    language: 'en',
    publicationDate: '2025-12-01',
    lastVerifiedDate: '2026-02-01',
    documentVersion: '1.2',
    active: true,
    chunkCount: 18,
    contentChecksum: 'mock-imd-rainfall-001',
    indexedAt: '2026-02-05T00:00:00.000Z',
  },
];

const citations = [
  {
    documentId: 'doc-icar-kharif-001',
    documentTitle: 'Kharif Crop Production Guidelines',
    sourceName: 'ICAR',
    sourceUrl: 'https://www.icar.org.in/',
    pageNumber: 12,
    section: 'Crop management and input use',
    lastVerifiedDate: '2026-01-15',
  },
  {
    documentId: 'doc-imd-rainfall-001',
    documentTitle: 'Seasonal Rainfall Outlook',
    sourceName: 'IMD',
    sourceUrl: 'https://mausam.imd.gov.in/',
    pageNumber: 4,
    section: 'Monsoon outlook',
    lastVerifiedDate: '2026-02-01',
  },
];

function pick(language, key) {
  const normalizedLanguage = language === 'hi' || language === 'mr' ? language : 'en';
  return answers[key][normalizedLanguage] ?? answers[key].en;
}

function detectLanguage(question) {
  return /[\u0900-\u097F]/.test(question) ? 'hi' : 'en';
}

export function mockChatResponse({ question, language }) {
  const resolvedLanguage = language && language !== 'auto' ? language : detectLanguage(question);
  const normalizedQuestion = question.toLowerCase();

  const isEscalation = /escalat|officer|kvk|urgent|danger/i.test(normalizedQuestion);
  const isClarification = /clarif|which state|more details|could you|share your/i.test(normalizedQuestion);
  const isUngrounded = /no source|ungrounded|not sure|insufficient/i.test(normalizedQuestion);

  let answerKey = 'general';
  let grounded = true;
  let status = 'ok';

  if (isEscalation) {
    answerKey = 'escalation';
  } else if (isUngrounded) {
    answerKey = 'ungrounded';
    grounded = false;
    status = 'low-confidence';
  } else if (isClarification) {
    answerKey = 'clarification';
  }

  return {
    answer: pick(resolvedLanguage, answerKey),
    language: resolvedLanguage,
    citations: grounded ? citations : [],
    needsClarification: answerKey === 'clarification',
    needsEscalation: answerKey === 'escalation',
    retrievalInfo: {
      retrievedChunkCount: grounded ? 3 : 1,
      filteredOutCount: grounded ? 1 : 4,
      topSimilarityScore: grounded ? 0.82 : 0.41,
      similarityThreshold: 0.75,
      grounded,
      status,
    },
  };
}