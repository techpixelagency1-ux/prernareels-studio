import { useEffect, useRef } from 'react';
import { renderQuoteCard } from '../utils/canvasRenderer';

export default function QuoteCanvas({
  post,
  brandSettings,
  scale = 0.52,
  className = '',
  alt = 'Quote card preview',
}) {
  const canvasRef = useRef(null);

  useEffect(() => {
    let active = true;
    const canvas = canvasRef.current;
    if (!canvas || !post) return;

    renderQuoteCard(canvas, post, brandSettings, { scale }).catch(() => {
      if (active) {
        // Silently ignore aborted renders
      }
    });

    return () => {
      active = false;
    };
  }, [
    post.id,
    post.text,
    post.author,
    post.topLabel,
    post.handle,
    post.templateId,
    post.fontId,
    post.format,
    post.align,
    post.fontSizeScale,
    post.tint,
    post.showHeader,
    post.showQuoteMark,
    post.showWatermark,
    post.showSignature,
    brandSettings.displayName,
    brandSettings.handle,
    brandSettings.lockedTemplateId,
    brandSettings.fontId,
    brandSettings.format,
    brandSettings.showHeader,
    brandSettings.showQuoteMark,
    brandSettings.showWatermark,
    brandSettings.showSignature,
    brandSettings.fontSizeScale,
    scale,
  ]);

  return (
    <canvas
      ref={canvasRef}
      className={`quote-canvas ${className}`}
      aria-label={alt}
    />
  );
}
