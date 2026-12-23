import { ArrowRight, Lock, Layers, Download, Edit3, Sparkles, Check } from 'lucide-react';
import { TEMPLATES } from '../data/templates';
import { CURATED_QUOTES } from '../data/quotes';
import QuoteCanvas from './QuoteCanvas';

const HERO_SAMPLES = [
  {
    ...CURATED_QUOTES.find((q) => q.id === 'dil-01'),
    templateId: 'torn_blush',
    fontId: 'tiro',
    format: '1:1',
    align: 'center',
  },
  {
    ...CURATED_QUOTES.find((q) => q.id === 'naz-02'),
    templateId: 'scrapbook_floral',
    fontId: 'noto',
    format: '1:1',
    align: 'center',
  },
  {
    ...CURATED_QUOTES.find((q) => q.id === 'mot-01'),
    templateId: 'moody_twilight',
    fontId: 'noto',
    format: '1:1',
    align: 'center',
  },
];

const WORKFLOW_STEPS = [
  {
    icon: Lock,
    step: '01',
    title: 'Lock One Signature Design',
    desc: 'Pick a fixed paper aesthetic for @prernareels so every post looks instantly recognizable across your 3-column Instagram grid.',
  },
  {
    icon: Layers,
    step: '02',
    title: 'Generate 1 to 10 Posts Daily',
    desc: 'Choose how many fresh Hindi quotes you need today. Each post arrives with a matched Hindi caption and properly spelled hashtags.',
  },
  {
    icon: Edit3,
    step: '03',
    title: 'Edit Quote, Caption & Fonts',
    desc: 'Tweak any line, adjust font size or alignment, fix hashtags in one click, or paste your own custom quote with live preview.',
  },
  {
    icon: Download,
    step: '04',
    title: 'Export HD PNGs + Captions ZIP',
    desc: 'Download crisp 1080×1080 posts, 4:5 portraits, or 9:16 reel covers individually — or bundle the whole day in one ZIP.',
  },
];

