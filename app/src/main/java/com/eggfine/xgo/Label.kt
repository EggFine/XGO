package com.eggfine.xgo

/** X and XGO have separate resource namespaces. These short labels are used
 * in both processes, always with the displaying context's locale. */
internal enum class Label(
    val en: String, val zh: String, val ja: String, val ko: String,
    val de: String, val fr: String, val ar: String,
) {
    FEATURES("Features", "功能", "機能", "기능", "Funktionen", "Fonctions", "الميزات"),
    BAR("Bottom bar", "底栏", "下部バー", "하단 바", "Untere Leiste", "Barre du bas", "الشريط السفلي"),
    DRAWER("Sidebar", "侧栏", "サイドバー", "사이드바", "Seitenleiste", "Menu latéral", "الشريط الجانبي"),
    SEARCH("Search", "搜索", "検索", "검색", "Suche", "Recherche", "البحث"),
    ME("Me", "我", "自分", "나", "Ich", "Moi", "أنا"),
    FEED("Home feed", "首页信息流", "ホームの表示", "홈 피드", "Startseiten-Feed", "Fil d’accueil", "موجز الرئيسية"),
    ORIGINAL("Original", "原版布局", "標準", "기본", "Original", "Par défaut", "التخطيط الأصلي"),
    GRID("Two columns", "双列浏览", "2 列表示", "두 열 보기", "Zwei Spalten", "Deux colonnes", "عمودان"),
    READER("Reading cards", "卡片阅读", "カード表示", "카드로 읽기", "Lesekarten", "Cartes de lecture", "بطاقات القراءة"),
    PAGES("Swipe by post", "沉浸翻页", "1 件ずつ表示", "한 번에 한 게시물", "Beitragsweise", "Un post par écran", "منشور لكل شاشة"),
    CHANGES("Changes", "已修改", "変更済み", "변경 사항", "Änderungen", "Modifications", "التغييرات"),
    HOME("Home", "首页", "ホーム", "홈", "Startseite", "Accueil", "الرئيسية"),
    POST("New post", "发帖", "ポストする", "게시하기", "Neuer Post", "Nouveau post", "منشور جديد"),
    CENTER("Center the post button", "发帖按钮居中", "投稿ボタンを中央に配置", "게시 버튼 가운데 배치", "Post-Button zentrieren", "Centrer le bouton de publication", "توسيط زر النشر"),
    NOTIFICATIONS("Notifications", "通知", "通知", "알림", "Mitteilungen", "Notifications", "الإشعارات"),
    MESSAGES("Messages", "私信", "メッセージ", "쪽지", "Nachrichten", "Messages", "الرسائل"),
    GROK("Grok", "Grok", "Grok", "Grok", "Grok", "Grok", "Grok"),
    TOP_SEARCH("Search at the top", "顶部搜索框", "上部の検索欄", "상단 검색창", "Suchfeld oben", "Recherche en haut", "البحث في الأعلى"),
    EXPLORE("Explore", "热点", "トレンド", "트렌드", "Trends", "Tendances", "المواضيع الرائجة"),
    RECENT("Search history", "历史记录", "検索履歴", "검색 기록", "Suchverlauf", "Historique de recherche", "سجل البحث"),
    DIRECT("Direct search", "直接搜索", "直接検索", "바로 검색", "Direktsuche", "Recherche directe", "البحث المباشر"),
    SHOW_ME("Show Me in the bottom bar", "在底栏显示「我」", "下部バーに「自分」を表示", "하단 바에 ‘나’ 표시", "„Ich“ in der unteren Leiste", "Afficher « Moi » en bas", "إظهار «أنا» في الشريط السفلي"),
    PROFILE("Profile", "个人资料", "プロフィール", "프로필", "Profil", "Profil", "الملف الشخصي"),
    PREMIUM("Premium", "Premium", "プレミアム", "프리미엄", "Premium", "Premium", "Premium"),
    CALLS("Calls", "通话", "通話", "통화", "Anrufe", "Appels", "المكالمات"),
    COMMUNITIES("Communities", "社群", "コミュニティ", "커뮤니티", "Communitys", "Communautés", "المجتمعات"),
    HISTORY("History", "历史", "履歴", "기록", "Verlauf", "Historique", "السجل"),
    LISTS("Lists", "列表", "リスト", "리스트", "Listen", "Listes", "القوائم"),
    SPACES("Spaces", "空间", "スペース", "스페이스", "Spaces", "Spaces", "المساحات"),
    STUDIO("Creator Studio", "创作者工作室", "クリエイタースタジオ", "크리에이터 스튜디오", "Creator Studio", "Studio de création", "استوديو المبدعين"),
    GROK_BOT("Grok Bot", "Grok Bot", "Grok Bot", "Grok Bot", "Grok Bot", "Grok Bot", "Grok Bot"),
    SETTINGS("Settings and privacy", "设置和隐私", "設定とプライバシー", "설정 및 개인정보", "Einstellungen und Datenschutz", "Paramètres et confidentialité", "الإعدادات والخصوصية"),
    HELP("Help Center", "帮助中心", "ヘルプセンター", "고객센터", "Hilfe-Center", "Centre d’assistance", "مركز المساعدة"),
    THEME("Display", "主题外观", "表示設定", "화면 표시", "Anzeige", "Affichage", "العرض"),
    ARTICLES("Articles", "文章", "記事", "아티클", "Artikel", "Articles", "المقالات"),
    NOTES("Community Notes", "社群附注", "コミュニティノート", "커뮤니티 노트", "Community Notes", "Notes de la Communauté", "ملاحظات المجتمع"),
    SPORTS("Sports", "体育", "スポーツ", "스포츠", "Sport", "Sports", "الرياضة"),
    ANALYTICS("Analytics", "数据分析", "アナリティクス", "애널리틱스", "Statistiken", "Statistiques", "التحليلات"),
    REQUESTS("Follow requests", "关注请求", "フォローリクエスト", "팔로우 요청", "Follower-Anfragen", "Demandes d’abonnement", "طلبات المتابعة"),
    MONETIZATION("Monetization", "创收", "収益化", "수익 창출", "Monetarisierung", "Monétisation", "تحقيق الأرباح"),
    OFFLINE("Offline", "离线内容", "オフライン", "오프라인", "Offline", "Hors ligne", "بدون اتصال"),
    BOOST("Boost", "推广", "プロモーション", "홍보", "Bewerben", "Promouvoir", "الترويج"),
    FEEDBACK("Feedback", "反馈", "フィードバック", "의견 보내기", "Feedback", "Commentaires", "الملاحظات"),
    UNREAD("Unread", "未读", "未読", "읽지 않음", "Ungelesen", "Non lu", "غير مقروء"),
    SEARCH_X("Search X", "搜索 X", "Xを検索", "X 검색", "X durchsuchen", "Rechercher sur X", "بحث في X"),
    UNAVAILABLE("Unavailable", "该入口暂不可用", "現在利用できません", "지금은 사용할 수 없습니다", "Zurzeit nicht verfügbar", "Indisponible pour le moment", "غير متاح حاليا"),
    READ_POST("Read full post", "阅读全文", "全文を読む", "전체 글 읽기", "Beitrag lesen", "Lire la suite", "قراءة المنشور"),
    SHOW_ORIGINAL("Original", "显示原文", "原文を表示", "원문 보기", "Original", "Original", "النص الأصلي"),
    SHOW_TRANSLATION("Translation", "显示译文", "訳文を表示", "번역 보기", "Übersetzung", "Traduction", "الترجمة"),
    CLOSE_PREVIEW("Close", "关闭", "閉じる", "닫기", "Schließen", "Fermer", "إغلاق"),
    SHOW_BARS("Show top bar", "显示顶栏", "上部バーを表示", "상단 바 표시", "Kopfleiste anzeigen", "Afficher la barre du haut", "إظهار الشريط العلوي"),
    HIDE_BARS("Hide top bar", "收起顶栏", "上部バーを隠す", "상단 바 숨기기", "Kopfleiste ausblenden", "Masquer la barre du haut", "إخفاء الشريط العلوي"),
    SPONSORED("Ad", "广告", "広告", "광고", "Anzeige", "Publicité", "إعلان"),
    LEARN_MORE("Learn more", "了解更多", "詳細を見る", "자세히 보기", "Mehr erfahren", "En savoir plus", "معرفة المزيد"),
    QUOTED("Quoted post", "引用帖", "引用ポスト", "인용 게시물", "Zitierter Beitrag", "Post cité", "منشور مقتبس"),
    MEDIA_POST("Media", "媒体", "メディア", "미디어", "Medien", "Médias", "وسائط"),
    ARTICLE("Article", "文章", "記事", "아티클", "Artikel", "Article", "مقال"),
    VIDEO_SAMPLE("Video preview", "视频预览", "動画プレビュー", "동영상 미리보기", "Videovorschau", "Aperçu vidéo", "معاينة الفيديو"),
    HIDE_OVERLAY("Hide video overlay", "隐藏视频文案和互动栏", "動画の表示を隠す", "동영상 정보 숨기기", "Einblendungen ausblenden", "Masquer les infos", "إخفاء تفاصيل الفيديو"),
    SHOW_OVERLAY("Show video overlay", "显示视频文案和互动栏", "動画の表示を戻す", "동영상 정보 표시", "Einblendungen zeigen", "Afficher les infos", "إظهار تفاصيل الفيديو"),
    POST_LIKE("Like", "点赞", "いいね", "마음에 들어요", "Gefällt mir", "J’aime", "إعجاب"),
    POST_REPLY("Post a reply", "写下你的回复", "返信する", "답글 쓰기", "Antworten", "Répondre", "اكتب ردًا"),
    POST_COMMENTS("Replies", "评论", "返信", "답글", "Antworten", "Réponses", "الردود"),
    POST_SAVE("Bookmark", "收藏", "ブックマーク", "북마크", "Lesezeichen", "Enregistrer", "حفظ"),
    POST_SHARE("Share", "分享", "共有", "공유", "Teilen", "Partager", "مشاركة"),
    POST_REPOST("Repost", "转发", "リポスト", "재게시", "Reposten", "Republier", "إعادة نشر"),
    PREVIEW_FULL("Full preview", "全屏预览", "全画面でプレビュー", "전체 화면 미리보기", "Vollbildvorschau", "Plein écran", "معاينة كاملة"),
    SEARCH_ERROR(
        "X could not open this search page. Try again.", "X 暂时无法打开所选搜索页，请重试",
        "検索画面を開けません。もう一度お試しください。", "검색 화면을 열 수 없습니다. 다시 시도하세요.",
        "X konnte die Suchseite nicht öffnen. Bitte erneut versuchen.",
        "X ne peut pas ouvrir cette page de recherche. Réessayez.", "تعذر فتح صفحة البحث في X. حاول مرة أخرى.",
    );

    fun text(language: String): String = when (language) {
        "zh" -> zh
        "ja" -> ja
        "ko" -> ko
        "de" -> de
        "fr" -> fr
        "ar" -> ar
        else -> en
    }

    val searchTerms = listOf(en, zh, ja, ko, de, fr, ar).distinct().joinToString(" ")
}
