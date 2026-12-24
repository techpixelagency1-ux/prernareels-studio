export const CATEGORIES = [
  { id: 'all', label: 'All Mixed', hindi: 'सभी' },
  { id: 'motivation', label: 'Motivation & Safar', hindi: 'प्रेरणा और सफ़र' },
  { id: 'dil', label: 'Dil Ki Baat', hindi: 'दिल की बात' },
  { id: 'khamoshi', label: 'Khamoshi & Akelepan', hindi: 'ख़ामोशी' },
  { id: 'zindagi', label: 'Zindagi & Haqeeqat', hindi: 'ज़िंदगी' },
  { id: 'aatmasamman', label: 'Aatmasamman', hindi: 'आत्मसम्मान' },
  { id: 'nazm', label: 'Nazm & Ehsaas', hindi: 'नज़्म' },
];

export const CATEGORY_HASHTAGS = {
  motivation: '#motivation #hindimotivation #safar #successmindset #dailyinspiration #prernareels #hindiquotes #lifequotes #positivity #zindagi',
  dil: '#dilkibaat #shayari #hindishayari #feelings #emotionalquotes #brokenheart #poetry #hindipoetry #prernareels #dard',
  khamoshi: '#khamoshi #akelepan #silence #deepquotes #hindiquotes #sadshayari #feelings #aloneliness #prernareels #poetry',
  zindagi: '#zindagi #haqeeqat #lifequotes #hindiquotes #reality #shayari #kavita #wisdom #prernareels #thoughts',
  aatmasamman: '#selfrespect #aatmasamman #selfworth #strongmindset #hindimotivation #shayari #growth #confidence #prernareels #quotes',
  nazm: '#nazm #gulzar #kavita #urdupoetry #hindipoetry #shayari #poetrycommunity #ehsaas #prernareels #sukoon',
};

const BASE_TAGS = ['#shayari', '#hindiquotes', '#poetry'];