export default function LandingView({ brandSettings, onOpenStudio, onSelectTemplate }) {
  return (
    <div className="landing-page">
      <header className="site-header">
        <div className="container nav-inner">
          <div className="brand-mark">
            <span className="brand-monogram" aria-hidden="true">प्र</span>
            <div>
              <span className="brand-title">PrernaReels Studio</span>
              <span className="brand-sub">{brandSettings.handle} • प्रेरणा रील्स</span>
            </div>
          </div>

          <nav className="nav-links" aria-label="Main navigation">
            <a href="#templates">Signature Designs</a>
            <a href="#workflow">Daily Workflow</a>
            <button type="button" className="btn btn-primary btn-sm" onClick={onOpenStudio}>
              Open Studio <ArrowRight size={15} />
            </button>
          </nav>
        </div>
      </header>

      <main>
        <section className="hero-section">
          <div className="container hero-grid">
            <div className="hero-copy">
              <p className="eyebrow">DAILY HINDI CONTENT STUDIO</p>
              <h1 className="hero-title">
                One fixed aesthetic.
                <br />
                <em>Ten daily posts, ready in minutes.</em>
              </h1>
              <p className="hero-desc">
                Built specifically for <strong>@prernareels (प्रेरणा रील्स)</strong> — generate 1, 2, 5, or 10 fresh Hindi shayari, motivation, and nazm cards every day with matching editable captions, clean hashtags, and gallery-grade handmade paper designs.
              </p>

              <div className="hero-actions">
                <button type="button" className="btn btn-primary btn-lg" onClick={onOpenStudio}>
                  Start Creating Daily Posts <ArrowRight size={18} />
                </button>
                <a href="#templates" className="btn btn-secondary btn-lg">
                  Explore 5 Fixed Styles
                </a>
              </div>

              <ul className="hero-proof">
                <li><Check size={15} /> 52+ fresh Hindi quotes &amp; captions built in</li>
                <li><Check size={15} /> Crisp Devanagari 1080px PNG &amp; ZIP export</li>
                <li><Check size={15} /> Live 3-column Instagram grid preview</li>
              </ul>
            </div>

            <div className="hero-showcase" aria-label="Live rendered quote card samples">
              <div className="showcase-card card-back-left">
                <QuoteCanvas post={HERO_SAMPLES[1]} brandSettings={brandSettings} scale={0.42} />
              </div>
              <div className="showcase-card card-back-right">
                <QuoteCanvas post={HERO_SAMPLES[2]} brandSettings={brandSettings} scale={0.42} />
              </div>
              <div className="showcase-card card-front">
                <QuoteCanvas post={HERO_SAMPLES[0]} brandSettings={brandSettings} scale={0.48} />
                <div className="showcase-caption-tag">
                  <Sparkles size={13} /> Locked Signature: Torn Cotton Blush
                </div>
              </div>
            </div>
          </div>
        </section>

        <section id="templates" className="section templates-section">
          <div className="container">
            <div className="section-head">
              <div>
                <p className="eyebrow">FIXED BRAND SYSTEM</p>
                <h2>Five signature paper aesthetics</h2>
              </div>
              <p className="section-note">
                Choose one style and lock it across your entire feed so followers instantly recognize <strong>प्रेरणा रील्स</strong> while scrolling.
              </p>
            </div>

            <div className="template-gallery">
              {TEMPLATES.map((tpl) => {
                const sampleQuote =
                  CURATED_QUOTES.find((q) => q.suggestedTemplate === tpl.id) || CURATED_QUOTES[0];
                const isActive = brandSettings.lockedTemplateId === tpl.id;
                return (
                  <button
                    key={tpl.id}
                    type="button"
                    className={`template-showcase-item ${isActive ? 'is-selected' : ''}`}
                    onClick={() => onSelectTemplate(tpl.id)}
                  >
                    <div className="template-canvas-wrap">
                      <QuoteCanvas
                        post={{
                          ...sampleQuote,
                          templateId: tpl.id,
                          fontId: tpl.defaultFont,
                          format: '1:1',
                          align: 'center',
                        }}
                        brandSettings={brandSettings}
                        scale={0.34}
                      />
                      <span className="template-tag">{tpl.tag}</span>
                    </div>
                    <div className="template-meta">
                      <div>
                        <h3>{tpl.name}</h3>
                        <p className="template-hindi">{tpl.hindiName}</p>
                      </div>
                      <span className="use-style-link">
                        Use <ArrowRight size={13} />
                      </span>
                    </div>
                    <p className="template-desc">{tpl.description}</p>
                  </button>
                );
              })}
            </div>
          </div>
        </section>

        <section id="workflow" className="section workflow-section">
          <div className="container">
            <div className="section-head">
              <div>
                <p className="eyebrow">BUILT FOR CONSISTENCY</p>
                <h2>How your daily batch works</h2>
              </div>
              <p className="section-note">
                Zero accounts, zero watermarks from third-party apps, zero messy formatting. Everything saves right in your browser.
              </p>
            </div>

            <div className="workflow-grid">
              {WORKFLOW_STEPS.map(({ icon: Icon, step, title, desc }) => (
                <article key={step} className="workflow-item">
                  <div className="workflow-top">
                    <span className="workflow-num">{step}</span>
                    <Icon size={20} strokeWidth={1.6} />
                  </div>
                  <h3>{title}</h3>
                  <p>{desc}</p>
                </article>
              ))}
            </div>

            <div className="cta-band">
              <div>
                <p className="eyebrow">READY TO GROW @PRERNAREELS</p>
                <h2>Generate today&apos;s batch in one click</h2>
                <p>Pick 1, 2, 5, or 10 posts, edit captions right inside the studio, and download ready-to-post PNGs.</p>
              </div>
              <button type="button" className="btn btn-primary btn-lg" onClick={onOpenStudio}>
                Open Post Studio <ArrowRight size={18} />
              </button>
            </div>
          </div>
        </section>
      </main>

      <footer className="site-footer">
        <div className="container footer-inner">
          <p>
            <strong>PrernaReels Studio</strong> — Designed for {brandSettings.handle} ({brandSettings.displayName})
          </p>
          <p className="footer-muted">Ready for GitHub &amp; one-click Vercel deployment</p>
        </div>
      </footer>
    </div>
  );
}
