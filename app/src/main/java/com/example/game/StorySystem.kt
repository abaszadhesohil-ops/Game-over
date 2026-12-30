package com.example.game

class StorySystem(private val data: DataLoader) {

    val loadingTips = listOf(
        "در باران، صداهای پشت در را دست‌کم نگیر.",
        "قبل از تحویل جنس، قانون‌های دفترچه را بخوان.",
        "مغازه‌دار قبلی آقا فرهاد بود... هنوز هم همین‌جاست.",
        "سلامت روان زیر ۵۰ زمزمه می‌آورد و زیر ۳۰ توهم.",
        "پشت مغازه پیشخوان دیده نمی‌شود؛ فقط به صداها گوش کن.",
        "اگر سکه‌ات کم آمد، کامپیوتر اجازه می‌دهد نسیه سفارش بدهی."
    )

    val inspectorQuestions = listOf(
        InspectorQuestion(
            prompt = "سؤال ۱: صاحب قبلی این مغازه که بود؟",
            options = listOf("آقا فرهاد", "خودم", "یک غریبه"),
            correctIndex = 0
        ),
        InspectorQuestion(
            prompt = "سؤال ۲: در شب ششم کدام قانون معتبر است؟",
            options = listOf("فقط قانون‌های مهردار", "قانون‌های بی‌مهر", "هیچ‌کدام"),
            correctIndex = 0
        ),
        InspectorQuestion(
            prompt = "سؤال ۳: آیا امضای تو قبلاً روی رسید شیشه‌ی سیاه بوده؟",
            options = listOf("شاید... یادم نیست", "نه، دروغ است", "مغازه وجود ندارد"),
            correctIndex = 0
        )
    )

    val locationAmbientEvents = mapOf(
        ShopZone.COUNTER to listOf(
            "زنگ برنجی بدون دست زدن آرام لرزید.",
            "صندوق قدیمی خودبه‌خود نیم‌وجب باز شد."
        ),
        ShopZone.ENTRANCE to listOf(
            "سایه‌ای بلند پشت شیشه‌ی خیس ایستاد و محو شد.",
            "تابلوی نئون برای لحظه‌ای چشمک زد و خاموش شد."
        ),
        ShopZone.HALLWAY to listOf(
            "یکی از عکس‌های قدیمی روی دیوار آرام کج شد.",
            "تخته‌ی کف راهرو زیر پای نامرئی جیرجیر کرد."
        ),
        ShopZone.STORAGE to listOf(
            "صفحه‌ی سبز کامپیوتر بی‌صدا روشن شد.",
            "قوطی‌ای از گوشه‌ی انبار به زمین افتاد."
        ),
        ShopZone.FRIDGE to listOf(
            "بخار سرد روی شیشه‌ی یخچال رد انگشت کشید.",
            "چراغ آبی یخچال یک بار خاموش و روشن شد."
        ),
        ShopZone.SHELVES to listOf(
            "قوطی کنسروی روی قفسه‌ی وسط تکان خورد.",
            "صدای خش‌خش نمک از بالای قفسه شنیده شد."
        ),
        ShopZone.BASEMENT to listOf(
            "لوله‌های تپنده مثل قلب یک موجود نفس کشیدند.",
            "ریشه‌ای زیر پای تو آرام حرکت کرد."
        )
    )

    fun radioMessageForNight(night: Int): String = data.nightsById[night]?.radio.orEmpty()

    fun diaryTextForPage(page: Int): String = data.nightsById[page]?.diaryText.orEmpty()

    fun tutorialHint(night: Int, zone: ShopZone, hasCustomer: Boolean, greeted: Boolean, hasItem: Boolean): String {
        if (night != 1) return ""
        return when {
            !hasCustomer -> "منتظر زنگ در باش... اولین مشتری در راه است."
            !greeted && zone == ShopZone.COUNTER -> "آموزش: اول دکمه‌ی «سلام» را بزن."
            !hasItem && zone == ShopZone.COUNTER -> "آموزش: به «قفسه‌ها» یا «انبار» برو و جنس سفارش را بردار."
            !hasItem && zone == ShopZone.STORAGE -> "آموزش: از «کامپیوتر» سفارش بده تا از لوله بریزد."
            hasItem && zone != ShopZone.COUNTER -> "آموزش: برگرد به «پیشخوان» و جنس را تحویل بده."
            hasItem && zone == ShopZone.COUNTER -> "آموزش: دکمه‌ی «تحویل» را بزن (برای مرد بلند به صورتش زل نزن!)."
            else -> ""
        }
    }
}
