import { RefreshCw, X, Sparkles, Download } from 'lucide-react';
import { applyLiveUpdate } from '../version';

export default function UpdateBanner({ updateInfo, onDismiss }) {
  if (!updateInfo || !updateInfo.updateAvailable) return null;

  return (
    <div className="update-banner" role="status" aria-live="polite">
      <div className="update-banner-text">
        <Sparkles size={15} />
        <span>
          <strong>New update v{updateInfo.latestVersion} available!</strong>{' '}
          {updateInfo.notes ? `— ${updateInfo.notes}` : 'Tap update to load the latest features.'}
        </span>
      </div>
      <div className="update-banner-actions">
        {updateInfo.needsApkReinstall ? (
          <a href={updateInfo.apkUrl} className="btn btn-primary btn-xs">
            <Download size={13} /> Download APK
          </a>
        ) : (
          <button type="button" className="btn btn-primary btn-xs" onClick={applyLiveUpdate}>
            <RefreshCw size={13} /> Update Now
          </button>
        )}
        <button type="button" className="icon-btn-xs" onClick={onDismiss} aria-label="Dismiss update banner">
          <X size={13} />
        </button>
      </div>
    </div>
  );
}
