/**
 * Official Meta Instagram Graph API helper.
 * Works strictly with official Business/Creator Account IDs & Access Tokens —
 * never requests or handles raw Instagram passwords.
 */

const GRAPH_VERSION = 'v21.0';

export async function verifyInstagramGraphConnection(igUserId, accessToken) {
  const cleanId = (igUserId || '').trim();
  const cleanToken = (accessToken || '').trim();
  if (!cleanId || !cleanToken) {
    throw new Error('Please enter both Instagram Business Account ID and Access Token.');
  }

  const url = `https://graph.facebook.com/${GRAPH_VERSION}/${encodeURIComponent(cleanId)}?fields=id,username,name,followers_count,follows_count,media_count&access_token=${encodeURIComponent(cleanToken)}`;
  const res = await fetch(url);
  const data = await res.json().catch(() => ({}));

  if (!res.ok || data.error) {
    const msg = data?.error?.message || `Meta API error (${res.status})`;
    throw new Error(msg);
  }

  return {
    id: data.id,
    username: data.username ? `@${data.username.replace(/^@/, '')}` : '',
    name: data.name || '',
    followersCount: typeof data.followers_count === 'number' ? data.followers_count : undefined,
    followingCount: typeof data.follows_count === 'number' ? data.follows_count : undefined,
    mediaCount: typeof data.media_count === 'number' ? data.media_count : undefined,
  };
}

/**
 * Publishes an image post directly through the official Instagram Graph API.
 * Note: Meta requires a publicly reachable HTTPS image URL to create the media container.
 */
export async function publishToInstagramGraph({ igUserId, accessToken, imageUrl, caption }) {
  const cleanId = (igUserId || '').trim();
  const cleanToken = (accessToken || '').trim();
  const cleanUrl = (imageUrl || '').trim();

  if (!cleanId || !cleanToken) {
    throw new Error('Connect your Instagram Business Account ID & Access Token first.');
  }
  if (!cleanUrl.startsWith('https://')) {
    throw new Error('Instagram Graph API requires a public HTTPS image URL.');
  }

  // Step 1: Create media container
  const createRes = await fetch(
    `https://graph.facebook.com/${GRAPH_VERSION}/${encodeURIComponent(cleanId)}/media`,
    {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        image_url: cleanUrl,
        caption: caption || '',
        access_token: cleanToken,
      }),
    }
  );
  const createData = await createRes.json().catch(() => ({}));
  if (!createRes.ok || createData.error || !createData.id) {
    throw new Error(createData?.error?.message || 'Failed to create Instagram media container.');
  }

  // Step 2: Publish container
  const pubRes = await fetch(
    `https://graph.facebook.com/${GRAPH_VERSION}/${encodeURIComponent(cleanId)}/media_publish`,
    {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        creation_id: createData.id,
        access_token: cleanToken,
      }),
    }
  );
  const pubData = await pubRes.json().catch(() => ({}));
  if (!pubRes.ok || pubData.error || !pubData.id) {
    throw new Error(pubData?.error?.message || 'Failed to publish post on Instagram.');
  }

  return { mediaId: pubData.id };
}
