import { ArrowRight, Lock, RefreshCw, Download, ShieldCheck, Smartphone, Sparkles, Check } from 'lucide-react';
import { TEMPLATES } from '../data/templates';
import { CURATED_QUOTES } from '../data/quotes';
import { BRAND_LOGO_URL, APK_DOWNLOAD_URL } from '../version';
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
    ...CURATED_QUOTES.find((q) => q.id === 'scrapbook_floral' ? false : q.id === 'naz-02'),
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

const PILLARS = [
  {
    icon: Lock,
    num: '01',
    title: 'Fixed Grid Aesthetics',
    desc: 'Lock one signature paper artwork across every daily post so @prernareels looks unmistakably cohesive.',
  },
  {
    icon: RefreshCw,
    num: '02',
    title: 'Daily 4-Post Auto Plan',
    desc: 'Auto-scheduled across peak India slots with instant one-tap quote, caption, and hashtag regeneration.',
  },
  {
    icon: ShieldCheck,
    num: '03',
    title: 'Biometric App Lock',
    desc: 'Protect your drafts, accounts, and brand templates with native Android Fingerprint, Face Unlock, or PIN.',
  },
  {
    icon: Download,
    num: '04',
    title: 'Live OTA + HD Exports',
    desc: 'Export 1080px PNGs or full ZIP bundles and receive app updates automatically without reinstalling APKs.',
  },
];

