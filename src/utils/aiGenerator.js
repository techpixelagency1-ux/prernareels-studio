import { optimizeHashtags } from '../data/quotes';

export async function generateQuotesWithGemini({
  apiKey,
  count,
  category,
  existingTexts = [],
  language = 'hi',
  handle = '@mystudio',
}) {
  const cleanKey = (apiKey || '').trim();
  if (!cleanKey) {
    throw new Error('Please add your Gemini API key in Brand Settings first.');
  }

  const isEn = language === 'en';
  const includePrerna = String(handle || '').toLowerCase().includes('prernareels');
  const brandTag = `#${String(handle || 'mystudio').replace(/[^a-z0-9_]/gi, '').toLowerCase() || 'mystudio'}`;

  const categoryLabel =
    category === 'all'
      ? isEn
        ? 'mixed motivation, heartfelt feelings, peaceful silence, life wisdom, self-respect, and short poetry'
        : 'mixed Hindi motivation, dil ki baat, khamoshi, zindagi, aatmasamman, and Gulzar-style nazm'
      : isEn
        ? `English ${category}`
        : `Hindi ${category}`;

  const prompt = isEn
    ? `You are a poetic English Instagram content creator for ${handle}.
Generate exactly ${count} fresh, original, deeply touching, non-cliché English quote posts about: ${categoryLabel}.
Avoid repeating these lines: ${existingTexts.slice(0, 10).join(' | ') || 'none'}.

Return ONLY valid JSON array with ${count} objects, each containing:
- "text": 2 to 3 short poetic lines in crisp English separated by "\\n" (maximum 18-24 words total so it looks balanced on a square quote card).
- "category": one of ["motivation","dil","khamoshi","zindagi","aatmasamman","nazm"].
- "caption": engaging 2-3 line English Instagram caption ending with a gentle question or save/share CTA.
- "hashtags": 8 to 10 relevant lowercase hashtags including ${brandTag} and #dailyquotes.`
    : `You are a poetic Hindi Instagram content creator for ${handle}.
Generate exactly ${count} fresh, original, deeply touching, non-cliché Hindi quote posts about: ${categoryLabel}.
Avoid repeating these lines: ${existingTexts.slice(0, 10).join(' | ') || 'none'}.

Return ONLY valid JSON array with ${count} objects, each containing:
- "text": 2 to 3 short poetic lines in crisp Hindi Devanagari separated by "\\n" (maximum 18-24 words total so it looks balanced on a square quote card).
- "category": one of ["motivation","dil","khamoshi","zindagi","aatmasamman","nazm"].
- "caption": engaging 2-3 line Hindi Instagram caption ending with a gentle question or save/share CTA.
- "hashtags": 8 to 10 relevant lowercase hashtags including ${brandTag} and #shayari (correct spelling, never #sayari).`;

  const response = await fetch(
    `https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent?key=${encodeURIComponent(cleanKey)}`,
    {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        contents: [{ parts: [{ text: prompt }] }],
        generationConfig: {
          temperature: 0.9,
          responseMimeType: 'application/json',
        },
      }),
    }
  );

  if (!response.ok) {
    const errText = await response.text().catch(() => '');
    throw new Error(`Gemini API error (${response.status}): ${errText.slice(0, 160) || 'Check your API key.'}`);
  }

  const data = await response.json();
  const raw = data?.candidates?.[0]?.content?.parts?.[0]?.text || '[]';
  const parsed = JSON.parse(raw);
  if (!Array.isArray(parsed) || parsed.length === 0) {
    throw new Error('Could not parse quotes from Gemini response.');
  }

  return parsed.slice(0, count).map((item, idx) => ({
    id: `ai-${Date.now()}-${idx}`,
    category: item.category || (category === 'all' ? 'zindagi' : category),
    text: String(item.text || '').trim(),
    caption: String(item.caption || '').trim(),
    hashtags: optimizeHashtags(String(item.hashtags || ''), item.category || 'zindagi', includePrerna),
    source: 'ai',
  }));
}

export async function translateQuoteWithGemini({ apiKey, text, caption = '', targetLanguage = 'en' }) {
  const cleanKey = (apiKey || '').trim();
  if (!cleanKey) {
    throw new Error('Add your Gemini API key in Settings to auto-convert quotes between Hindi & English.');
  }

  const target = targetLanguage === 'en' ? 'natural, poetic English' : 'natural, poetic Hindi Devanagari';
  const prompt = `Translate and poetically adapt the following quote and caption into ${target}. Keep line breaks ("\\n") balanced for a quote card.
Return ONLY valid JSON: { "text": "...", "caption": "..." }

Quote:
${text}

Caption:
${caption}`;

  const response = await fetch(
    `https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent?key=${encodeURIComponent(cleanKey)}`,
    {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        contents: [{ parts: [{ text: prompt }] }],
        generationConfig: {
          temperature: 0.4,
          responseMimeType: 'application/json',
        },
      }),
    }
  );

  if (!response.ok) {
    throw new Error(`Translation failed (${response.status})`);
  }

  const data = await response.json();
  const raw = data?.candidates?.[0]?.content?.parts?.[0]?.text || '{}';
  const parsed = JSON.parse(raw);
  return {
    text: String(parsed.text || text).trim(),
    caption: String(parsed.caption || caption).trim(),
  };
}
