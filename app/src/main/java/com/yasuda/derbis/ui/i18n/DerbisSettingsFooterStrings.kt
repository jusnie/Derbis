package com.yasuda.derbis.ui.i18n

private val settingsFooterLegalInformationLabels = mapOf(
    "en" to "Legal information",
    "it" to "Informazioni legali",
    "es" to "Información legal",
    "fr" to "Informations légales",
    "de" to "Rechtliche Informationen",
    "pt" to "Informações legais",
    "nl" to "Juridische informatie",
    "pl" to "Informacje prawne",
    "ro" to "Informații juridice",
    "el" to "Νομικές πληροφορίες",
    "sv" to "Juridisk information",
    "da" to "Juridiske oplysninger",
    "cs" to "Právní informace",
    "sk" to "Právne informácie",
    "bn" to "আইনি তথ্য",
    "kk" to "Құқықтық ақпарат",
    "sr" to "Правне информације",
    "sq" to "Informacione ligjore",
    "hr" to "Pravne informacije",
    "bg" to "Правна информация",
    "hu" to "Jogi információk",
    "fi" to "Oikeudelliset tiedot",
    "et" to "Õiguslik teave",
    "nb" to "Juridisk informasjon",
    "ca" to "Informació legal",
    "uk" to "Правова інформація",
    "ru" to "Правовая информация",
    "tr" to "Yasal bilgiler",
    "ar" to "المعلومات القانونية",
    "fa" to "اطلاعات حقوقی",
    "zh" to "法律信息",
    "zh-Hant" to "法律資訊",
    "ja" to "法的情報",
    "ko" to "법률 정보",
    "hi" to "कानूनी जानकारी",
    "id" to "Informasi hukum",
    "ms" to "Maklumat undang-undang",
    "vi" to "Thông tin pháp lý",
    "th" to "ข้อมูลทางกฎหมาย",
    "fil" to "Legal na impormasyon",
    "he" to "מידע משפטי"
).also { labels ->
    require(labels.keys == supportedLocalizationCodes()) {
        "Invalid settings footer localization coverage: missing=${supportedLocalizationCodes() - labels.keys}, extra=${labels.keys - supportedLocalizationCodes()}"
    }
}

internal fun settingsFooterLegalInformation(code: String): String =
    localizedValueOrEnglish(settingsFooterLegalInformationLabels, code)

internal fun settingsFooterLocalizationCodes(): Set<String> =
    settingsFooterLegalInformationLabels.keys

private val settingsFooterExitApplicationLabels = mapOf(
        "en" to "Exit application", "it" to "Esci dall’app",
        "es" to "Salir de la aplicación", "fr" to "Quitter l’application",
        "de" to "App beenden", "pt" to "Sair da aplicação",
        "nl" to "App afsluiten", "pl" to "Zamknij aplikację",
        "ro" to "Închide aplicația", "el" to "Έξοδος από την εφαρμογή",
        "sv" to "Avsluta appen", "da" to "Afslut appen",
        "cs" to "Ukončit aplikaci", "sk" to "Ukončiť aplikáciu",
        "bn" to "অ্যাপ থেকে বের হন", "kk" to "Қолданбадан шығу",
        "sr" to "Изађи из апликације", "sq" to "Dil nga aplikacioni",
        "hr" to "Izađi iz aplikacije", "bg" to "Изход от приложението",
        "hu" to "Kilépés az alkalmazásból", "fi" to "Sulje sovellus",
        "et" to "Välju rakendusest", "nb" to "Avslutt appen",
        "ca" to "Surt de l’aplicació", "uk" to "Вийти з програми",
        "ru" to "Выйти из приложения", "tr" to "Uygulamadan çık",
        "ar" to "الخروج من التطبيق", "fa" to "خروج از برنامه",
        "zh" to "退出应用", "zh-Hant" to "結束應用程式",
        "ja" to "アプリを終了", "ko" to "앱 종료",
        "hi" to "ऐप से बाहर निकलें", "id" to "Keluar dari aplikasi",
        "ms" to "Keluar aplikasi", "vi" to "Thoát ứng dụng",
        "th" to "ออกจากแอป", "fil" to "Lumabas sa app",
        "he" to "יציאה מהאפליקציה"
)

internal fun settingsFooterExitApplication(code: String): String =
    localizedValueOrEnglish(settingsFooterExitApplicationLabels, code)

