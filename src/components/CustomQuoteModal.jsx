import { useState } from 'react';
import { X, Sparkles, Plus } from 'lucide-react';
import { CATEGORIES, CATEGORY_HASHTAGS, generateSmartCaption, optimizeHashtags } from '../data/quotes';

export default function CustomQuoteModal({ isOpen, onClose, onAdd, brandSettings }) {
  const [text, setText] = useState('');
  const [author, setAuthor] = useState(brandSettings.defaultAuthor || '');
  const [category, setCategory] = useState('dil');
  const [caption, setCaption] = useState('');
  const [hashtags, setHashtags] = useState(CATEGORY_HASHTAGS.dil);

  if (!isOpen) return null;

  const handleCategoryChange = (nextCat) => {
    setCategory(nextCat);
    setHashtags(CATEGORY_HASHTAGS[nextCat] || CATEGORY_HASHTAGS.zindagi);
  };

  const handleAutoCaption = () => {
    if (!text.trim()) return;
    setCaption(generateSmartCaption(text.trim(), category));
    setHashtags(optimizeHashtags(hashtags, category));
  };

  const handleSubmit = (e) => {
    e.preventDefault();
    if (!text.trim()) return;
    const finalCaption = caption.trim() || generateSmartCaption(text.trim(), category);
    const finalTags = optimizeHashtags(hashtags, category);
    onAdd({
      id: `custom-${Date.now()}`,
      category,
      text: text.trim(),
      author: author.trim(),
      caption: finalCaption,
      hashtags: finalTags,
      templateId: brandSettings.lockedTemplateId,
      fontId: brandSettings.fontId,
      format: brandSettings.format,
      align: 'center',
      fontSizeScale: brandSettings.fontSizeScale,
      tint: 0,
      status: 'draft',
      createdAt: new Date().toISOString(),
      source: 'custom',
    });
    setText('');
    setCaption('');
    onClose();
  };

  return (
    <div className="modal-backdrop" role="dialog" aria-modal="true" aria-labelledby="custom-quote-title">
      <div className="modal-card">
        <div className="modal-header">
          <div>
            <p className="eyebrow">CUSTOM POST</p>
            <h2 id="custom-quote-title">Add Your Own Hindi Quote</h2>
          </div>
          <button type="button" className="icon-btn" onClick={onClose} aria-label="Close modal">
            <X size={18} />
          </button>
        </div>

        <form onSubmit={handleSubmit} className="modal-body">
          <label className="field">
            <span>Quote / Shayari (Hindi or Hinglish)</span>
            <textarea
              rows={4}
              required
              placeholder={'मैं अनजान नहीं हूँ उनके इरादों से,\nबस देख रहा हूँ कि उनका अपनापन\nकब तक ज़िंदा रहता है...'}
              value={text}
              onChange={(e) => setText(e.target.value)}
              className="hindi-input"
            />
          </label>

          <div className="field-row">
            <label className="field">
              <span>Mood / Category</span>
              <select value={category} onChange={(e) => handleCategoryChange(e.target.value)}>
                {CATEGORIES.filter((c) => c.id !== 'all').map((cat) => (
                  <option key={cat.id} value={cat.id}>
                    {cat.label} ({cat.hindi})
                  </option>
                ))}
              </select>
            </label>
            <label className="field">
              <span>Author / Signature (Optional)</span>
              <input
                type="text"
                placeholder="e.g. प्रेरणा रील्स"
                value={author}
                onChange={(e) => setAuthor(e.target.value)}
              />
            </label>
          </div>

          <div className="field">
            <div className="field-label-bar">
              <span>Instagram Caption</span>
              <button
                type="button"
                className="text-btn"
                onClick={handleAutoCaption}
                disabled={!text.trim()}
              >
                <Sparkles size={14} /> Auto-Write Caption
              </button>
            </div>
            <textarea
              rows={3}
              placeholder="Leave blank to auto-generate a ready-to-post Hindi caption..."
              value={caption}
              onChange={(e) => setCaption(e.target.value)}
              className="hindi-input"
            />
          </div>

          <label className="field">
            <span>Hashtags</span>
            <input
              type="text"
              value={hashtags}
              onChange={(e) => setHashtags(e.target.value)}
            />
          </label>

          <div className="modal-footer">
            <button type="button" className="btn btn-secondary" onClick={onClose}>
              Cancel
            </button>
            <button type="submit" className="btn btn-primary" disabled={!text.trim()}>
              <Plus size={16} /> Add to Today&apos;s Batch
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
