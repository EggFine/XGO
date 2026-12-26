package com.eggfine.xgo.feed

internal fun previewPages(posts: List<Post>): List<Post> {
    val first = QuotedPost(91, posts[1].author, "2", posts[1].text.substringAfter('\n'))
    val second = QuotedPost(92, posts[3].author, "0", posts[3].text)
    val image = posts[2].photos.first()
    return listOf(
        posts[2].copy(id = 100L, photos = emptyList(), videoAspect = 9f / 16f,
            details = PostDetails(link = "example.org/lake")),
        posts[0].copy(id = 101L, text = posts[0].text.substringBefore('\n'),
            details = PostDetails(quotes = listOf(first, second), originalText =
                if (posts[0].text.startsWith("How long")) "等一场日落，需要多少耐心？"
                else "How long would you wait for the sunset?")),
        posts[1].copy(id = 102L, text = posts[1].text.substringBefore('\n'),
            details = PostDetails(quotes = listOf(second.copy(photo = image)))),
        posts[3].copy(id = 103L, photos = emptyList(), text = first.text,
            details = PostDetails(attachment = Attachment.CARD, sponsored = true)),
        posts[0].copy(id = 104L,
            details = PostDetails(quotes = listOf(first, second), link = "example.org/notes")),
    )
}

/** No network, identifiers or data from the user's timeline. */
internal fun previewPosts(language: String): List<Post> {
    val lines = when (language) {
        "zh" -> listOf(
            "等一场日落，需要多少耐心？",
            "我在湖边坐了两个小时，天一直是灰的。收好相机准备回去的时候，山那边忽然亮了起来。\n\n先是很细的一条金线，然后是整片水面。船帆往岸边挪了一点，远处的小屋一盏一盏亮起灯。\n\n那段时间我只拍了三张照片。后来再翻相册，最喜欢的还是按下快门之前，那一小段什么也没发生的时间。\n\n回程的车窗里还能看见一小片湖。等我把相机拿出来，窗外已经只剩路灯了。",
            "天黑之前，湖面变了三次颜色",
            "在同一个地方，沿着堤岸走了三个来回。第一张拍下落日，第二张留给远山，最后一张是归航时的月亮。",
            "夏天快要结束了，风里还有海盐的味道。",
            "清晨六点的渡口，只有一条船。",
        )
        "ja" -> listOf("夕暮れをどれだけ待てますか", "湖畔で二時間。カメラをしまった瞬間、山の向こうに細い金色の線が現れ、水面が光に包まれました。\n\n帆が少しずつ岸に近づき、遠くの家に灯りがともりました。", "日暮れまでに湖の色が三度変わった", "同じ岸辺から見た三つの景色。最後の一枚は帰りの月です。", "夏の終わりの潮風", "朝六時の渡し場")
        "ko" -> listOf("노을을 얼마나 기다릴 수 있을까요?", "두 시간 동안 호숫가에 앉아 있었어요. 카메라를 가방에 넣는 순간 산 너머로 가느다란 금빛 선이 떠올랐습니다.\n\n돛단배가 조금씩 다가오고 집마다 불이 하나둘 켜졌어요.", "해 지기 전 세 번 변한 호수의 색", "같은 자리에서 담은 세 장의 사진. 마지막은 돌아오는 길에 본 달이에요.", "여름의 끝에 남은 바다의 향기", "오전 여섯 시 선착장")
        "de" -> listOf("Wie lange wartet man auf das Abendlicht?", "Zwei Stunden saß ich am See. Gerade als ich die Kamera einpackte, erschien hinter dem Berg ein goldener Streifen.\n\nDas Boot kam dem Ufer näher. In den Häusern gingen die ersten Lichter an.", "Drei Farben vor Einbruch der Nacht", "Drei Bilder vom selben Ufer. Auf dem Heimweg kam der Mond heraus.", "Am Ende des Sommers riecht der Wind nach Salz.", "Am Anleger um sechs Uhr morgens")
        "fr" -> listOf("Le temps d’attendre le soleil", "Deux heures au bord du lac. Au moment de ranger mon appareil, un mince filet d’or est apparu derrière la montagne.\n\nLe bateau se rapprochait de la rive. Les maisons s’allumaient une à une.", "Trois couleurs avant la nuit", "Trois images prises depuis la même rive. Sur le chemin du retour, la lune s’est levée.", "Un parfum de sel à la fin de l’été.", "Sur le quai à six heures du matin")
        "ar" -> listOf("كم ننتظر لالتقاط الغروب؟", "جلست ساعتين على ضفة البحيرة. حين وضعت الكاميرا في حقيبتي ظهر خيط رفيع من الذهب خلف الجبل.\n\nاقترب القارب من الشاطئ وأُضيئت البيوت البعيدة واحدًا تلو الآخر.", "تلونت البحيرة ثلاث مرات قبل حلول الليل", "ثلاث صور من الضفة نفسها. في طريق العودة ظهر القمر.", "نسيم البحر في آخر الصيف", "على الرصيف في السادسة صباحًا")
        else -> listOf("How long would you wait for the sunset?", "I sat by the lake for two hours. Just as I put my camera away, a thin line of gold appeared behind the mountain.\n\nThe boat edged towards the shore. One by one the lights came on in the houses across the water.", "Three colors before dark", "Three frames from the same shoreline. The last is the moon coming up on my way home.", "A hint of sea salt at the end of summer.", "The pier at six in the morning")
    }
    val names = if (language == "zh") listOf("小岛来信", "林山", "白昼", "山下有风")
        else listOf("Isla", "Lin", "Noa", "Yuna")
    val handles = listOf("islandpost", "linshore", "noa", "windward")
    return List(8) { i ->
        val text = when (i % 4) {
            0 -> lines[0] + "\n" + lines[1]
            1 -> lines[2] + "\n" + lines[3]
            2 -> lines[4]
            else -> lines[5]
        }
        val gallery = when (i % 4) {
            0 -> emptyList()
            1 -> listOf(0, 1, 3)
            2 -> listOf(2)
            else -> listOf(1)
        }
        Post(i.toLong() + 1, names[i % 4], handles[i % 4], ((i + 1) % 4).toString(),
            1782211800000L - i * 4500000, text, false, gallery.map { Photo(it.toString(), 900, 810, "") },
            mapOf(Action.LIKE to Counter(1130L - i * 137, i % 2 == 0, true),
                Action.REPLY to Counter(106L - i * 12, false, true),
                Action.BOOKMARK to Counter(23L + i, i % 3 == 0, true),
                Action.SHARE to Counter(null, false, true),
                Action.REPOST to Counter(16L + i, false, true)))
    }
}