private val settingsSaveAutomaticallyLabels = mapOf(
    "en" to "Changes save automatically.",
    "it" to "Le modifiche vengono salvate automaticamente.",
    "es" to "Los cambios se guardan automáticamente.",
    "fr" to "Les modifications sont enregistrées automatiquement.",
    "de" to "Änderungen werden automatisch gespeichert.",
    "pt" to "As alterações são guardadas automaticamente.",
    "nl" to "Wijzigingen worden automatisch opgeslagen.",
    "pl" to "Zmiany zapisują się automatycznie.",
    "ro" to "Modificările se salvează automat.",
    "el" to "Οι αλλαγές αποθηκεύονται αυτόματα.",
    "sv" to "Ändringar sparas automatiskt.",
    "da" to "Ændringer gemmes automatisk.",
    "cs" to "Změny se ukládají automaticky.",
    "sk" to "Zmeny sa ukladajú automaticky.",
    "hr" to "Promjene se spremaju automatski.",
    "sr" to "Промене се чувају аутоматски.",
    "sq" to "Ndryshimet ruhen automatikisht.",
    "bg" to "Промените се запазват автоматично.",
    "hu" to "A módosítások automatikusan mentődnek.",
    "fi" to "Muutokset tallennetaan automaattisesti.",
    "et" to "Muudatused salvestatakse automaatselt.",
    "nb" to "Endringer lagres automatisk.",
    "ca" to "Els canvis es desen automàticament.",
    "uk" to "Зміни зберігаються автоматично.",
    "ru" to "Изменения сохраняются автоматически.",
    "kk" to "Өзгерістер автоматты түрде сақталады.",
    "tr" to "Değişiklikler otomatik olarak kaydedilir.",
    "ar" to "يتم حفظ التغييرات تلقائيًا.",
    "fa" to "تغییرات به‌طور خودکار ذخیره می‌شوند.",
    "zh" to "更改会自动保存。",
    "zh-Hant" to "變更會自動儲存。",
    "ja" to "変更は自動的に保存されます。",
    "ko" to "변경 사항이 자동으로 저장됩니다.",
    "hi" to "परिवर्तन अपने-आप सहेजे जाते हैं।",
    "bn" to "পরিবর্তনগুলি স্বয়ংক্রিয়ভাবে সংরক্ষিত হয়।",
    "id" to "Perubahan tersimpan otomatis.",
    "ms" to "Perubahan disimpan secara automatik.",
    "vi" to "Các thay đổi được lưu tự động.",
    "th" to "การเปลี่ยนแปลงจะถูกบันทึกโดยอัตโนมัติ",
    "fil" to "Awtomatikong nai-save ang mga pagbabago.",
    "he" to "השינויים נשמרים באופן אוטומטי."
).also { labels ->
    require(labels.keys == supportedLocalizationCodes()) {
        "Invalid settings save-automatically localization coverage: missing=${supportedLocalizationCodes() - labels.keys}, extra=${labels.keys - supportedLocalizationCodes()}"
    }
}

internal fun settingsSaveAutomatically(code: String): String =
    localizedValueOrEnglish(settingsSaveAutomaticallyLabels, code)

private val settingsResetLabels = mapOf(
    "en" to "Reset", "it" to "Ripristina", "es" to "Restablecer",
    "fr" to "Réinitialiser", "de" to "Zurücksetzen", "pt" to "Repor",
    "nl" to "Herstellen", "pl" to "Przywróć", "ro" to "Resetare",
    "el" to "Επαναφορά", "sv" to "Återställ", "da" to "Nulstil",
    "cs" to "Obnovit", "sk" to "Obnoviť", "hr" to "Vrati", "sr" to "Ресетуј",
    "sq" to "Rivendos", "bg" to "Възстановяване", "hu" to "Visszaállítás",
    "fi" to "Palauta", "et" to "Lähtesta", "nb" to "Tilbakestill",
    "ca" to "Restableix", "uk" to "Скинути", "ru" to "Сбросить", "kk" to "Қалпына келтіру",
    "tr" to "Sıfırla", "ar" to "إعادة تعيين", "fa" to "بازنشانی",
    "zh" to "重置", "zh-Hant" to "重設", "ja" to "リセット", "ko" to "재설정",
    "hi" to "रीसेट", "bn" to "রিসেট", "id" to "Atur ulang", "ms" to "Tetapkan semula",
    "vi" to "Đặt lại", "th" to "รีเซ็ต", "fil" to "I-reset", "he" to "איפוס"
).also { labels ->
    require(labels.keys == supportedLocalizationCodes()) {
        "Invalid settings reset localization coverage: missing=${supportedLocalizationCodes() - labels.keys}, extra=${labels.keys - supportedLocalizationCodes()}"
    }
}

internal fun settingsResetLabel(code: String): String =
    localizedValueOrEnglish(settingsResetLabels, code)

private val settingsResetDoneLabels = mapOf(
    "en" to "Settings reset", "it" to "Impostazioni ripristinate", "es" to "Ajustes restablecidos",
    "fr" to "Réglages réinitialisés", "de" to "Einstellungen zurückgesetzt", "pt" to "Definições repostas",
    "nl" to "Instellingen hersteld", "pl" to "Przywrócono ustawienia", "ro" to "Setări resetate",
    "el" to "Οι ρυθμίσεις επαναφέρθηκαν", "sv" to "Inställningarna har återställts", "da" to "Indstillinger nulstillet",
    "cs" to "Nastavení byla obnovena", "sk" to "Nastavenia boli obnovené", "hr" to "Postavke su vraćene", "sr" to "Подешавања су ресетована",
    "sq" to "Cilësimet u rivendosën", "bg" to "Настройките са възстановени", "hu" to "Beállítások visszaállítva",
    "fi" to "Asetukset palautettu", "et" to "Seaded lähtestatud", "nb" to "Innstillinger tilbakestilt",
    "ca" to "S'han restablert els ajustos", "uk" to "Налаштування скинуто", "ru" to "Настройки сброшены", "kk" to "Параметрлер қалпына келтірілді",
    "tr" to "Ayarlar sıfırlandı", "ar" to "تمت إعادة تعيين الإعدادات", "fa" to "تنظیمات بازنشانی شد",
    "zh" to "设置已重置", "zh-Hant" to "設定已重設", "ja" to "設定をリセットしました", "ko" to "설정이 재설정되었습니다",
    "hi" to "सेटिंग्स रीसेट हो गईं", "bn" to "সেটিংস রিসেট হয়েছে", "id" to "Setelan diatur ulang", "ms" to "Tetapan ditetapkan semula",
    "vi" to "Đã đặt lại cài đặt", "th" to "รีเซ็ตการตั้งค่าแล้ว", "fil" to "Na-reset ang mga setting", "he" to "ההגדרות אופסו"
).also { labels ->
    require(labels.keys == supportedLocalizationCodes()) {
        "Invalid settings reset-done localization coverage: missing=${supportedLocalizationCodes() - labels.keys}, extra=${labels.keys - supportedLocalizationCodes()}"
    }
}

internal fun settingsResetDone(code: String): String =
    localizedValueOrEnglish(settingsResetDoneLabels, code)
