export const APP_VERSION = '5.0.0';
export const APP_BUILD_DATE = '2026-12-23';
export const LIVE_APP_URL = 'https://prernareels-studio.vercel.app';
export const APK_DOWNLOAD_URL = `${LIVE_APP_URL}/PrernaReels-Studio-v5.0-AndroidStudio.apk`;
export const BRAND_LOGO_URL = '/prernareels-logo.png';

export async function checkForAppUpdate() {
  try {
    const res = await fetch(`/version.json?t=${Date.now()}`, {
      cache: 'no-store',
      headers: { 'Cache-Control': 'no-cache' },
    });
    if (!res.ok) return { updateAvailable: false, latestVersion: APP_VERSION };
    const data = await res.json();
    const latest = String(data.version || APP_VERSION).trim();
    const updateAvailable = compareSemver(latest, APP_VERSION) > 0;
    return {
      updateAvailable,
      latestVersion: latest,
      currentVersion: APP_VERSION,
      notes: data.notes || '',
      apkVersion: data.apkVersion || '3.0.0',
      needsApkReinstall: compareSemver(String(data.minApkVersion || '3.0.0'), '3.0.0') > 0,
      apkUrl: data.apkUrl || APK_DOWNLOAD_URL,
      updatedAt: data.updatedAt || '',
    };
  } catch {
    return { updateAvailable: false, offline: true, latestVersion: APP_VERSION, currentVersion: APP_VERSION };
  }
}

export function compareSemver(a, b) {
  const pa = String(a).split('.').map((n) => parseInt(n, 10) || 0);
  const pb = String(b).split('.').map((n) => parseInt(n, 10) || 0);
  for (let i = 0; i < 3; i++) {
    const diff = (pa[i] || 0) - (pb[i] || 0);
    if (diff !== 0) return diff;
  }
  return 0;
}

export async function applyLiveUpdate() {
  try {
    if ('caches' in window) {
      const names = await caches.keys();
      await Promise.all(names.map((n) => caches.delete(n)));
    }
  } catch {
    // Ignore cache clear issues
  }
  const url = new URL(window.location.href);
  url.searchParams.set('_u', String(Date.now()));
  window.location.replace(url.toString());
}
