import { TEMPLATE_MAP, FONT_MAP, FORMAT_MAP } from '../data/templates';

const imageCache = new Map();

export function loadTemplateImage(src) {
  if (imageCache.has(src)) {
    return imageCache.get(src);
  }
  const promise = new Promise((resolve, reject) => {
    const img = new Image();
    img.crossOrigin = 'anonymous';
    img.onload = () => resolve(img);
    img.onerror = (err) => {
      imageCache.delete(src);
      reject(err);
    };
    img.src = src;
  });
  imageCache.set(src, promise);
  return promise;
}

export async function ensureFontsLoaded() {
  if (!document.fonts) return;
  try {
    await Promise.allSettled([
      document.fonts.load('400 48px "Tiro Devanagari Hindi"'),
      document.fonts.load('600 48px "Noto Serif Devanagari"'),
      document.fonts.load('400 48px "Kalam"'),
      document.fonts.load('500 48px "Hind"'),
      document.fonts.load('500 24px "DM Sans"'),
    ]);
    await document.fonts.ready;
  } catch {
    // Fallback silently to system Devanagari fonts if offline
  }
}

function wrapTextLines(ctx, text, maxWidth) {
  const paragraphs = String(text || '').replace(/\r/g, '').split('\n');
  const allLines = [];

  for (const para of paragraphs) {
    const trimmed = para.trim();
    if (!trimmed) {
      allLines.push('');
      continue;
    }
    const words = trimmed.split(/\s+/);
    let currentLine = '';

    for (const word of words) {
      const candidate = currentLine ? `${currentLine} ${word}` : word;
      if (ctx.measureText(candidate).width <= maxWidth || !currentLine) {
        currentLine = candidate;
      } else {
        allLines.push(currentLine);
        currentLine = word;
      }
    }
    if (currentLine) {
      allLines.push(currentLine);
    }
  }

  return allLines;
}

function drawInstagramIcon(ctx, x, y, size, color) {
  ctx.save();
  ctx.translate(x, y);
  const r = size * 0.28;
  ctx.strokeStyle = color;
  ctx.lineWidth = Math.max(1.6, size * 0.095);
  ctx.beginPath();
  ctx.moveTo(r, 0);
  ctx.lineTo(size - r, 0);
  ctx.quadraticCurveTo(size, 0, size, r);
  ctx.lineTo(size, size - r);
  ctx.quadraticCurveTo(size, size, size - r, size);
  ctx.lineTo(r, size);
  ctx.quadraticCurveTo(0, size, 0, size - r);
  ctx.lineTo(0, r);
  ctx.quadraticCurveTo(0, 0, r, 0);
  ctx.closePath();
  ctx.stroke();

  // Inner circle lens
  ctx.beginPath();
  ctx.arc(size / 2, size / 2, size * 0.22, 0, Math.PI * 2);
  ctx.stroke();

  // Top-right flash dot
  ctx.fillStyle = color;
  ctx.beginPath();
  ctx.arc(size * 0.76, size * 0.24, Math.max(1.2, size * 0.07), 0, Math.PI * 2);
  ctx.fill();
  ctx.restore();
}

function drawQuoteOrnament(ctx, cx, y, size, color) {
  ctx.save();
  ctx.fillStyle = color;
  ctx.font = `700 ${Math.round(size)}px "Cormorant Garamond", Georgia, serif`;
  ctx.textAlign = 'center';
  ctx.textBaseline = 'middle';
  ctx.fillText('“', cx, y);
  ctx.restore();
}

