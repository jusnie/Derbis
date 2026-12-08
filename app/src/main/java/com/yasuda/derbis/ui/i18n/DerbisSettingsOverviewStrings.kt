package com.yasuda.derbis.ui.i18n

import com.yasuda.derbis.ui.settings.SettingsOverview

/** Ordered as SettingsOverview; use the app's language selection rather than system resources. */
private val settingsOverviewTitles = mapOf(
    "en" to listOf("Playback & Audio", "Appearance", "Downloads & Storage", "Connections", "Backup & Privacy", "App & Support"),
    "it" to listOf("Riproduzione e audio", "Aspetto", "Download e spazio", "Connessioni", "Backup e privacy", "App e assistenza"),
    "es" to listOf("Reproducción y audio", "Apariencia", "Descargas y almacenamiento", "Conexiones", "Copias y privacidad", "App y ayuda"),
    "fr" to listOf("Lecture et audio", "Apparence", "Téléchargements et stockage", "Connexions", "Sauvegarde et confidentialité", "Application et assistance"),
    "de" to listOf("Wiedergabe und Audio", "Darstellung", "Downloads und Speicher", "Verbindungen", "Sicherung und Datenschutz", "App und Hilfe"),
    "pt" to listOf("Reprodução e áudio", "Aparência", "Downloads e armazenamento", "Conexões", "Backup e privacidade", "App e suporte"),
    "nl" to listOf("Afspelen en audio", "Uiterlijk", "Downloads en opslag", "Verbindingen", "Back-up en privacy", "App en ondersteuning"),
    "pl" to listOf("Odtwarzanie i dźwięk", "Wygląd", "Pobieranie i pamięć", "Połączenia", "Kopia i prywatność", "Aplikacja i pomoc"),
    "ro" to listOf("Redare și sunet", "Aspect", "Descărcări și stocare", "Conexiuni", "Copii de siguranță și confidențialitate", "Aplicație și asistență"),
    "el" to listOf("Αναπαραγωγή και ήχος", "Εμφάνιση", "Λήψεις και αποθήκευση", "Συνδέσεις", "Αντίγραφα και απόρρητο", "Εφαρμογή και υποστήριξη"),
    "sv" to listOf("Uppspelning och ljud", "Utseende", "Hämtningar och lagring", "Anslutningar", "Säkerhetskopiering och integritet", "App och support"),
    "da" to listOf("Afspilning og lyd", "Udseende", "Downloads og lager", "Forbindelser", "Sikkerhedskopi og privatliv", "App og support"),
    "cs" to listOf("Přehrávání a zvuk", "Vzhled", "Stahování a úložiště", "Připojení", "Zálohování a soukromí", "Aplikace a podpora"),
    "sk" to listOf("Prehrávanie a zvuk", "Vzhľad", "Sťahovanie a úložisko", "Pripojenia", "Zálohovanie a súkromie", "Aplikácia a podpora"),
    "bn" to listOf("প্লেব্যাক ও অডিও", "চেহারা", "ডাউনলোড ও স্টোরেজ", "সংযোগ", "ব্যাকআপ ও গোপনীয়তা", "অ্যাপ ও সহায়তা"),
    "kk" to listOf("Ойнату және дыбыс", "Көрініс", "Жүктеулер және жад", "Қосылымдар", "Сақтық көшірме және құпиялық", "Қолданба және қолдау"),
    "sr" to listOf("Репродукција и звук", "Изглед", "Преузимања и складиште", "Везе", "Резервне копије и приватност", "Апликација и подршка"),
    "sq" to listOf("Luajtja dhe audio", "Pamja", "Shkarkimet dhe hapësira", "Lidhjet", "Kopjet dhe privatësia", "Aplikacioni dhe ndihma"),
    "hr" to listOf("Reprodukcija i zvuk", "Izgled", "Preuzimanja i pohrana", "Veze", "Sigurnosne kopije i privatnost", "Aplikacija i podrška"),
    "bg" to listOf("Възпроизвеждане и звук", "Външен вид", "Изтегляния и хранилище", "Връзки", "Архивиране и поверителност", "Приложение и помощ"),
    "hu" to listOf("Lejátszás és hang", "Megjelenés", "Letöltések és tárhely", "Kapcsolatok", "Mentés és adatvédelem", "Alkalmazás és súgó"),
    "fi" to listOf("Toisto ja ääni", "Ulkoasu", "Lataukset ja tallennustila", "Yhteydet", "Varmuuskopiointi ja tietosuoja", "Sovellus ja tuki"),
    "et" to listOf("Taasesitus ja heli", "Välimus", "Allalaadimised ja salvestusruum", "Ühendused", "Varundus ja privaatsus", "Rakendus ja abi"),
    "nb" to listOf("Avspilling og lyd", "Utseende", "Nedlastinger og lagring", "Tilkoblinger", "Sikkerhetskopi og personvern", "App og støtte"),
    "ca" to listOf("Reproducció i àudio", "Aparença", "Baixades i emmagatzematge", "Connexions", "Còpies i privadesa", "Aplicació i ajuda"),
    "uk" to listOf("Відтворення й аудіо", "Вигляд", "Завантаження й сховище", "Підключення", "Резервні копії й приватність", "Застосунок і підтримка"),
    "ru" to listOf("Воспроизведение и звук", "Внешний вид", "Загрузки и хранилище", "Подключения", "Резервные копии и приватность", "Приложение и поддержка"),
    "tr" to listOf("Oynatma ve ses", "Görünüm", "İndirmeler ve depolama", "Bağlantılar", "Yedekleme ve gizlilik", "Uygulama ve destek"),
    "ar" to listOf("التشغيل والصوت", "المظهر", "التنزيلات والتخزين", "الاتصالات", "النسخ الاحتياطي والخصوصية", "التطبيق والدعم"),
    "fa" to listOf("پخش و صدا", "ظاهر", "بارگیری‌ها و فضای ذخیره‌سازی", "اتصال‌ها", "پشتیبان‌گیری و حریم خصوصی", "برنامه و پشتیبانی"),
    "zh" to listOf("播放与音频", "外观", "下载与存储", "连接", "备份与隐私", "应用与支持"),
    "zh-Hant" to listOf("播放與音訊", "外觀", "下載與儲存", "連線", "備份與隱私", "應用程式與支援"),
    "ja" to listOf("再生とオーディオ", "外観", "ダウンロードとストレージ", "接続", "バックアップとプライバシー", "アプリとサポート"),
    "ko" to listOf("재생 및 오디오", "모양", "다운로드 및 저장 공간", "연결", "백업 및 개인정보", "앱 및 지원"),
    "hi" to listOf("प्लेबैक और ऑडियो", "रूप", "डाउनलोड और स्टोरेज", "कनेक्शन", "बैकअप और गोपनीयता", "ऐप और सहायता"),
    "id" to listOf("Pemutaran dan audio", "Tampilan", "Unduhan dan penyimpanan", "Koneksi", "Cadangan dan privasi", "Aplikasi dan bantuan"),
    "ms" to listOf("Main balik dan audio", "Rupa", "Muat turun dan storan", "Sambungan", "Sandaran dan privasi", "Aplikasi dan sokongan"),
    "vi" to listOf("Phát nhạc và âm thanh", "Giao diện", "Tải xuống và lưu trữ", "Kết nối", "Sao lưu và quyền riêng tư", "Ứng dụng và hỗ trợ"),
    "th" to listOf("การเล่นและเสียง", "รูปลักษณ์", "ดาวน์โหลดและพื้นที่จัดเก็บ", "การเชื่อมต่อ", "สำรองข้อมูลและความเป็นส่วนตัว", "แอปและความช่วยเหลือ"),
    "fil" to listOf("Playback at Audio", "Itsura", "Mga Download at Storage", "Mga Koneksyon", "Backup at Privacy", "App at Suporta"),
    "he" to listOf("ניגון ושמע", "מראה", "הורדות ואחסון", "חיבורים", "גיבוי ופרטיות", "יישום ותמיכה")
)

internal fun settingsOverviewTitle(section: SettingsOverview, code: String): String =
    (settingsOverviewTitles[code] ?: settingsOverviewTitles.getValue("en"))[section.ordinal]

internal fun settingsOverviewLocalizationCodes(): Set<String> = settingsOverviewTitles.keys

internal fun settingsOverviewIncompleteLocalizationCodes(): Set<String> =
    settingsOverviewTitles.filterValues { titles ->
        titles.size != SettingsOverview.entries.size || titles.any { it.isBlank() }
    }.keys
