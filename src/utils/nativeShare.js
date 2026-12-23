import { Capacitor } from '@capacitor/core';
import { Filesystem, Directory } from '@capacitor/filesystem';
import { Share } from '@capacitor/share';
import { Clipboard } from '@capacitor/clipboard';

export function isNativeApp() {
  try {
    return Capacitor.isNativePlatform();
  } catch {
    return false;
  }
}

export async function copyTextUniversal(text) {
  const value = String(text || '');
  if (isNativeApp()) {
    try {
      await Clipboard.write({ string: value });
      return true;
    } catch {
      // Fallback to web clipboard
    }
  }
  if (navigator.clipboard?.writeText) {
    await navigator.clipboard.writeText(value);
    return true;
  }
  return false;
}

function blobToBase64(blob) {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onloadend = () => {
      const result = String(reader.result || '');
      const base64 = result.includes(',') ? result.split(',')[1] : result;
      resolve(base64);
    };
    reader.onerror = reject;
    reader.readAsDataURL(blob);
  });
}

export async function saveBlobUniversal(blob, filename) {
  if (isNativeApp()) {
    const base64 = await blobToBase64(blob);
    const saved = await Filesystem.writeFile({
      path: filename,
      data: base64,
      directory: Directory.Documents,
    });
    return { native: true, uri: saved.uri };
  }

  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  a.remove();
  setTimeout(() => URL.revokeObjectURL(url), 1500);
  return { native: false, uri: null };
}

/**
 * Copies caption + hashtags to clipboard first, then opens Android's native Share Sheet
 * with the crisp PNG file so the user can tap Instagram Feed / Story / Reels immediately.
 */
export async function sharePostToInstagram(blob, filename, captionText) {
  if (captionText) {
    await copyTextUniversal(captionText).catch(() => {});
  }

  if (isNativeApp()) {
    const base64 = await blobToBase64(blob);
    const fileRes = await Filesystem.writeFile({
      path: filename,
      data: base64,
      directory: Directory.Cache,
    });
    await Share.share({
      title: 'Post to Instagram',
      text: captionText || '',
      url: fileRes.uri,
      dialogTitle: 'Share Post to Instagram',
    });
    return { method: 'native-share' };
  }

  const file = new File([blob], filename, { type: 'image/png' });
  if (navigator.canShare && navigator.canShare({ files: [file] })) {
    await navigator.share({
      title: 'Share to Instagram',
      text: captionText || '',
      files: [file],
    });
    return { method: 'web-share' };
  }

  await saveBlobUniversal(blob, filename);
  return { method: 'download-fallback' };
}