export async function renderQuoteCard(canvas, post, brandSettings, options = {}) {
  const format = FORMAT_MAP[post.format || brandSettings.format || '1:1'] || FORMAT_MAP['1:1'];
  const template = TEMPLATE_MAP[post.templateId || brandSettings.lockedTemplateId || 'torn_blush'] || TEMPLATE_MAP.torn_blush;
  const fontDef = FONT_MAP[post.fontId || brandSettings.fontId || template.defaultFont] || FONT_MAP.tiro;

  const scale = options.scale || 1;
  const width = Math.round(format.width * scale);
  const height = Math.round(format.height * scale);

  canvas.width = width;
  canvas.height = height;

  const ctx = canvas.getContext('2d');
  if (!ctx) return;

  await ensureFontsLoaded();

  let img = null;
  try {
    img = await loadTemplateImage(template.image);
  } catch {
    img = null;
  }

  // 1. Base Background Fill
  const bgGrad = ctx.createLinearGradient(0, 0, width, height);
  bgGrad.addColorStop(0, template.outerColor);
  bgGrad.addColorStop(1, template.outerAccent);
  ctx.fillStyle = bgGrad;
  ctx.fillRect(0, 0, width, height);

  // Determine inner square card box so 1:1 artworks stay crisp and un-cropped on 4:5 and 9:16
  let cardSize = width;
  let cardX = 0;
  let cardY = 0;

  if (height > width) {
    // Draw subtle scaled ambient bleed behind the card
    if (img) {
      ctx.save();
      ctx.globalAlpha = 0.28;
      const coverScale = Math.max(width / img.width, height / img.height);
      const cw = img.width * coverScale;
      const ch = img.height * coverScale;
      ctx.filter = `blur(${Math.round(28 * scale)}px)`;
      ctx.drawImage(img, (width - cw) / 2, (height - ch) / 2, cw, ch);
      ctx.restore();
    }

    cardSize = width;
    cardX = 0;
    cardY = Math.round((height - cardSize) / 2);

    // For very tall 9:16 reel covers, shift slightly higher so text feels centered in Instagram safe zone
    if (format.id === '9:16') {
      cardY = Math.round((height - cardSize) * 0.44);
    }

    // Soft diffused shadow around square card inset
    ctx.save();
    ctx.shadowColor = template.isDark ? 'rgba(0,0,0,0.5)' : 'rgba(40,28,20,0.20)';
    ctx.shadowBlur = 44 * scale;
    ctx.shadowOffsetY = 10 * scale;
    ctx.fillStyle = template.outerColor;
    ctx.fillRect(cardX, cardY, cardSize, cardSize);
    ctx.restore();
  }

  // 2. Draw Template Artwork
  if (img) {
    ctx.drawImage(img, cardX, cardY, cardSize, cardSize);
  }

  // 3. Optional subtle user tint/contrast overlay inside card
  const tintStrength = typeof post.tint === 'number' ? post.tint : 0;
  if (template.overlayTint) {
    ctx.fillStyle = template.overlayTint;
    ctx.fillRect(cardX, cardY, cardSize, cardSize);
  }
  if (tintStrength !== 0) {
    ctx.fillStyle =
      tintStrength > 0
        ? `rgba(255, 250, 242, ${Math.min(0.45, Math.abs(tintStrength))})`
        : `rgba(18, 14, 12, ${Math.min(0.45, Math.abs(tintStrength))})`;
    ctx.fillRect(cardX, cardY, cardSize, cardSize);
  }

  // 4. Outer subtle frame hairline for taller formats
  if (height > width) {
    ctx.save();
    ctx.strokeStyle = template.borderColor;
    ctx.lineWidth = Math.max(1.5, 2 * scale);
    ctx.strokeRect(
      Math.round(44 * scale),
      Math.round(44 * scale),
      width - Math.round(88 * scale),
      height - Math.round(88 * scale)
    );
    ctx.restore();
  }

  // 5. Typography Inside Safe Zone (with natural rotation for angled torn paper!)
  const box = template.safeBox;
  const boxX = cardX + box.x * cardSize;
  const boxY = cardY + box.y * cardSize;
  const boxW = box.w * cardSize;
  const boxH = box.h * cardSize;
  const boxCenterX = boxX + boxW / 2;
  const boxCenterY = boxY + boxH / 2;

  const showHeader = post.showHeader ?? brandSettings.showHeader ?? true;
  const showQuoteMark = post.showQuoteMark ?? brandSettings.showQuoteMark ?? true;
  const showWatermark = post.showWatermark ?? brandSettings.showWatermark ?? true;
  const showSignature = post.showSignature ?? brandSettings.showSignature ?? true;
  const topLabel = (post.topLabel ?? brandSettings.displayName ?? 'My Studio').trim();
  const handle = (post.handle ?? brandSettings.handle ?? '@mystudio').trim();
  const author = (post.author ?? '').trim();
  const signatureText = author || topLabel;
  const align = post.align || 'center';
  const sizeScale = post.fontSizeScale ?? brandSettings.fontSizeScale ?? 1;

  ctx.save();
  ctx.translate(boxCenterX, boxCenterY);
  if (template.rotationDeg) {
    ctx.rotate((template.rotationDeg * Math.PI) / 180);
  }

  const innerW = boxW * 0.92;
  const innerH = boxH * 0.92;
  const textX = align === 'left' ? -innerW / 2 : align === 'right' ? innerW / 2 : 0;

  // Dynamic font auto-fitting inside safe box
  const baseFontPx = (template.id === 'moody_twilight' || template.id === 'minimal_ivory' ? 58 : 52) * scale * sizeScale;
  let fontSize = Math.round(baseFontPx);
  let lines = [];
  let lineHeight = 0;

  const quoteReserve = showQuoteMark ? 58 * scale : 0;
  const authorReserve = author ? 56 * scale : 0;
  const headerReserve = showHeader && topLabel ? 42 * scale : 0;
  const maxTextHeight = Math.max(120 * scale, innerH - quoteReserve - authorReserve - headerReserve);

  while (fontSize >= 24 * scale) {
    ctx.font = `${fontDef.weight} ${fontSize}px ${fontDef.family}`;
    lines = wrapTextLines(ctx, post.text || '', innerW);
    lineHeight = fontSize * fontDef.lineHeightFactor;
    const totalH = lines.length * lineHeight;
    if (totalH <= maxTextHeight) break;
    fontSize -= Math.max(2, Math.round(2 * scale));
  }

  const textBlockH = lines.length * lineHeight;
  const totalStackH = textBlockH + (showQuoteMark ? 44 * scale : 0) + (author ? 50 * scale : 0);
  let cursorY = -totalStackH / 2;

  // Optional Subtle Quote Mark Ornament
  if (showQuoteMark) {
    drawQuoteOrnament(
      ctx,
      align === 'left' ? -innerW / 2 + 24 * scale : align === 'right' ? innerW / 2 - 24 * scale : 0,
      cursorY + 12 * scale,
      78 * scale,
      template.quoteMarkColor
    );
    cursorY += 44 * scale;
  }

  // Main Quote Text
  ctx.fillStyle = template.textColor;
  ctx.font = `${fontDef.weight} ${fontSize}px ${fontDef.family}`;
  ctx.textAlign = align;
  ctx.textBaseline = 'middle';

  // Subtle shadow for crisp legibility on dark card
  if (template.isDark) {
    ctx.shadowColor = 'rgba(0,0,0,0.45)';
    ctx.shadowBlur = 12 * scale;
  } else {
    ctx.shadowColor = 'transparent';
    ctx.shadowBlur = 0;
  }

  lines.forEach((line, idx) => {
    ctx.fillText(line, textX, cursorY + idx * lineHeight + lineHeight / 2);
  });

  cursorY += textBlockH;

  // Cursive Pen Signature (Page Name or Author) with toggle
  if (showSignature && signatureText) {
    ctx.shadowBlur = 0;
    const authY = cursorY + 34 * scale;
    const sigFont = Math.round(36 * scale);
    ctx.font = `italic 700 ${sigFont}px "Dancing Script", "Kalam", "Brush Script MT", cursive`;
    ctx.fillStyle = template.mutedColor;
    ctx.textAlign = align;
    const label = signatureText.startsWith('—') ? signatureText : `~ ${signatureText}`;
    ctx.fillText(label, textX, authY);

    // Subtle cursive pen underline stroke
    const sigW = Math.min(innerW * 0.65, ctx.measureText(label).width);
    const barX =
      align === 'left' ? -innerW / 2 : align === 'right' ? innerW / 2 - sigW : -sigW / 2;
    ctx.save();
    ctx.strokeStyle = template.mutedColor;
    ctx.globalAlpha = 0.45;
    ctx.lineWidth = Math.max(1.2, 1.8 * scale);
    ctx.beginPath();
    ctx.moveTo(barX, authY + 14 * scale);
    ctx.quadraticCurveTo(barX + sigW * 0.5, authY + 19 * scale, barX + sigW, authY + 12 * scale);
    ctx.stroke();
    ctx.restore();
  }

  ctx.restore();

  // 6. Fixed Brand Header (Top of card — official PrernaReels logo + display name!)
  if (showHeader && topLabel) {
    const headerY =
      height > width
        ? Math.round(cardY * 0.56)
        : template.id === 'vintage_scroll'
          ? Math.round(cardY + 198 * scale)
          : Math.round(cardY + 66 * scale);

    let logoImg = null;
    const isPrerna = String(handle || '').toLowerCase().includes('prernareels');
    if (isPrerna) {
      try {
        logoImg = await loadTemplateImage('/prernareels-logo.png');
      } catch {
        logoImg = null;
      }
    }

    ctx.save();
    ctx.font = `700 ${Math.round(27 * scale)}px "Noto Serif Devanagari", "DM Sans", sans-serif`;
    ctx.textBaseline = 'middle';

    const logoSize = logoImg ? Math.round(58 * scale) : 0;
    const gap = logoImg ? Math.round(14 * scale) : 0;
    const textW = ctx.measureText(topLabel).width;
    const contentW = logoSize + gap + textW;
    const startX = width / 2 - contentW / 2;

    if ((template.id === 'scrapbook_floral' || template.id === 'torn_blush') && height === width) {
      const pw = contentW + (logoImg ? 42 * scale : 36 * scale);
      const ph = logoImg ? 70 * scale : 46 * scale;
      ctx.fillStyle = template.pillBg;
      ctx.beginPath();
      ctx.roundRect(width / 2 - pw / 2, headerY - ph / 2, pw, ph, ph / 2);
      ctx.fill();
      ctx.fillStyle = template.pillText;
    } else if (template.isDark) {
      if (logoImg) {
        const pw = contentW + 38 * scale;
        const ph = 68 * scale;
        ctx.fillStyle = 'rgba(0, 0, 0, 0.30)';
        ctx.strokeStyle = 'rgba(228, 182, 83, 0.35)';
        ctx.lineWidth = Math.max(1, 1.5 * scale);
        ctx.beginPath();
        ctx.roundRect(width / 2 - pw / 2, headerY - ph / 2, pw, ph, ph / 2);
        ctx.fill();
        ctx.stroke();
      }
      ctx.fillStyle = template.mutedColor;
    } else if (template.id === 'vintage_scroll' && height === width) {
      ctx.fillStyle = '#4E331B';
    } else {
      ctx.fillStyle = template.mutedColor;
    }

    if (logoImg) {
      const lx = startX + logoSize / 2;
      const ly = headerY;
      ctx.save();
      ctx.beginPath();
      ctx.arc(lx, ly, logoSize / 2, 0, Math.PI * 2);
      ctx.closePath();
      ctx.clip();
      ctx.drawImage(logoImg, startX, headerY - logoSize / 2, logoSize, logoSize);
      ctx.restore();

      ctx.save();
      ctx.strokeStyle = '#D9A63C';
      ctx.lineWidth = Math.max(1.5, 2.5 * scale);
      ctx.beginPath();
      ctx.arc(lx, ly, logoSize / 2, 0, Math.PI * 2);
      ctx.stroke();
      ctx.restore();
    }

    ctx.textAlign = 'left';
    ctx.fillText(topLabel, startX + logoSize + gap, headerY + 1 * scale);
    ctx.restore();
  }

  // 7. Fixed Brand Footer Watermark (`@prernareels` with vector IG icon)
  if (showWatermark && handle) {
    const footerY =
      height > width
        ? Math.round(cardY + cardSize + (height - (cardY + cardSize)) * 0.44)
        : template.id === 'vintage_scroll'
          ? Math.round(cardY + cardSize - 148 * scale)
          : Math.round(cardY + cardSize - 58 * scale);

    ctx.save();
    const wmFontSize = Math.round(24 * scale);
    ctx.font = `600 ${wmFontSize}px "DM Sans", system-ui, sans-serif`;
    const iconSize = Math.round(22 * scale);
    const gap = Math.round(9 * scale);
    const textW = ctx.measureText(handle).width;
    const totalW = iconSize + gap + textW;
    const startX = width / 2 - totalW / 2;

    // Subtle pill backing on busy borders
    if ((template.id === 'scrapbook_floral' || template.id === 'torn_blush') && height === width) {
      const pw = totalW + 34 * scale;
      const ph = 42 * scale;
      ctx.fillStyle = template.pillBg;
      ctx.beginPath();
      ctx.roundRect(width / 2 - pw / 2, footerY - ph / 2, pw, ph, ph / 2);
      ctx.fill();
    }

    const fgColor =
      template.id === 'vintage_scroll'
        ? height > width
          ? '#F6E8CF'
          : '#4E331B'
        : template.isDark
          ? 'rgba(246, 240, 230, 0.88)'
          : template.pillText;

    drawInstagramIcon(ctx, startX, footerY - iconSize / 2, iconSize, fgColor);
    ctx.fillStyle = fgColor;
    ctx.textAlign = 'left';
    ctx.textBaseline = 'middle';
    ctx.fillText(handle, startX + iconSize + gap, footerY + 1 * scale);
    ctx.restore();
  }
}

export async function renderPostToBlob(post, brandSettings) {
  const offscreen = document.createElement('canvas');
  await renderQuoteCard(offscreen, post, brandSettings, { scale: 1 });
  return new Promise((resolve, reject) => {
    offscreen.toBlob((blob) => {
      if (blob) resolve(blob);
      else reject(new Error('Could not export image blob.'));
    }, 'image/png', 1);
  });
}

export function triggerDownload(blob, filename) {
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  a.remove();
  setTimeout(() => URL.revokeObjectURL(url), 1500);
}