export function optimizeHashtags(raw = '', category = 'zindagi', includePrernaTag = false) {
  const fixedText = raw
    .replace(/#sayari\b/gi, '#shayari')
    .replace(/#shayeri\b/gi, '#shayari')
    .replace(/#motivaton\b/gi, '#motivation')
    .replace(/#instareels\b/gi, '#reels');

  const existing = fixedText
    .split(/\s+/)
    .map((t) => t.trim())
    .filter((t) => t.startsWith('#') && t.length > 1)
    .map((t) => t.toLowerCase())
    .filter((t) => includePrernaTag || t !== '#prernareels');

  const catPool = (CATEGORY_HASHTAGS[category] || CATEGORY_HASHTAGS.zindagi)
    .split(/\s+/)
    .map((t) => t.toLowerCase())
    .filter((t) => includePrernaTag || t !== '#prernareels');

  const base = includePrernaTag ? ['#prernareels', ...BASE_TAGS] : BASE_TAGS;
  const merged = [];
  for (const tag of [...existing, ...base, ...catPool]) {
    if (!merged.includes(tag)) merged.push(tag);
    if (merged.length >= 12) break;
  }
  return merged.join(' ');
}

export const CURATED_QUOTES = [
  // Motivation & Safar
  {
    id: 'mot-01',
    category: 'motivation',
    suggestedTemplate: 'moody_twilight',
    text: 'अकेले चलने का बहुत फ़ायदा होता है,\nकोई साथ न भी हो, तो रफ़्तार\nसिर्फ़ अपने हौसले की होती है।',
    caption: 'भीड़ में चलना आसान है, लेकिन सही रास्ता अक्सर अकेले ही तय करना पड़ता है। आज अगर आप अकेले मेहनत कर रहे हैं, तो यक़ीन रखिए — आप सबसे मज़बूत मोड़ पर हैं। कमेंट में "❤️" लिखें अगर ये बात दिल को छू गई।',
    hashtags: '#motivation #safar #hindimotivation #akelepan #hindiquotes #prernareels #shayari #selfgrowth #honsla #reels',
  },
  {
    id: 'mot-02',
    category: 'motivation',
    suggestedTemplate: 'vintage_scroll',
    text: 'मंज़िल उन्हीं को मिलती है,\nजो रास्ते की धूप देखकर\nछांव नहीं, पानी की तलाश करते हैं।',
    caption: 'हर बड़ा सफ़र धूप और थकान से होकर गुज़रता है। रुकना मत — बस थोड़ा सा और चलो, तुम्हारा कल तुम्हारा इंतज़ार कर रहा है। इस पोस्ट को सेव करें जब भी हिम्मत कम लगे।',
    hashtags: '#motivation #manzil #safar #hindiquotes #success #kavita #inspiration #zindagi #prernareels #hindishayari',
  },
  {
    id: 'mot-03',
    category: 'motivation',
    suggestedTemplate: 'minimal_ivory',
    text: 'वक्त बदलता नहीं, बदलना पड़ता है,\nख़्वाब देखने से नहीं, हर रोज़\nचुपचाप काम करने से सफ़र संवरता है।',
    caption: 'शोर मचाने वाले अक्सर थक जाते हैं, और चुपचाप मेहनत करने वाले एक दिन अपनी कामयाबी से सबको जवाब दे देते हैं। आज आपका एक छोटा कदम क्या है? कमेंट में बताएं।',
    hashtags: '#dailyinspiration #hindimotivation #hardwork #discipline #safar #hindiquotes #growthmindset #prernareels #kavita #thoughts',
  },
  {
    id: 'mot-04',
    category: 'motivation',
    suggestedTemplate: 'torn_blush',
    text: 'जो आज तुझे मुश्किल लग रहा है,\nकल वही तेरी सबसे बड़ी\nताक़त बनकर उभरेगा।',
    caption: 'हर कठिन दौर अपने साथ एक नई समझ और मज़बूती लेकर आता है। ख़ुद पर भरोसा मत खोना — वक़्त हमेशा एक जैसा नहीं रहता। किसी ज़रूरतमंद दोस्त को टैग या शेयर करें।',
    hashtags: '#motivation #hindiquotes #strength #positivity #lifequotes #zindagi #prernareels #shayari #inspiration #believe',
  },
  {
    id: 'mot-05',
    category: 'motivation',
    suggestedTemplate: 'scrapbook_floral',
    text: 'सूरज से पहले जागना सीखो,\nक्योंकि सपनों का वक़्त\nनींद से थोड़ा आगे शुरू होता है।',
    caption: 'सुबह की ख़ामोशी में लिए गए फ़ैसले पूरी ज़िंदगी की दिशा बदल देते हैं। कल सुबह एक नई शुरुआत करें। सेव करें और अपने सुबह के साथी को भेजें।',
    hashtags: '#morningmotivation #hindimotivation #safar #discipline #dreams #hindiquotes #prernareels #positivity #kavita #routine',
  },
  {
    id: 'mot-06',
    category: 'motivation',
    suggestedTemplate: 'moody_twilight',
    text: 'टूटकर भी जो फिर संभल जाए,\nदुनिया उसी को देखकर\nकिस्मत पर यक़ीन करती है।',
    caption: 'गिरना हार नहीं होती, हार तब होती है जब आप उठना छोड़ दें। अगर आप आज भी लड़ रहे हैं, तो आप पहले ही जीत चुके हैं।',
    hashtags: '#nevergiveup #motivation #hindiquotes #zindagi #honsla #lifequotes #prernareels #shayari #resilience #thoughts',
  },
  {
    id: 'mot-07',
    category: 'motivation',
    suggestedTemplate: 'vintage_scroll',
    text: 'बड़े सपनों की क़ीमत छोटी नींदें होती हैं,\nऔर सच्ची जीत की पहचान\nशांत चेहरा होती है।',
    caption: 'दिखावे से दूर रहकर अपने काम में डूब जाओ। जब नतीजे बोलते हैं, तो किसी सफ़ाई की ज़रूरत नहीं पड़ती।',
    hashtags: '#focus #motivation #success #hindimotivation #safar #prernareels #hindiquotes #calm #mindset #kavita',
  },
  {
    id: 'mot-08',
    category: 'motivation',
    suggestedTemplate: 'minimal_ivory',
    text: 'रास्ता कितना भी धुंधला हो,\nअगर क़दम सच्चे हों तो\nसवेरा ज़रूर मिलता है।',
    caption: 'हर सवाल का जवाब आज मिलना ज़रूरी नहीं। बस ईमानदारी से आगे बढ़ते रहिए — रास्ता ख़ुद-ब-ख़ुद साफ़ होता जाएगा।',
    hashtags: '#hope #safar #hindimotivation #zindagi #positivevibes #hindiquotes #prernareels #poetry #morning #faith',
  },
  {
    id: 'mot-09',
    category: 'motivation',
    suggestedTemplate: 'torn_blush',
    text: 'ख़ुद से किया हुआ वादा\nदुनिया के हर वादे से ज़्यादा\nक़ीमती होता है।',
    caption: 'दूसरों को खुश करने में बहुत वक़्त निकल गया। अब थोड़ा वक़्त ख़ुद के सपनों और ख़ुद की तरक़्क़ी के नाम करें।',
    hashtags: '#selfpromise #motivation #growth #hindiquotes #aatmasamman #prernareels #lifequotes #safar #focus #inspiration',
  },
  {
    id: 'mot-10',
    category: 'motivation',
    suggestedTemplate: 'scrapbook_floral',
    text: 'हवाएं चाहे जितनी तेज़ हों,\nजड़ें गहरी हों तो पेड़\nझुकता नहीं, बस संभलकर खड़ा रहता है।',
    caption: 'अपनी मेहनत, संस्कार और धैर्य को इतना मज़बूत बनाओ कि बाहर का तूफ़ान तुम्हें हिला न सके।',
    hashtags: '#patience #motivation #hindiquotes #zindagi #strength #poetry #prernareels #kavita #mindset #deepquotes',
  },

  // Dil Ki Baat
  {
    id: 'dil-01',
    category: 'dil',
    suggestedTemplate: 'torn_blush',
    text: 'हम भी समझते हैं सबकी बदलती नीयतें,\nबस चुप रहकर देख रहे हैं\nकौन कब तक साथ निभाता है।',
    caption: 'कुछ लोगों के चेहरे वक्त आने पर अपने आप साफ़ हो जाते हैं। शिकायत करने से बेहतर है ख़ामोशी से सब कुछ समझ लेना। सहमत हैं तो कमेंट में "सच है" लिखें।',
    hashtags: '#dilkibaat #shayari #hindishayari #feelings #reality #emotionalquotes #prernareels #zindagi #khamoshi #poetry',
  },
  {
    id: 'dil-02',
    category: 'dil',
    suggestedTemplate: 'scrapbook_floral',
    text: 'उदास होना ग़लत नहीं है,\nकभी-कभी मन भी थक जाता है\nहर वक़्त मुस्कुराते-मुस्कुराते।',
    caption: 'हर किसी को हर वक़्त मज़बूत बने रहने की ज़रूरत नहीं। कभी थोड़ा रुककर गहरी सांस लेना भी ज़रूरी है। ये पोस्ट उसे भेजें जिसे आज थोड़ी तसल्ली चाहिए।',
    hashtags: '#dilkibaat #feelings #emotional #hindiquotes #sadquotes #mentalpeace #prernareels #shayari #healing #poetry',
  },
  {
    id: 'dil-03',
    category: 'dil',
    suggestedTemplate: 'vintage_scroll',
    text: 'बहुत दूर जा चुकी थी वो कहानी,\nहमने पन्ना मोड़ना ही ठीक समझा,\nवरना पूरी किताब भीग जाती।',
    caption: 'हर रिश्ता या हर कहानी आखिरी पन्ने तक नहीं जाती। कुछ बातों को अधूरा छोड़ देना ही दिल के सुकून के लिए बेहतर होता है।',
    hashtags: '#shayari #dilkibaat #brokenheart #hindishayari #letgo #feelings #poetry #prernareels #dard #emotionalquotes',
  },
  {
    id: 'dil-04',
    category: 'dil',
    suggestedTemplate: 'minimal_ivory',
    text: 'दिल को सबसे ज़्यादा चोट तब लगती है,\nजब बात छोटी हो\nऔर कहने वाला अपना हो।',
    caption: 'अजनबियों की बातें तो हम भूल जाते हैं, लेकिन अपनों के दो तीखे शब्द सालों तक कानों में गूंजते रहते हैं। आप क्या मानते हैं?',
    hashtags: '#dilkibaat #apne #hindishayari #feelings #relationships #emotionalquotes #prernareels #shayari #truth #heartbreak',
  },
  {
    id: 'dil-05',
    category: 'dil',
    suggestedTemplate: 'torn_blush',
    text: 'शिकायत अब किसी से नहीं रही,\nबस इतना समझ आ गया है\nकि ज़रूरत के बिना कोई याद नहीं करता।',
    caption: 'वक़्त ने एक बहुत कड़वी मगर सच्ची बात सिखा दी — हर रिश्ता दिल से नहीं, कभी-कभी सिर्फ़ मतलब से जुड़ा होता है।',
    hashtags: '#reality #dilkibaat #shayari #hindiquotes #matlabiduniya #feelings #prernareels #zindagi #poetry #sadshayari',
  },
  {
    id: 'dil-06',
    category: 'dil',
    suggestedTemplate: 'moody_twilight',
    text: 'वो लौटकर आएंगे या नहीं, पता नहीं,\nमगर दिल ने अब इंतज़ार का\nदरवाज़ा बंद कर लिया है।',
    caption: 'इंतज़ार की भी एक हद होती है। जब दर्द सुकून छीनने लगे, तो ख़ुद को आज़ाद करना ही सही फ़ैसला होता है।',
    hashtags: '#movingon #shayari #dilkibaat #hindishayari #feelings #healing #prernareels #poetry #deepquotes #dard',
  },
  {
    id: 'dil-07',
    category: 'dil',
    suggestedTemplate: 'scrapbook_floral',
    text: 'कुछ लोग ज़िंदगी में इसलिए भी आते हैं,\nताकि हम समझ सकें\nकि ख़ुद का ख्याल कैसे रखना है।',
    caption: 'हर जाने वाला इंसान नुकसान नहीं देता, कई बार वो हमें अपनी असली क़द्र सिखाकर जाता है।',
    hashtags: '#dilkibaat #selflove #hindiquotes #shayari #healing #zindagi #prernareels #feelings #poetry #growth',
  },
  {
    id: 'dil-08',
    category: 'dil',
    suggestedTemplate: 'vintage_scroll',
    text: 'चेहरे पर मुस्कान रखना आसान है,\nमुश्किल तो तब होता है जब अंदर\nकोई पूरी रात जागा हो।',
    caption: 'हर हंसता हुआ चेहरा खुश नहीं होता। लोगों के प्रति हमेशा थोड़ा नरम रहें — किसी को पता नहीं कौन किस दर्द से गुज़र रहा है।',
    hashtags: '#feelings #dilkibaat #hindishayari #sadquotes #kindness #emotional #prernareels #shayari #latenightthoughts #poetry',
  },
  {
    id: 'dil-09',
    category: 'dil',
    suggestedTemplate: 'minimal_ivory',
    text: 'हमने भी बहुत चाहा किसी को बेइंतहा,\nपर बाद में पता चला\nमोहब्बत एकतरफ़ा हो तो थकान बन जाती है।',
    caption: 'सच्चा प्यार सुकून देता है, बोझ नहीं। अगर कोई रिश्ता आपको सिर्फ़ थका रहा है, तो थोड़ा रुककर सोचिए।',
    hashtags: '#ektaarfapyaar #dilkibaat #shayari #hindishayari #feelings #heartbreak #prernareels #poetry #dard #lovequotes',
  },
  {
    id: 'dil-10',
    category: 'dil',
    suggestedTemplate: 'torn_blush',
    text: 'नाराज़गी वहीं होती है जहाँ उम्मीद हो,\nजहाँ उम्मीद ख़त्म हो जाए\nवहाँ इंसान सिर्फ़ मुस्कुराकर टाल देता है।',
    caption: 'जिस दिन कोई आपसे बहस करना छोड़ दे, समझ लेना वो अब थक चुका है। इस पोस्ट को सेव और शेयर करें।',
    hashtags: '#dilkibaat #relationships #hindiquotes #shayari #truth #feelings #prernareels #khamoshi #deepquotes #poetry',
  },

  // Khamoshi & Akelepan
  {
    id: 'kha-01',
    category: 'khamoshi',
    suggestedTemplate: 'torn_blush',
    text: 'इंसान की ख़ामोशी ही\nउसके अंदर के सबसे बड़े\nशोर की गवाह होती है।',
    caption: 'जब शब्दों से थकान हो जाती है, तब इंसान चुप होना चुनता है। हर ख़ामोश चेहरे के पीछे एक अनकही कहानी होती है।',
    hashtags: '#khamoshi #deepquotes #hindiquotes #silence #feelings #shayari #prernareels #poetry #akelepan #thoughts',
  },
  {
    id: 'kha-02',
    category: 'khamoshi',
    suggestedTemplate: 'moody_twilight',
    text: 'रात के सन्नाटे में ही पता चलता है,\nकि दिन भर हम कितने लोगों के बीच\nअकेले खड़े थे।',
    caption: 'भीड़ का हिस्सा होना और किसी का होना — इन दोनों में बहुत फ़र्क़ है। रात के इस एहसास से आप भी गुज़रे हैं तो "🌙" कमेंट करें।',
    hashtags: '#khamoshi #akelepan #latenight #hindishayari #silence #feelings #prernareels #poetry #nightthoughts #mood',
  },
  {
    id: 'kha-03',
    category: 'khamoshi',
    suggestedTemplate: 'scrapbook_floral',
    text: 'मैंने अब समझाना छोड़ दिया है,\nजो समझना चाहते हैं वो ख़ामोशी सुन लेते हैं,\nबाक़ी लोग तो सिर्फ़ बहस करते हैं।',
    caption: 'सफ़ाइयाँ देने से ऊर्जा और सुकून दोनों घटते हैं। सही लोग आपके इशारे समझ लेते हैं।',
    hashtags: '#khamoshi #peace #hindiquotes #shayari #maturity #silence #prernareels #selfworth #deepquotes #zindagi',
  },
  {
    id: 'kha-04',
    category: 'khamoshi',
    suggestedTemplate: 'minimal_ivory',
    text: 'अकेलेपन से डरना बंद करो,\nसच्चा सुकून तब मिलता है जब\nतुम ख़ुद की कंपनी पसंद करने लगते हो।',
    caption: 'जब आप अकेले खुश रहना सीख जाते हो, तो कोई आपको तोड़ नहीं सकता और कोई आपको बंधन में नहीं रख सकता।',
    hashtags: '#akelepan #solitude #selflove #hindiquotes #peace #prernareels #motivation #khamoshi #healing #mindset',
  },
  {
    id: 'kha-05',
    category: 'khamoshi',
    suggestedTemplate: 'vintage_scroll',
    text: 'चुप रहना कमज़ोरी नहीं होती,\nये उस समझदारी का नाम है जो\nग़लत जगह बोलने से रोकती है।',
    caption: 'हर बात का जवाब देना ज़रूरी नहीं। कई बार आपकी शांत मुस्कान और ख़ामोशी सबसे ताक़तवर जवाब बन जाती है।',
    hashtags: '#khamoshi #wisdom #hindiquotes #shayari #calm #zindagi #prernareels #maturity #poetry #silence',
  },
  {
    id: 'kha-06',
    category: 'khamoshi',
    suggestedTemplate: 'moody_twilight',
    text: 'बोलने को बहुत कुछ है दिल में,\nपर सामने वो चेहरा नहीं\nजिसे सुनने की फ़ुर्सत हो।',
    caption: 'दुनिया में बोलने वाले बहुत हैं, लेकिन बिना जज किए सुनने वाले बहुत कम मिलते हैं।',
    hashtags: '#khamoshi #feelings #hindishayari #sadquotes #loneliness #poetry #prernareels #dard #emotional #deepquotes',
  },
  {
    id: 'kha-07',
    category: 'khamoshi',
    suggestedTemplate: 'torn_blush',
    text: 'कुछ दर्द ऐसे भी होते हैं,\nजिन्हें दवा नहीं, बस एक शांत कमरा\nऔर थोड़ा वक़्त चाहिए होता है।',
    caption: 'ज़िंदगी की भागदौड़ में कभी-कभी ख़ुद के साथ 10 मिनट चुपचाप बैठिए। बहुत से उलझे धागे अपने आप सुलझ जाते हैं।',
    hashtags: '#healing #khamoshi #peace #hindiquotes #feelings #shayari #prernareels #selfcare #poetry #sukoon',
  },
  {
    id: 'kha-08',
    category: 'khamoshi',
    suggestedTemplate: 'scrapbook_floral',
    text: 'जब लोग तुम्हारी ख़ामोशी को घमंड समझें,\nतो उन्हें समझाने की नहीं,\nआगे बढ़ने की ज़रूरत होती है।',
    caption: 'हर किसी की सोच में फिट होने की कोशिश मत करो। जो तुम्हारा अपना है, वो तुम्हारा मिज़ाज समझेगा।',
    hashtags: '#khamoshi #aatmasamman #hindiquotes #reality #shayari #prernareels #selfrespect #zindagi #thoughts #bold',
  },

  // Zindagi & Haqeeqat
  {
    id: 'zin-01',
    category: 'zindagi',
    suggestedTemplate: 'vintage_scroll',
    text: 'ज़िंदगी का सबसे बड़ा सबक़ यही है,\nवक्त सबको देता है,\nमगर पहचान सिर्फ़ बुरा वक्त कराता है।',
    caption: 'अच्छे वक्त में हर कोई साथ खड़ा मिलता है, लेकिन असली रिश्ते तो तभी नज़र आते हैं जब हवाएँ ख़िलाफ़ हों। क्या आपका भी यही तजुर्बा रहा?',
    hashtags: '#zindagi #haqeeqat #lifequotes #hindiquotes #truth #shayari #prernareels #reality #wisdom #thoughts',
  },
  {
    id: 'zin-02',
    category: 'zindagi',
    suggestedTemplate: 'minimal_ivory',
    text: 'जितना कम उम्मीद रखोगे लोगों से,\nउतना ज़्यादा सुकून मिलेगा\nअपनी ज़िंदगी में।',
    caption: 'सारे दुखों की जड़ ज़्यादातर हमारी उम्मीदें होती हैं — वो भी उन लोगों से जिन्होंने कभी वादा भी नहीं किया।',
    hashtags: '#expectations #zindagi #peace #hindiquotes #lifequotes #sukoon #prernareels #shayari #wisdom #truth',
  },
  {
    id: 'zin-03',
    category: 'zindagi',
    suggestedTemplate: 'torn_blush',
    text: 'चेहरा देखकर अंदाज़ा मत लगाना,\nअक्सर सबसे शांत दिखने वाले लोगों ने\nसबसे बड़े तूफ़ान झेले होते हैं।',
    caption: 'तजुर्बा इंसान को शोर करना नहीं, शांत रहना सिखाता है। हमेशा सम्मान से पेश आएं।',
    hashtags: '#zindagi #deepquotes #hindiquotes #maturity #truth #shayari #prernareels #lifequotes #haqeeqat #poetry',
  },
  {
    id: 'zin-04',
    category: 'zindagi',
    suggestedTemplate: 'scrapbook_floral',
    text: 'किस्मत से ज़्यादा क़ीमत\nउन आदतों की होती है\nजो तुम हर रोज़ दोहराते हो।',
    caption: 'आज की एक छोटी सही आदत, एक साल बाद तुम्हारी पूरी ज़िंदगी की तस्वीर बदल सकती है। सेव करें और याद रखें।',
    hashtags: '#habits #zindagi #motivation #hindiquotes #lifequotes #growth #prernareels #discipline #thoughts #success',
  },
  {
    id: 'zin-05',
    category: 'zindagi',
    suggestedTemplate: 'moody_twilight',
    text: 'जो वक़्त के साथ बदल जाए,\nउसे जाने दो —\nअसली रिश्ते मौसम के मोहताज नहीं होते।',
    caption: 'क़ीमती वो नहीं जो हमेशा मीठा बोले, क़ीमती वो है जो मुश्किल दिन में बिना बुलाए साथ खड़ा हो।',
    hashtags: '#zindagi #relationships #hindishayari #truth #haqeeqat #prernareels #lifequotes #shayari #loyalty #thoughts',
  },
  {
    id: 'zin-06',
    category: 'zindagi',
    suggestedTemplate: 'vintage_scroll',
    text: 'गलतियों से डरकर मत रुको,\nसही फ़ैसले अक्सर उन्हीं लोगों के होते हैं\nजिन्होंने पहले ठोकरें खाई हों।',
    caption: 'हर ठोकर एक सबक़ है। उससे शर्मिंदा मत हो, उससे सीखो और अगली चाल बेहतर चलो।',
    hashtags: '#experience #zindagi #hindiquotes #wisdom #motivation #prernareels #lifequotes #lessons #kavita #thoughts',
  },
  {
    id: 'zin-07',
    category: 'zindagi',
    suggestedTemplate: 'minimal_ivory',
    text: 'उम्र सिर्फ़ काग़ज़ों पर बढ़ती है,\nअसली बचपन तो ज़िम्मेदारियों के पहले\nबोल से ख़त्म हो जाता है।',
    caption: 'कभी-कभी बड़े होकर महसूस होता है कि बिना वजह हंसने वाले वो दिन कितने अनमोल थे। अगर याद आ गया हो बचपन तो "❤️" भेजें।',
    hashtags: '#zindagi #childhood #responsibility #hindiquotes #feelings #prernareels #shayari #truth #nostalgia #poetry',
  },
  {
    id: 'zin-08',
    category: 'zindagi',
    suggestedTemplate: 'torn_blush',
    text: 'वक़्त किसी का इंतज़ार नहीं करता,\nजो कहना है आज कहो,\nजो करना है आज शुरू करो।',
    caption: 'कल किसने देखा है? अपने अपनों को बताइए कि वो कितने ख़ास हैं, और अपने सपनों को आज ही पहला कदम दीजिए।',
    hashtags: '#time #zindagi #hindiquotes #lifequotes #motivation #prernareels #reality #today #thoughts #kavita',
  },
  {
    id: 'zin-09',
    category: 'zindagi',
    suggestedTemplate: 'scrapbook_floral',
    text: 'ज़िंदगी में कुछ चीज़ें\nसही वक़्त पर नहीं मिलतीं,\nमगर जब मिलती हैं तो सबसे सही होती हैं।',
    caption: 'देर होने का मतलब मना होना नहीं होता। सब्र रखो — तुम्हारे हिस्से का अच्छा वक्त भी रास्ते में है।',
    hashtags: '#patience #zindagi #hindiquotes #faith #hope #prernareels #lifequotes #sukoon #shayari #positivevibes',
  },
  {
    id: 'zin-10',
    category: 'zindagi',
    suggestedTemplate: 'moody_twilight',
    text: 'इंसान बूढ़ा उम्र से नहीं होता,\nतब होता है जब वो सीखना और\nख़्वाब देखना बंद कर दे।',
    caption: 'दिल में एक छोटी सी चिंगारी हमेशा ज़िंदा रखिए — यही आपको हर रोज़ जवान और ऊर्जावान रखती है।',
    hashtags: '#zindagi #dreams #hindimotivation #wisdom #lifequotes #prernareels #inspiration #growth #thoughts #kavita',
  },

  // Aatmasamman
  {
    id: 'aat-01',
    category: 'aatmasamman',
    suggestedTemplate: 'minimal_ivory',
    text: 'जहाँ तुम्हारी क़द्र न हो,\nवहाँ बार-बार रुककर अपनी कीमत\nकम मत करो।',
    caption: 'आत्मसम्मान से बड़ा कोई गहना नहीं होता। प्यार ज़रूरी है, लेकिन अपनी इज़्ज़त की क़ीमत पर कभी नहीं।',
    hashtags: '#selfrespect #aatmasamman #hindiquotes #selfworth #boundaries #prernareels #shayari #motivation #strong #zindagi',
  },
  {
    id: 'aat-02',
    category: 'aatmasamman',
    suggestedTemplate: 'torn_blush',
    text: 'मेरा मिज़ाज थोड़ा सीधा ज़रूर है,\nपर मैं हर किसी की पसंद बनने के लिए\nख़ुद को नहीं बदलता।',
    caption: 'असली होना सबसे बड़ी ख़ूबसूरती है। जिसे आप वैसे पसंद हैं जैसे आप हैं, वही आपका अपना है।',
    hashtags: '#aatmasamman #beyourself #selfrespect #hindiquotes #attitude #prernareels #shayari #real #selfworth #thoughts',
  },
  {
    id: 'aat-03',
    category: 'aatmasamman',
    suggestedTemplate: 'vintage_scroll',
    text: 'दूसरों की तारीफ़ की भूख मत रखो,\nख़ुद की नज़रों में सही रहना\nसबसे बड़ा सम्मान है।',
    caption: 'दुनिया की राय रोज़ बदलती है। अगर आपका ज़मीर साफ़ है और मेहनत सच्ची है, तो आप पहले ही ऊँचे हैं।',
    hashtags: '#selfrespect #aatmasamman #integrity #hindiquotes #wisdom #prernareels #motivation #lifequotes #kavita #truth',
  },
  {
    id: 'aat-04',
    category: 'aatmasamman',
    suggestedTemplate: 'moody_twilight',
    text: 'न मैं किसी से कम हूँ,\nन किसी की तरह बनने की दौड़ में हूँ,\nमेरी कहानी मेरी अपनी रफ़्तार से चलेगी।',
    caption: 'तुलना करना अपनी ख़ुशी छीन लेने का सबसे आसान तरीका है। अपनी रफ़्तार और अपने सफ़र पर गर्व करें।',
    hashtags: '#aatmasamman #nocomparison #selfworth #hindimotivation #safar #prernareels #confidence #hindiquotes #growth #mindset',
  },
  {
    id: 'aat-05',
    category: 'aatmasamman',
    suggestedTemplate: 'scrapbook_floral',
    text: 'इज़्ज़त मांगकर नहीं मिलती,\nवो अपने किरदार और सही वक़्त पर\n“ना” कहने की हिम्मत से मिलती है।',
    caption: 'सीमाएं तय करना स्वार्थ नहीं, आत्मसम्मान की निशानी है। कभी-कभी एक शांतिपूर्ण "ना" आपका पूरा सुकून बचा लेता है।',
    hashtags: '#boundaries #selfrespect #aatmasamman #hindiquotes #strength #prernareels #wisdom #maturity #lifequotes #thoughts',
  },
  {
    id: 'aat-06',
    category: 'aatmasamman',
    suggestedTemplate: 'minimal_ivory',
    text: 'अब किसी को रोकने की आदत नहीं रही,\nजो साथ चलना चाहता है वो रास्ता पूछेगा,\nबहाने नहीं बनाएगा।',
    caption: 'रिश्ते और दोस्ती दोनों तरफ़ से निभाई जाती है। अपनी ऊर्जा वहीं लगाएं जहाँ सच्चा सम्मान मिले।',
    hashtags: '#selfrespect #relationships #aatmasamman #hindiquotes #shayari #prernareels #truth #worth #peace #zindagi',
  },
  {
    id: 'aat-07',
    category: 'aatmasamman',
    suggestedTemplate: 'torn_blush',
    text: 'जब तुम अपनी क़द्र ख़ुद करना सीख जाओ,\nतो दुनिया भी अपना लहज़ा\nबदल देती है।',
    caption: 'लोग आपको वैसे ही ट्रीट करते हैं जैसा आप उन्हें इजाज़त देते हैं। आज से ख़ुद के साथ नरम और सम्मानित व्यवहार शुरू करें।',
    hashtags: '#selfworth #aatmasamman #selflove #hindimotivation #hindiquotes #prernareels #confidence #growth #healing #poetry',
  },
  {
    id: 'aat-08',
    category: 'aatmasamman',
    suggestedTemplate: 'vintage_scroll',
    text: 'मैं बुरा नहीं, बस थोड़ा साफ़ बोलता हूँ,\nऔर झूठी मुस्कान के बजाय\nसच्ची दूरी पसंद करता हूँ।',
    caption: 'मीठे झूठ से कड़वा सच कहीं बेहतर होता है। जो लोग आपके सीधेपन की क़द्र करें, बस उन्हीं को पास रखिए।',
    hashtags: '#real #aatmasamman #selfrespect #hindishayari #truth #prernareels #shayari #zindagi #honesty #thoughts',
  },

  // Nazm & Ehsaas (Gulzar-style literary imagery)
  {
    id: 'naz-01',
    category: 'nazm',
    suggestedTemplate: 'vintage_scroll',
    text: 'शाम की चाय और तुम्हारी यादों में\nबस इतना सा फ़र्क़ है,\nचाय ठंडी हो जाती है… यादें नहीं।',
    caption: 'कुछ शामें ख़ाली कमरों में भी भरी-भरी लगती हैं। ये नज़्म उन सबके नाम जिनकी चाय अक्सर बातों में नहीं, यादों में ठंडी हो जाती है।',
    hashtags: '#nazm #gulzar #kavita #chai #hindipoetry #shayari #prernareels #ehsaas #sukoon #urdupoetry',
  },
  {
    id: 'naz-02',
    category: 'nazm',
    suggestedTemplate: 'scrapbook_floral',
    text: 'काग़ज़ के फूलों में ख़ुशबू नहीं होती,\nवैसे ही दिखावे के रिश्तों में\nसुकून नहीं मिलता।',
    caption: 'सादगी में जो मिठास है, वो किसी सजावट में नहीं। अपनी ज़िंदगी को सच्चे लोगों और साफ़ भावनाओं से सजाइए।',
    hashtags: '#nazm #kavita #hindipoetry #gulzar #sukoon #ehsaas #prernareels #shayari #truth #simplicity',
  },
  {
    id: 'naz-03',
    category: 'nazm',
    suggestedTemplate: 'moody_twilight',
    text: 'चाँद भी आधा अच्छा लगता है,\nज़िंदगी की तरह —\nपूरा होना हर बार ज़रूरी नहीं होता।',
    caption: 'ख़ुद की अधूरी चीज़ों से नफ़रत मत कीजिए। यही अधूरापन हमें खूबसूरत और इंसान बनाता है।',
    hashtags: '#nazm #moon #poetry #hindipoetry #gulzar #kavita #prernareels #sukoon #ehsaas #nightquotes',
  },
  {
    id: 'naz-04',
    category: 'nazm',
    suggestedTemplate: 'torn_blush',
    text: 'बारिश की बूँदों ने चुपके से कहा,\nज़्यादा भारी हो जाओ\nतो बरस जाना ही ठीक रहता है।',
    caption: 'अंदर सब कुछ दबाए रखने से मन भारी हो जाता है। कभी-कभी किसी भरोसेमंद के सामने या काग़ज़ पर हल्का हो लेना चाहिए।',
    hashtags: '#barish #nazm #kavita #hindipoetry #healing #ehsaas #prernareels #shayari #gulzar #sukoon',
  },
  {
    id: 'naz-05',
    category: 'nazm',
    suggestedTemplate: 'minimal_ivory',
    text: 'वक़्त ने हर ज़ख़्म पर धूल डाल दी,\nबस कभी पुरानी गली से गुज़रो तो\nसब ताज़ा हो जाता है।',
    caption: 'जगहें कभी नहीं बदलतीं, बस उनमें रहने वाले एहसास बदल जाते हैं। कौन सी जगह आपको सबसे ज़्यादा याद आती है?',
    hashtags: '#memories #nazm #gulzar #hindipoetry #kavita #ehsaas #prernareels #shayari #nostalgia #poetry',
  },
  {
    id: 'naz-06',
    category: 'nazm',
    suggestedTemplate: 'vintage_scroll',
    text: 'एक डायरी के कोने में\nहमने वो सारी बातें लिखी हैं,\nजो किसी को कह न सके।',
    caption: 'जब कोई सुनने वाला न हो, तो एक पन्ना और एक कलम सबसे अच्छे दोस्त बन जाते हैं। लिखते रहिए, हल्के होते रहिए।',
    hashtags: '#diary #nazm #kavita #hindipoetry #writing #ehsaas #prernareels #shayari #poetrycommunity #sukoon',
  },
  {
    id: 'naz-07',
    category: 'nazm',
    suggestedTemplate: 'scrapbook_floral',
    text: 'धूप थोड़ी देर के लिए ही सही,\nमगर आँगन में उतर आए तो\nपूरा घर मुस्कुरा उठता है।',
    caption: 'बड़ी ख़ुशियों के इंतज़ार में छोटी धूप जैसी ख़ुशियों को मत भूलिए। आज की आपकी सबसे छोटी ख़ुशी क्या रही?',
    hashtags: '#nazm #gratitude #sukoon #hindipoetry #kavita #ehsaas #prernareels #happiness #gulzar #poetry',
  },
  {
    id: 'naz-08',
    category: 'nazm',
    suggestedTemplate: 'moody_twilight',
    text: 'कुछ लोग किताबों जैसे होते हैं,\nजितनी बार पढ़ो,\nहर बार एक नया मतलब निकल आता है।',
    caption: 'अच्छे इंसान और अच्छी किताबें कभी पुरानी नहीं होतीं। अपनी पसंदीदा किताब या दोस्त को याद करें।',
    hashtags: '#nazm #books #hindipoetry #kavita #gulzar #ehsaas #prernareels #shayari #thoughts #deepquotes',
  },
];

export const DAILY_POST_SLOTS = [
  { index: 0, time: '08:30 AM', label: 'Morning', category: 'motivation' },
  { index: 1, time: '01:00 PM', label: 'Afternoon', category: 'zindagi' },
  { index: 2, time: '06:30 PM', label: 'Evening', category: 'nazm' },
  { index: 3, time: '09:30 PM', label: 'Night', category: 'dil' },
];

export const CAPTION_STYLES = [
  { id: 'story', label: 'Story + Question' },
  { id: 'punchy', label: 'Short + Save CTA' },
  { id: 'hinglish', label: 'Hinglish + Share' },
  { id: 'poetic', label: 'Emoji Comment CTA' },
];

export function generateSmartCaption(text, category = 'zindagi') {
  const firstLine = text.split('\n')[0]?.trim() || 'यह विचार';
  const prompts = {
    motivation: 'अगर यह बात आपके सफ़र से जुड़ती है, तो इसे सेव करें और आज का अपना लक्ष्य कमेंट में लिखें।',
    dil: 'हर कोई इसे शब्दों में नहीं कह पाता। अगर ये बात दिल को छू गई हो, तो कमेंट में "❤️" छोड़ें।',
    khamoshi: 'कई बार ख़ामोशी ही सबसे गहरा जवाब होती है। आप इस बात से सहमत हैं तो सेव और शेयर करें।',
    zindagi: 'ज़िंदगी का सबसे सच्चा सबक़ अक्सर वक़्त ही सिखाता है। इस पोस्ट को अपने करीबी दोस्त को भेजें।',
    aatmasamman: 'आत्मसम्मान से बड़ा कुछ नहीं। ख़ुद की क़द्र हमेशा पहले रखें — सहमत हैं तो "💯" लिखें।',
    nazm: 'कुछ अल्फ़ाज़ देर तक मन में ठहर जाते हैं। अगर सुकून मिला हो, तो इस नज़्म को सेव ज़रूर करें।',
  };
  return `${firstLine}...\n\n${prompts[category] || prompts.zindagi}`;
}

export function generateCaptionVariant(text, category = 'zindagi', styleIdx = 0, handle = '@mystudio', language = 'hi') {
  const firstLine = text.split('\n')[0]?.trim() || (language === 'en' ? 'Today’s thought' : 'आज की बात');
  const brandTag = handle || '@mystudio';

  if (language === 'en') {
    const enVariants = {
      motivation: [
        `${firstLine}…\n\nMost people quit right before the shift happens. Stay consistent today — quiet effort compounds.\n\nType "YES" if you needed this reminder.`,
        `Pause and read that again ✍️\n\nSave this post for days when your energy feels low.\nFollow ${brandTag} for daily clarity & motivation.`,
        `Success isn’t loud. It’s built in quiet mornings and consistent habits. Share this with someone chasing a big goal!`,
        `${firstLine}…\n\nDrop a "🔥" if you’re staying focused this week.`,
      ],
      dil: [
        `${firstLine}…\n\nSome feelings are never spoken out loud, yet they stay with us the longest.\n\nCan you relate? Share in the comments.`,
        `Words straight from the heart 🤍\n\nSave this if it resonated and follow ${brandTag}.`,
        `The right people understand even the silence between your words. Send this to someone who gets you.`,
        `A quiet truth someone needed to hear today…\n\nLeave a "❤️" if this touched your heart.`,
      ],
      khamoshi: [
        `${firstLine}…\n\nOften the calmest souls carry the deepest battles. Check in on yourself today.\n\nDo you agree?`,
        `For everyone finding peace in silence 🌙\n\nSave this for late-night reading. Follow ${brandTag}.`,
        `Sometimes silence is the strongest answer. Protecting your peace is never selfish.`,
        `Silence speaks volumes when someone truly listens…\n\nDrop a "🌙" if you feel this.`,
      ],
      zindagi: [
        `${firstLine}…\n\nLife teaches more through experience than any book ever could. Every chapter brings wisdom.\n\nWhat’s one lesson life taught you recently?`,
        `A simple truth about life — save this 📌\n\nJoin ${brandTag} for daily reflections.`,
        `Less expectation, more peace. Share this with a close friend today.`,
        `${firstLine}…\n\nDrop a "💯" if you agree.`,
      ],
      aatmasamman: [
        `${firstLine}…\n\nLove and connection matter, but never at the cost of your self-respect. Know your worth first.\n\nType "YES" if you stand by this.`,
        `Know your value before asking the world to see it 👑\n\nSave this reminder and follow ${brandTag}.`,
        `Walking away from where you aren’t valued is maturity, not pride.`,
        `Stop over-explaining yourself to people committed to misunderstanding you…\n\nDrop a "💯" below.`,
      ],
      nazm: [
        `${firstLine}…\n\nSome lines linger like evening light. Read slowly and let it settle.\n\nWhich memory feels timeless to you?`,
        `Poetry for a calm mind ✒️\n\nSave this verse and follow ${brandTag} for more.`,
        `Simple words, deep meaning. Share this on your story if it brought you peace.`,
        `${firstLine}…\n\nLeave a "🤍" if this brought calm to your day.`,
      ],
    };
    const list = enVariants[category] || enVariants.zindagi;
    return list[Math.abs(styleIdx) % list.length];
  }

  const variants = {
    motivation: [
      `${firstLine}…\n\nज़्यादातर लोग हार इसलिए मान लेते हैं क्योंकि नतीजे तुरंत नहीं दिखते। बस आज का दिन पूरी ईमानदारी से गुज़ारिए — आपका कल बदल रहा है।\n\nक्या आप आज के लिए तैयार हैं? कमेंट में "YES" लिखें।`,
      `थोड़ा रुकिए और इसे दोबारा पढ़िए ✍️\n\nये पोस्ट तब काम आएगा जब हिम्मत कम लगे — इसे अभी सेव कर लें।\nरोज़ नई प्रेरणा के लिए फ़ॉलो करें ${brandTag}`,
      `Jo log chupchap mehnat karte hain, ek din unka waqt sabko jawab deta hai. Agar ye line pasand aayi ho toh apne us dost ko share karo jise aaj thoda push chahiye!`,
      `${firstLine}…\n\nअगर इस लाइन ने थोड़ी भी ऊर्जा दी हो, तो कमेंट में "🔥" या "💫" ज़रूर छोड़ें।`,
    ],
    dil: [
      `${firstLine}…\n\nकुछ बातें हम किसी से कह नहीं पाते, बस दिल के एक कोने में रख लेते हैं और मुस्कुराते रहते हैं।\n\nक्या आपके साथ भी ऐसा हुआ है? कमेंट में बताएं।`,
      `जो बात दिल से निकलती है, वो सीधे दिल तक पहुँचती है 🤍\n\nअच्छा लगा हो तो इसे सेव करें और ${brandTag} को फ़ॉलो करें।`,
      `Sach kaha na? Har koi samajhne wala nahi hota, aur jo samajhte hain wo bina kahe khamoshi padh lete hain. Share karo kisi apne ke saath.`,
      `एक सच्ची बात जो शायद आज किसी को सुनने की ज़रूरत थी…\n\nमहसूस हुआ हो तो कमेंट में "❤️" लिखें।`,
    ],
    khamoshi: [
      `${firstLine}…\n\nअक्सर सबसे शांत लोग अपने अंदर सबसे बड़ी लड़ाई लड़ रहे होते हैं। थोड़ा वक़्त निकालकर ख़ुद का हाल भी पूछ लिया कीजिए।\n\nसहमत हैं? कमेंट में अपनी राय लिखें।`,
      `भीड़ में भी ख़ामोशी ढूँढ़ने वालों के लिए 🌙\n\nइस पोस्ट को सेव रखें — रात को दोबारा पढ़ना। फ़ॉलो करें ${brandTag}`,
      `Kabhi kabhi chup rehna hi sabse behtar jawab hota hai. Safaiyan dene se sukoon kam hota hai. Relate karte ho toh save aur share zaroor karo.`,
      `ख़ामोशी बोलती बहुत है, बस सुनने वाला चाहिए…\n\nअगर दिल को छुआ हो तो कमेंट में "🌙" भेजें।`,
    ],
    zindagi: [
      `${firstLine}…\n\nवक़्त के साथ समझ आ ही जाता है कि ज़िंदगी किताबों से ज़्यादा तजुर्बों से सिखाती है। हर दौर एक नया सबक़ लेकर आता है।\n\nआपकी ज़िंदगी का सबसे बड़ा सबक़ क्या रहा?`,
      `ज़िंदगी का एक सीधा सच — इसे अभी सेव कर लें 📌\n\nरोज़ सच्ची और गहरी बातों के लिए जुड़िए ${brandTag} से।`,
      `Simple si baat hai: jitni kam expectations, utna zyada sukoon. Is post ko apne close friend ya story par share karo.`,
      `${firstLine}…\n\nअगर बात सच लगी हो तो कमेंट में "💯" ज़रूर लिखें।`,
    ],
    aatmasamman: [
      `${firstLine}…\n\nप्यार, दोस्ती और रिश्ते सब ज़रूरी हैं — लेकिन कभी भी अपने आत्मसम्मान की क़ीमत पर नहीं। ख़ुद की क़द्र पहले करना सीखिए।\n\nसहमत हैं? कमेंट में "YES" लिखें।`,
      `अपनी क़ीमत ख़ुद पहचानो, दुनिया बाद में मानेगी 👑\n\nइसे सेव करके रखें और फ़ॉलो करें ${brandTag}`,
      `Self-respect se bada kuch nahi hota. Jahan izzat na mile wahan se chupchap aage badhna hi maturity hai. Tag karo someone who needs this reminder.`,
      `अब हर किसी को सफ़ाई देना बंद करो…\n\nअगर सहमत हैं तो कमेंट में "💯" छोड़ें।`,
    ],
    nazm: [
      `${firstLine}…\n\nकुछ शामें और कुछ अल्फ़ाज़ देर तक मन में ठहर जाते हैं। चाय की तरह धीरे-धीरे पढ़िए और सुकून महसूस कीजिए।\n\nऐसी कौन सी याद है जो आज भी ताज़ा है?`,
      `अल्फ़ाज़ जो काग़ज़ पर उतरकर सुकून बन जाएं ✒️\n\nइस नज़्म को सेव करें और रोज़ ऐसी कविता के लिए जुड़ें ${brandTag}`,
      `Kuch baatein shayarana hi achhi lagti hain — seedhi bhi aur gehri bhi. Agar sukoon mila ho toh story par lagao ya kisi khaas ko bhejo.`,
      `${firstLine}…\n\nअगर इस नज़्म ने मन शांत किया हो, तो कमेंट में "🤍" लिखें।`,
    ],
  };

  const list = variants[category] || variants.zindagi;
  return list[Math.abs(styleIdx) % list.length];
}

const EXTRA_GROWTH_TAGS = [
  '#hindithoughts',
  '#instashayari',
  '#hindiwriters',
  '#suvichar',
  '#hindipoems',
  '#dailyquotes',
  '#truelines',
  '#deepthoughts',
  '#explorepage',
  '#reelsindia',
  '#shayarioftheday',
  '#hindistatus',
  '#hearttouching',
  '#zindagikibaatein',
  '#feelingsquote',
];

const EXTRA_ENGLISH_TAGS = [
  '#dailyquotes',
  '#mindset',
  '#selfgrowth',
  '#deepthoughts',
  '#lifequotes',
  '#quoteoftheday',
  '#positivevibes',
  '#wisdom',
  '#selfrespect',
  '#innerpeace',
  '#motivationdaily',
  '#poetrycommunity',
];

export const ENGLISH_QUOTES = [
  {
    id: 'en-mot-01',
    category: 'motivation',
    suggestedTemplate: 'moody_twilight',
    text: 'Walking alone builds a different kind of strength;\nwhen nobody claps for you,\nyour own discipline becomes the engine.',
    caption: 'Keep building in silence. Your future self is watching.',
    hashtags: '#motivation #discipline #mindset #selfgrowth #dailyquotes',
  },
  {
    id: 'en-mot-02',
    category: 'motivation',
    suggestedTemplate: 'minimal_ivory',
    text: 'Time doesn’t change things on its own;\nquiet, consistent effort every single morning\nrewrites your entire story.',
    caption: 'Small steps every day add up faster than you think.',
    hashtags: '#consistency #morningmotivation #successmindset #dailyquotes',
  },
  {
    id: 'en-dil-01',
    category: 'dil',
    suggestedTemplate: 'torn_blush',
    text: 'Some conversations never happen out loud,\nyet they echo in the heart\nfor years.',
    caption: 'Tag or share with someone who understands your silence.',
    hashtags: '#feelings #heartfelt #deepquotes #poetry #emotions',
  },
  {
    id: 'en-kha-01',
    category: 'khamoshi',
    suggestedTemplate: 'scrapbook_floral',
    text: 'Peace begins the moment you stop\nexplaining your heart to people\nwho only listen to reply.',
    caption: 'Protect your peace. Not everything deserves a reaction.',
    hashtags: '#innerpeace #silence #calm #mindfulness #lifequotes',
  },
  {
    id: 'en-zin-01',
    category: 'zindagi',
    suggestedTemplate: 'vintage_scroll',
    text: 'Life rarely gives us what we plan;\nit gives us what we need\nto finally become who we are.',
    caption: 'Trust the timing of your journey.',
    hashtags: '#lifequotes #wisdom #journey #perspective #thoughts',
  },
  {
    id: 'en-aat-01',
    category: 'aatmasamman',
    suggestedTemplate: 'minimal_ivory',
    text: 'Never shrink your worth\nto fit inside spaces\nthat cannot hold your growth.',
    caption: 'Self-respect always comes first.',
    hashtags: '#selfrespect #selfworth #boundaries #growthmindset',
  },
  {
    id: 'en-naz-01',
    category: 'nazm',
    suggestedTemplate: 'torn_blush',
    text: 'Like rain on an old windowpane,\nsome memories arrive softly\nand stay until morning.',
    caption: 'A quiet verse for your evening.',
    hashtags: '#poetry #verse #eveningthoughts #writersofinstagram',
  },
  {
    id: 'en-mot-03',
    category: 'motivation',
    suggestedTemplate: 'vintage_scroll',
    text: 'What feels heavy today\nis quietly shaping the courage\nyou will need tomorrow.',
    caption: 'Keep going — you are stronger than you know.',
    hashtags: '#resilience #courage #motivation #keepgoing #dailyquotes',
  },
];

export function rotateHashtags(category = 'zindagi', handle = '@mystudio', seed = 0, language = 'hi') {
  const cleanHandle = String(handle || 'mystudio').replace(/[^a-z0-9_]/gi, '').toLowerCase() || 'mystudio';
  const brandTag = `#${cleanHandle}`;
  const isPrerna = cleanHandle === 'prernareels';

  if (language === 'en') {
    const merged = [brandTag, '#quotes', '#dailyinspiration'];
    for (let i = 0; i < EXTRA_ENGLISH_TAGS.length; i++) {
      const t = EXTRA_ENGLISH_TAGS[(i + seed * 2) % EXTRA_ENGLISH_TAGS.length];
      if (!merged.includes(t)) merged.push(t);
      if (merged.length >= 10) break;
    }
    return merged.join(' ');
  }

  const catTags = (CATEGORY_HASHTAGS[category] || CATEGORY_HASHTAGS.zindagi)
    .split(/\s+/)
    .map((t) => t.trim().toLowerCase())
    .filter((t) => t.startsWith('#') && (isPrerna || t !== '#prernareels') && t !== brandTag);

  const rotatedExtra = [];
  for (let i = 0; i < EXTRA_GROWTH_TAGS.length; i++) {
    rotatedExtra.push(EXTRA_GROWTH_TAGS[(i + seed * 3) % EXTRA_GROWTH_TAGS.length]);
  }

  const merged = [brandTag, '#shayari', '#hindiquotes'];
  for (const tag of [...catTags.slice(seed % Math.max(1, catTags.length)), ...catTags, ...rotatedExtra]) {
    if (!merged.includes(tag)) merged.push(tag);
    if (merged.length >= 11) break;
  }
  return merged.join(' ');
}