export default function LandingView({ brandSettings, isAdminMode = false, onSecretLogoTap, onOpenStudio, onSelectTemplate }) {
  const brandTitle = isAdminMode ? 'PrernaReels' : brandSettings?.displayName || 'Creator Studio';
  const brandTag = isAdminMode ? 'Creator Studio · प्रेरणा रील्स' : 'Daily Quote & Reel Studio';
  const handleLabel = isAdminMode ? '@prernareels' : brandSettings?.handle || '@mystudio';

  return (
    <div className="v3-landing">
      <header className="v3-nav">
        <div className="v3-container v3-nav-inner">
          <div className="v3-brand" onClick={onSecretLogoTap} style={{ cursor: 'pointer' }}>
            {isAdminMode ? (
              <img src={BRAND_LOGO_URL} alt="PrernaReels Logo" className="v3-brand-logo" />
            ) : (
              <div
                className="v3-brand-logo"
                style={{
                  display: 'grid',
                  placeItems: 'center',
                  background: 'linear-gradient(135deg, #f3d26c, #dca236)',
                  color: '#1e1a17',
                  fontWeight: 800,
                  borderRadius: 12,
                }}
              >
                {(brandTitle || 'C').charAt(0).toUpperCase()}
              </div>
            )}
            <div>
              <span className="v3-brand-name">{brandTitle}</span>
              <span className="v3-brand-tag">{brandTag}</span>
            </div>
          </div>

          <nav className="v3-nav-links" aria-label="Main navigation">
            <a href="#designs">Templates</a>
            <a href="#features">Features</a>
            <a href={APK_DOWNLOAD_URL} className="v3-nav-apk hide-mobile">
              <Smartphone size={14} /> Android APK
            </a>
            <button type="button" className="v3-btn v3-btn-light v3-btn-sm" onClick={onOpenStudio}>
              Open Studio <ArrowRight size={14} />
            </button>
          </nav>
        </div>
      </header>

      <main>
        <section className="v3-hero">
          <div className="v3-hero-glow" aria-hidden="true" />
          <div className="v3-container v3-hero-grid">
            <div className="v3-hero-copy">
              <div className="v3-hero-brand-pill">
                <img src={BRAND_LOGO_URL} alt="" className="v3-pill-logo" />
                <span>Official Studio for {brandSettings.handle}</span>
              </div>

              <h1 className="v3-hero-title">
                Signature Hindi posts.
                <br />
                <em>Built to grow daily.</em>
              </h1>

              <p className="v3-hero-desc">
                Auto-create <strong>4 cohesive Hindi posts every day</strong> timed for India peak reach — with editable captions, smart regeneration, multi-page Instagram switching, and native <strong>Biometric App Lock</strong>.
              </p>

              <div className="v3-hero-actions">
                <button type="button" className="v3-btn v3-btn-gold v3-btn-lg" onClick={onOpenStudio}>
                  Launch Creator Studio <ArrowRight size={17} />
                </button>
                <a href={APK_DOWNLOAD_URL} className="v3-btn v3-btn-outline-light v3-btn-lg">
                  <Smartphone size={17} /> Get Native APK v7.0
                </a>
              </div>

              <div className="v3-hero-checks">
                <span><Check size={14} /> 5 fixed editorial designs</span>
                <span><Check size={14} /> Live in-app updates</span>
                <span><Check size={14} /> Fingerprint &amp; PIN lock</span>
              </div>
            </div>

            <div className="v3-fan-stage" aria-label="Live rendered quote cards">
              <div className="v3-fan-card v3-fan-left">
                <QuoteCanvas post={HERO_SAMPLES[1]} brandSettings={brandSettings} scale={0.42} />
              </div>
              <div className="v3-fan-card v3-fan-right">
                <QuoteCanvas post={HERO_SAMPLES[2]} brandSettings={brandSettings} scale={0.42} />
              </div>
              <div className="v3-fan-card v3-fan-center">
                <QuoteCanvas post={HERO_SAMPLES[0]} brandSettings={brandSettings} scale={0.48} />
                <div className="v3-fan-badge">
                  <Sparkles size={12} /> Locked Signature Feed
                </div>
              </div>
            </div>
          </div>
        </section>

        <section id="designs" className="v3-designs-section">
          <div className="v3-container">
            <div className="v3-section-head">
              <div>
                <p className="v3-eyebrow">FIVE SIGNATURE AESTHETICS</p>
                <h2>Curated paper textures.<br />Zero generic templates.</h2>
              </div>
              <p className="v3-section-sub">
                Pick one fixed visual language and lock it across your entire feed so every post matches <strong>{handleLabel}</strong>.
              </p>
            </div>

            <div className="v3-template-grid">
              {TEMPLATES.map((tpl) => {
                const sample =
                  CURATED_QUOTES.find((q) => q.suggestedTemplate === tpl.id) || CURATED_QUOTES[0];
                const isSelected = brandSettings.lockedTemplateId === tpl.id;
                return (
                  <button
                    key={tpl.id}
                    type="button"
                    className={`v3-tpl-card ${isSelected ? 'is-active' : ''}`}
                    onClick={() => onSelectTemplate(tpl.id)}
                  >
                    <div className="v3-tpl-art">
                      <QuoteCanvas
                        post={{ ...sample, templateId: tpl.id, fontId: tpl.defaultFont, format: '1:1' }}
                        brandSettings={brandSettings}
                        scale={0.34}
                      />
                      <span className="v3-tpl-chip">{tpl.tag}</span>
                    </div>
                    <div className="v3-tpl-info">
                      <div>
                        <h3>{tpl.name}</h3>
                        <span>{tpl.hindiName}</span>
                      </div>
                      <ArrowRight size={15} />
                    </div>
                  </button>
                );
              })}
            </div>
          </div>
        </section>

        <section id="features" className="v3-features-section">
          <div className="v3-container">
            <div className="v3-pillars-grid">
              {PILLARS.map(({ icon: Icon, num, title, desc }) => (
                <article key={num} className="v3-pillar">
                  <div className="v3-pillar-top">
                    <span>{num}</span>
                    <Icon size={20} strokeWidth={1.7} />
                  </div>
                  <h3>{title}</h3>
                  <p>{desc}</p>
                </article>
              ))}
            </div>

            <div className="v3-cta-panel">
              <div className="v3-cta-brand">
                {isAdminMode && <img src={BRAND_LOGO_URL} alt="PrernaReels Logo" className="v3-cta-logo" />}
                <div>
                  <p className="v3-eyebrow">{isAdminMode ? 'PRERNAREELS STUDIO' : 'CREATOR STUDIO'}</p>
                  <h2>Ready to run your pages like a pro?</h2>
                  <p>Open today&apos;s post plan, lock your style, and post consistently every single day.</p>
                </div>
              </div>
              <button type="button" className="v3-btn v3-btn-gold v3-btn-lg" onClick={onOpenStudio}>
                Open Studio Now <ArrowRight size={17} />
              </button>
            </div>
          </div>
        </section>
      </main>

      <footer className="v3-footer">
        <div className="v3-container v3-footer-inner">
          <div className="v3-footer-brand">
            {isAdminMode && <img src={BRAND_LOGO_URL} alt="" className="v3-pill-logo" />}
            <span><strong>{brandTitle}</strong> · {handleLabel}</span>
          </div>
          <span className="v3-footer-note">Live OTA Updates &amp; Biometric Lock</span>
        </div>
      </footer>
    </div>
  );
}
