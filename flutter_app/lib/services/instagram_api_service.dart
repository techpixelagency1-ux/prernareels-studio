import 'dart:convert';
import 'package:http/http.dart' as http;

class InstagramApiService {
  static const _graphVersion = 'v21.0';

  static Future<Map<String, dynamic>> verifyAccount({
    required String igUserId,
    required String accessToken,
  }) async {
    final id = igUserId.trim();
    final token = accessToken.trim();
    if (id.isEmpty || token.isEmpty) {
      throw Exception('Enter both Instagram Business Account ID and Access Token.');
    }
    final uri = Uri.parse(
      'https://graph.facebook.com/$_graphVersion/$id?fields=id,username,name,followers_count,follows_count,media_count&access_token=$token',
    );
    final res = await http.get(uri).timeout(const Duration(seconds: 10));
    final data = jsonDecode(res.body) as Map<String, dynamic>;
    if (res.statusCode != 200 || data.containsKey('error')) {
      final err = data['error'];
      throw Exception(err is Map ? (err['message'] ?? 'Meta API Error') : 'Meta API Error');
    }
    return {
      'username': '@${(data['username']?.toString() ?? '').replaceAll('@', '')}',
      'followersCount': (data['followers_count'] as num?)?.toInt(),
      'followingCount': (data['follows_count'] as num?)?.toInt(),
      'mediaCount': (data['media_count'] as num?)?.toInt(),
    };
  }

  static Future<String> publishImageUrl({
    required String igUserId,
    required String accessToken,
    required String imageUrl,
    required String caption,
  }) async {
    if (!imageUrl.trim().startsWith('https://')) {
      throw Exception('Meta Graph API requires a public HTTPS image URL.');
    }
    final createRes = await http.post(
      Uri.parse('https://graph.facebook.com/$_graphVersion/${igUserId.trim()}/media'),
      headers: {'Content-Type': 'application/json'},
      body: jsonEncode({
        'image_url': imageUrl.trim(),
        'caption': caption,
        'access_token': accessToken.trim(),
      }),
    );
    final createData = jsonDecode(createRes.body) as Map<String, dynamic>;
    if (createRes.statusCode != 200 || createData['id'] == null) {
      final err = createData['error'];
      throw Exception(err is Map ? (err['message'] ?? 'Container failed') : 'Container failed');
    }
    final pubRes = await http.post(
      Uri.parse('https://graph.facebook.com/$_graphVersion/${igUserId.trim()}/media_publish'),
      headers: {'Content-Type': 'application/json'},
      body: jsonEncode({
        'creation_id': createData['id'],
        'access_token': accessToken.trim(),
      }),
    );
    final pubData = jsonDecode(pubRes.body) as Map<String, dynamic>;
    if (pubRes.statusCode != 200 || pubData['id'] == null) {
      final err = pubData['error'];
      throw Exception(err is Map ? (err['message'] ?? 'Publish failed') : 'Publish failed');
    }
    return pubData['id'].toString();
  }
}
