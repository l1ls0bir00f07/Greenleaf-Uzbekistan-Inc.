package com.example.ui.i18n

import androidx.compose.runtime.Immutable
import com.example.data.AppLanguage
import com.example.data.FeaturedTag
import com.example.data.LegalMetadata
import com.example.data.OrderStatus
import com.example.data.PaymentMethod

@Immutable
class AppStrings(val lang: AppLanguage) {
    companion object {
        private val RU = AppStrings(AppLanguage.RU)
        private val UZ = AppStrings(AppLanguage.UZ)

        fun forLanguage(lang: AppLanguage): AppStrings =
            if (lang == AppLanguage.UZ) UZ else RU
    }

    private fun t(ru: String, uz: String): String = if (lang == AppLanguage.UZ) uz else ru

    // Brand & Auth (clean minimal copy)
    val brandName = "TAVEN"
    val brandSubtitle = t("Маркетплейс", "Marketpleys")
    val authHeadline = t("Добро пожаловать", "Xush kelibsiz")
    val authSubheadline = t(
        "Выберите способ входа",
        "Kirish usulini tanlang"
    )
    val signInGoogle = t("Продолжить с Gmail", "Gmail bilan kirish")
    val signInEmail = t("Продолжить с Email", "Email bilan kirish")
    val signInTelegram = t("Продолжить с Telegram", "Telegram bilan kirish")
    val continueAsGuest = t("Войти как гость", "Mehmon sifatida kirish")
    val authRequiredForCartNote = t(
        "Войдите, чтобы добавить товар в корзину. После входа вы вернётесь к этому товару.",
        "Mahsulotni savatga qo'shish uchun tizimga kiring. Kirganingizdan so'ng shu mahsulotga qaytasiz."
    )
    val guestModeBadge = t("Гостевой режим", "Mehmon rejimi")
    val guestProfileTitle = t("Гость TAVEN", "TAVEN mehmoni")
    val guestProfileSubtitle = t(
        "Войдите, чтобы добавлять товары в корзину, сохранять избранное и оформлять заказы.",
        "Savatga qo'shish, sevimlilarni saqlash va buyurtma berish uchun tizimga kiring."
    )
    val guestSignInCta = t("Войти или зарегистрироваться", "Kirish yoki ro'yxatdan o'tish")
    val guestFavoritesSubtitle = t(
        "Войдите в аккаунт, чтобы сохранять понравившиеся товары в избранное.",
        "Yoqqan mahsulotlarni sevimlilarga saqlash uchun tizimga kiring."
    )
    val guestCartSubtitle = t(
        "Войдите в аккаунт, чтобы добавлять товары в корзину и оформлять заказы.",
        "Savatga mahsulot qo'shish va buyurtma berish uchun tizimga kiring."
    )
    val authSigningIn = t("Входим...", "Kirilmoqda...")
    val emailAuthTitle = t("Вход по Email", "Email orqali kirish")
    val emailSignInTab = t("Вход", "Kirish")
    val emailSignUpTab = t("Регистрация", "Ro'yxatdan o'tish")
    val emailNameLabel = t("Имя", "Ism")
    val firstNameLabel = t("Имя", "Ism")
    val lastNameLabel = t("Фамилия", "Familiya")
    val nameSetupTitle = t("Как к вам обращаться?", "Ism va familiyangiz")
    val nameSetupSubtitle = t(
        "Укажите имя и фамилию для оформления заказов и доставки.",
        "Buyurtma va yetkazib berish uchun ism va familiyangizni kiriting."
    )
    val nameRequiredError = t(
        "Введите имя и фамилию (только буквы, минимум по 2 символа).",
        "Ism va familiyangizni kiriting (faqat harflar, kamida 2 ta belgi)."
    )
    val nameSaveContinueBtn = t("Сохранить и продолжить", "Saqlash va davom etish")
    val emailLabel = t("Email", "Email")
    val passwordLabel = t("Пароль", "Parol")
    val forgotPassword = t("Забыли пароль?", "Parolni unutdingizmi?")
    val emailSignInSubmit = t("Войти", "Kirish")
    val emailSignUpSubmit = t("Создать аккаунт", "Hisob yaratish")
    val resetPasswordSent = t(
        "Письмо для сброса отправлено на почту",
        "Parolni tiklash havolasi pochtangizga yuborildi"
    )
    val emailInvalidError = t("Введите корректный email", "To'g'ri email kiriting")
    val passwordShortError = t("Минимум 6 символов", "Kamida 6 ta belgi")
    val emailInUseError = t("Этот email уже зарегистрирован", "Bu email allaqachon ro'yxatdan o'tgan")
    val emailWrongCredsError = t("Неверный email или пароль", "Email yoki parol noto'g'ri")
    val emailProviderDisabledError = t(
        "Вход по Email пока не включён в Firebase",
        "Email orqali kirish Firebase'da hali yoqilmagan"
    )
    val telegramFirstTitle = t("Обязательно через Telegram", "Telegram tasdig'i majburiy")
    val telegramFirstBody = t(
        "Сначала войдите через Gmail или Email — сразу после этого откроется наш бот Telegram для подтверждения номера +998.",
        "Avval Gmail yoki Email orqali kiring — shundan so'ng +998 raqamini tasdiqlash uchun Telegram botimiz ochiladi."
    )
    val authTermsNote = t(
        "Продолжая, вы принимаете условия сервиса.",
        "Davom etish orqali foydalanish shartlarini qabul qilasiz."
    )
    val acceptTermsCheckbox = t(
        "Принимаю условия и политику",
        "Shartlar va maxfiylik siyosatini qabul qilaman"
    )
    val termsAcceptRequiredError = t(
        "Подтвердите согласие с правилами",
        "Qoidalarga rozilik bildiring"
    )
    val termsUpdatedNoticeTitle = t(
        "Обновлённые правила TAVEN",
        "TAVEN yangilangan qoidalari"
    )
    val termsUpdatedNoticeBody = t(
        "Мы обновили Условия использования и Политику конфиденциальности до версии ${LegalMetadata.TERMS_VERSION}.",
        "Foydalanish shartlari va Maxfiylik siyosati ${LegalMetadata.TERMS_VERSION}-versiyaga yangilandi."
    )
    val termsAcceptAndContinueBtn = t("Принять и продолжить", "Qabul qilish va davom etish")
    val termsVersionBadge = t(
        "v${LegalMetadata.TERMS_VERSION} • ${LegalMetadata.LAST_UPDATED_ISO}",
        "v${LegalMetadata.TERMS_VERSION} • ${LegalMetadata.LAST_UPDATED_ISO}"
    )
    val authProvidersNote = t("TG обязателен", "TG majburiy")
    val termsOfUse = t("Условия", "Shartlar")
    val privacyPolicy = t("Конфиденциальность", "Maxfiylik")

    // Mandatory Phone Verification (Telegram Bot)
    val phoneVerifyTitle = t("Подтвердите номер", "Raqamni tasdiqlang")
    val phoneVerifySubtitle = t(
        "Один клик в Telegram-боте для +998.",
        "+998 uchun Telegram-botda bir klik."
    )
    val phoneVerifySignedInAs = t("Вы вошли как:", "Siz tizimga kirdingiz:")
    val phoneVerifyInputLabel = t("Номер телефона (+998 XX XXX XX XX)", "Telefon raqami (+998 XX XXX XX XX)")
    val phoneVerifyInvalidError = t(
        "Введите корректный номер Узбекистана в формате +998 XX XXX XX XX.",
        "O'zbekiston raqamini +998 XX XXX XX XX formatida to'g'ri kiriting."
    )
    val verifyViaTelegramBtn = t("Подтвердить через Telegram", "Telegram orqali tasdiqlash")
    val startingTelegramVerify = t("Создаём сессию...", "Sessiya yaratilmoqda...")
    val telegramWaitingTitle = t("Ждём подтверждение", "Tasdiqlash kutilmoqda")
    val telegramWaitingHint = t(
        "Нажмите Start в боте и поделитесь номером.",
        "Botda Start bosing va raqamingizni ulashing."
    )
    val telegramOpenAgainBtn = t("Открыть Telegram", "Telegramni ochish")
    val telegramRestartBtn = t("Начать заново", "Qaytadan")
    val telegramFreeNote = t(
        "Бесплатно • Без SMS • +998",
        "Bepul • SMSsiz • +998"
    )
    val telegramColdStartHint = t(
        "Первый запуск сервера может занять до 30–50 секунд.",
        "Serverning birinchi ishga tushishi 30–50 soniya olishi mumkin."
    )
    val telegramSessionExpiredError = t(
        "Сессия подтверждения истекла. Нажмите «Подтвердить через Telegram» ещё раз.",
        "Tasdiqlash sessiyasi tugadi. «Telegram orqali tasdiqlash» tugmasini qayta bosing."
    )
    val telegramUnavailableError = t(
        "Сервис подтверждения временно недоступен. Попробуйте чуть позже.",
        "Tasdiqlash xizmati vaqtincha mavjud emas. Birozdan keyin urinib ko'ring."
    )
    val telegramAuthError = t(
        "Сессия входа устарела. Выйдите из аккаунта и войдите снова через Google.",
        "Kirish sessiyasi eskirgan. Hisobdan chiqib, Google orqali qayta kiring."
    )
    val telegramRateLimitError = t(
        "Слишком много попыток. Подождите минуту и попробуйте снова.",
        "Juda ko'p urinish. Bir daqiqa kutib, qayta urinib ko'ring."
    )
    val telegramNetworkError = t(
        "Не удалось связаться с сервером. Проверьте интернет и попробуйте снова.",
        "Server bilan bog'lanib bo'lmadi. Internetni tekshirib, qayta urinib ko'ring."
    )
    val telegramOpenAppError = t(
        "Не удалось открыть Telegram. Установите Telegram или откройте ссылку вручную.",
        "Telegram ilovasini ochib bo'lmadi. Telegramni o'rnating yoki havolani qo'lda oching."
    )
    fun telegramCountdownLabel(seconds: Int): String {
        val m = (seconds / 60).coerceAtLeast(0)
        val s = (seconds % 60).coerceAtLeast(0)
        val formatted = "%d:%02d".format(m, s)
        return t("Осталось времени: $formatted", "Qolgan vaqt: $formatted")
    }
    val sendSmsCodeBtn = t("Получить SMS-код", "SMS-kod olish")
    val sendingSmsCode = t("Отправка SMS...", "SMS yuborilmoqda...")
    val smsSentHint = t("Мы отправили 6-значный код подтверждения на номер:", "6 xonali tasdiqlash kodi quyidagi raqamga yuborildi:")
    val otpCodeLabel = t("Код из SMS (6 цифр)", "SMS kodi (6 ta raqam)")
    val otpInvalidError = t("Введите 6-значный код из SMS.", "SMS dan 6 xonali kodni kiriting.")
    val verifySmsCodeBtn = t("Подтвердить номер", "Raqamni tasdiqlash")
    val verifyingSmsCode = t("Проверяем код...", "Kod tekshirilmoqda...")
    val resendSmsBtn = t("Отправить код повторно", "Kodni qayta yuborish")
    fun resendCountdownLabel(seconds: Int): String = t(
        "Повторная отправка через ${seconds} с",
        "Qayta yuborish ${seconds} soniyadan so'ng"
    )
    val changePhoneBtn = t("Изменить номер", "Raqamni o'zgartirish")
    val switchAccountBtn = t("Сменить аккаунт", "Hisobni almashtirish")
    val phoneVerifiedBadge = t("Подтверждён через Telegram", "Telegram orqali tasdiqlangan")

    // Mandatory Delivery Address Onboarding & Address Management
    val addressSetupTitle = t("Укажите адрес доставки", "Yetkazib berish manzilini kiriting")
    val addressSetupSubtitle = t(
        "Сохраните первый адрес для доставки заказов TAVEN по Узбекистану.",
        "TAVEN buyurtmalarini yetkazib berish uchun birinchi manzilingizni saqlang."
    )
    val locationPermissionTitle = t("Геолокация для карты доставки", "Yetkazib berish xaritasi uchun joylashuv")
    val locationPermissionRationale = t(
        "TAVEN запрашивает доступ к местоположению только во время использования экрана адреса, чтобы центрировать карту и подсказать ближайшую улицу. В фоне координаты не собираются. При отказе вы сможете указать адрес вручную или на карте.",
        "TAVEN xaritani markazlashtirish va yaqin ko'chani aniqlash uchun joylashuvga faqat manzil tanlash ekranida ruxsat so'raydi. Fonda ma'lumot yig'ilmaydi. Rad etsangiz, manzilni qo'lda yoki xaritada belgilashingiz mumkin."
    )
    val allowLocationBtn = t("Определить по геолокации", "Joylashuvni aniqlash")
    val enterManuallyBtn = t("Ввести вручную", "Qo'lda kiritish")
    val chooseOnMapBtn = t("Выбрать на карте", "Xaritada tanlash")
    val fetchingLocation = t("Определяем местоположение...", "Joylashuv aniqlanmoqda...")
    val locationUnavailableFallback = t(
        "Геолокация не предоставлена или недоступна. Введите адрес вручную или выберите точку на карте.",
        "Joylashuv ruxsati berilmadi yoki mavjud emas. Manzilni qo'lda kiriting yoki xaritadan tanlang."
    )
    val addressLabelTitle = t("Название адреса", "Manzil nomi")
    val customLabelHint = t("Свой ярлык (например, Мама)", "Maxsus belgi (masalan, Oila)")
    val streetAddressLabel = t("Улица, дом, ориентир", "Ko'cha, uy, mo'ljal")
    val addressDetailsLabel = t("Квартира, подъезд, этаж, домофон", "Xonadon, podyezd, qavat, izoh")
    val setAsDefaultLabel = t("Сделать адресом по умолчанию", "Asosiy manzil sifatida belgilash")
    val defaultAddressBadge = t("По умолчанию", "Asosiy")
    val saveAndContinueBtn = t("Сохранить адрес и продолжить", "Manzilni saqlash va davom etish")
    val saveAddressBtn = t("Сохранить адрес", "Manzilni saqlash")
    val editAddressTitle = t("Редактировать адрес", "Manzilni tahrirlash")
    val deleteAddressBtn = t("Удалить адрес", "Manzilni o'chirish")
    val setDefaultBtn = t("Сделать основным", "Asosiy qilish")
    val noSavedAddresses = t(
        "У вас пока нет сохранённых адресов доставки.",
        "Hozircha saqlangan yetkazib berish manzillari yo'q."
    )
    val addressRequiredError = t(
        "Введите корректный адрес доставки (минимум 5 символов).",
        "To'g'ri yetkazib berish manzilini kiriting (kamida 5 ta belgi)."
    )

    // Interactive Map Picker
    val mapPickerTitle = t("Выбор адреса на карте", "Xaritadan manzil tanlash")
    val mapSearchHint = t("Поиск улицы, района или города...", "Ko'cha, tuman yoki shaharni qidirish...")
    val mapDragHint = t(
        "Перемещайте карту, чтобы навести пин на точку доставки",
        "Yetkazib berish nuqtasiga belgini qo'yish uchun xaritani suring"
    )
    val mapLocateMeCd = t("Моё местоположение", "Mening joylashuvim")
    val mapZoomInCd = t("Приблизить", "Yaqinlashtirish")
    val mapZoomOutCd = t("Отдалить", "Uzoqlashtirish")
    val mapConfirmAddressBtn = t("Подтвердить точку на карте", "Xaritadagi nuqtani tasdiqlash")
    val mapCoordinatesLabel = t("Координаты", "Koordinatalar")
    val mapSelectedPointTitle = t("Выбранная точка доставки", "Tanlangan yetkazib berish nuqtasi")
    val mapLoadingAddress = t("Определяем адрес...", "Manzil aniqlanmoqda...")
    val mapYandexFallbackNotice = t(
        "Интерактивная карта TAVEN для выбора точного адреса.",
        "Aniq manzilni tanlash uchun TAVEN interaktiv xaritasi."
    )
    val mapLoadingTiles = t("Загрузка карты...", "Xarita yuklanmoqda...")
    val mapTileError = t(
        "Не удалось загрузить карту. Проверьте подключение к интернету и попробуйте снова.",
        "Xaritani yuklab bo'lmadi. Internet aloqasini tekshirib, qayta urinib ko'ring."
    )
    val mapRetryBtn = t("Повторить", "Qayta urinish")
    val mapOsmModeChip = t("Карта", "Xarita")

    // Navigation
    val navHome = t("Главная", "Bosh sahifa")
    val navCatalog = t("Каталог", "Katalog")
    val navFavorites = t("Избранное", "Sevimlilar")
    val navCart = t("Корзина", "Savat")
    val navProfile = t("Профиль", "Profil")

    // Home
    val deliveryTo = t("Доставка:", "Yetkazib berish:")
    val selectCity = t("Выберите город", "Shaharni tanlang")
    val searchPlaceholder = t("Поиск товаров, брендов...", "Mahsulot, brend qidirish...")
    val heroTitle = t("Природа в каждой детали", "Har bir detalda tabiat")
    val heroSubtitle = t(
        "Откройте повседневные средства для красоты, здоровья и дома.",
        "Go'zallik, salomatlik va uy uchun kundalik vositalarni kashf eting."
    )
    val heroCta = t("Перейти в каталог", "Xarid qilish")
    val heroBanner2Title = t("Забота о доме и семье", "Uy va oila g'amxo'rligi")
    val heroBanner2Sub = t(
        "Эко-формулы iLIFE, натуральные чаи NILRICH и уход CARICH.",
        "iLIFE eko-formulalari, NILRICH tabiiy choylari va CARICH parvarishi."
    )
    val demoBannerNotice = t(
        "Демонстрационный каталог: администратор может добавлять и редактировать товары в реальном времени.",
        "Namoyish katalogi: administrator mahsulotlarni real vaqtda qo'shishi va tahrirlashi mumkin."
    )
    val categoriesTitle = t("Категории", "Kategoriyalar")
    val allCategories = t("Все", "Barchasi")
    val bestSellers = t("Хиты продаж", "Xit savdolar")
    val newArrivals = t("Новинки", "Yangi kelganlar")
    val specialOffers = t("Спецпредложения", "Maxsus takliflar")
    val recommended = t("Рекомендуем вам", "Sizga tavsiya etamiz")
    val popularBrands = t("Популярные бренды", "Mashhur brendlar")
    val seeAll = t("Все", "Hammasi")

    // Product Card & Details
    val addToCart = t("В корзину", "Savatga")
    val addedToCart = t("Добавлено в корзину", "Savatga qo'shildi")
    val inCartLabel = t("В корзине", "Savatda")
    val goToCartBtn = t("В корзину", "Savatga o'tish")
    val decreaseQuantity = t("Уменьшить количество", "Miqdorni kamaytirish")
    val increaseQuantity = t("Увеличить количество", "Miqdorni oshirish")
    fun stockLimitReached(maxQty: Long): String = t(
        "Максимум в наличии: $maxQty шт.",
        "Omborda maksimal: $maxQty dona"
    )
    val inStock = t("В наличии", "Sotuvda bor")
    val outOfStock = t("Нет в наличии", "Sotuvda yo'q")
    val pcs = t("шт.", "dona")
    val description = t("Описание", "Tavsif")
    val specifications = t("Характеристики", "Xususiyatlari")
    val categoryLabel = t("Категория", "Kategoriya")
    val quantity = t("Количество", "Miqdori")
    val alsoViewed = t("Покупатели также смотрят", "Xaridorlar shuningdek ko'rishadi")
    fun cartPositionsCount(uniqueCount: Int, totalCount: Int): String = t(
        "Позиций: $uniqueCount • Товаров: $totalCount шт.",
        "Pozitsiyalar: $uniqueCount • Mahsulotlar: $totalCount dona"
    )

    // Product Reviews
    val reviewsTitle = t("Отзывы", "Sharhlar")
    val myReviewsTitle = t("Мои отзывы", "Mening sharhlarim")
    val leaveReviewBtn = t("Оставить отзыв", "Sharh qoldirish")
    val editReviewBtn = t("Изменить отзыв", "Sharhni tahrirlash")
    val submitReviewBtn = t("Опубликовать", "Yuborish")
    val deleteReviewBtn = t("Удалить отзыв", "Sharhni o'chirish")
    val reviewRatingLabel = t("Ваша оценка", "Sizning bahoyingiz")
    val reviewPlaceholder = t("Поделитесь впечатлениями о товаре...", "Mahsulot haqida fikringizni yozing...")
    val noReviewsYet = t("Отзывов пока нет. Будьте первым!", "Hozircha sharhlar yo'q. Birinchi bo'ling!")
    val noMyReviewsYet = t(
        "Вы ещё не оставляли отзывы на товары.",
        "Siz hali mahsulotlarga sharh qoldirmagansiz."
    )
    val reviewSubmittedMsg = t("Спасибо за ваш отзыв!", "Sharhingiz uchun rahmat!")
    val reviewDeletedMsg = t("Отзыв удалён", "Sharh o'chirildi")
    fun reviewsCountLabel(count: Int): String = t(
        "$count отз.",
        "$count ta sharh"
    )
    val ratingSummaryEmpty = t("Нет оценок", "Baholar yo'q")
    val verifiedBuyerLabel = t("Покупатель", "Xaridor")
    val laterBtn = t("Позже", "Keyinroq")
    val reviewQuickTagsLabel = t("Что понравилось?", "Nima yoqdi?")
    val reviewQuickTags: List<String> = if (lang == AppLanguage.UZ) {
        listOf("A'lo sifat", "Tez yetkazish", "Chiroyli qadoq", "Suratdagidek", "Qulay narx")
    } else {
        listOf("Отличное качество", "Быстрая доставка", "Аккуратная упаковка", "Как на фото", "Отличная цена")
    }
    fun reviewRatingMood(rating: Int): String = when (rating.coerceIn(1, 5)) {
        1 -> t("Очень плохо", "Juda yomon")
        2 -> t("Не понравилось", "Yoqmadi")
        3 -> t("Нормально", "Yaxshi emas")
        4 -> t("Хорошо", "Yaxshi")
        else -> t("Отлично!", "A'lo!")
    }
    val deliveredPromptTitle = t("Заказ доставлен! Как вам покупки?", "Buyurtma yetkazildi! Xaridlar yoqdimi?")
    fun deliveredPromptSubtitle(orderNumber: String): String = t(
        "Если будет минутка, поделитесь впечатлениями о заказе $orderNumber — это поможет другим покупателям.",
        "Vaqtingiz bo'lsa, $orderNumber buyurtmasi haqida fikringizni yozing — bu boshqa xaridorlarga yordam beradi."
    )

    // Catalog, Search & Filter
    val recentSearches = t("Недавние запросы", "So'nggi qidiruvlar")
    val popularSearches = t("Популярное сейчас", "Hozir mashhur")
    val popularSearchTerms = if (lang == AppLanguage.UZ) {
        listOf("SEALUXE", "Zardob", "Choy", "iLIFE", "Bolalar", "Keramika")
    } else {
        listOf("SEALUXE", "Сыворотка", "Чай", "iLIFE", "Детский", "Керамика")
    }
    val filters = t("Фильтры", "Filtrlar")
    val sortBy = t("Сортировка", "Saralash")
    val sortPopular = t("По популярности", "Ommabopligi")
    val sortNewest = t("Сначала новинки", "Avval yangilari")
    val sortPriceAsc = t("Сначала дешевле", "Avval arzonlari")
    val sortPriceDesc = t("Сначала дороже", "Avval qimmatlari")
    val brandFilter = t("Бренд", "Brend")
    val priceRange = t("Диапазон цен", "Narx oralig'i")
    val discountedOnly = t("Только со скидкой", "Faqat chegirmali")
    val clearFilters = t("Сбросить всё", "Hammasini tozalash")
    val applyFilters = t("Применить", "Qo'llash")
    val noProductsTitle = t("Ничего не найдено", "Hech narsa topilmadi")
    val noProductsSubtitle = t(
        "Попробуйте изменить поисковый запрос или сбросить активные фильтры.",
        "Qidiruv so'rovini o'zgartiring yoki faol filtrlarni tozalang."
    )

    // Favorites
    val favoritesEmptyTitle = t("В избранном пока пусто", "Sevimlilar ro'yxati bo'sh")
    val favoritesEmptySubtitle = t(
        "Нажмите на сердечко у понравившегося товара, чтобы сохранить его здесь.",
        "Yoqqan mahsulotni saqlash uchun yurakcha belgisini bosing."
    )
    val browseCatalog = t("Открыть каталог", "Katalogni ochish")

    // Cart & Checkout
    val cartEmptyTitle = t("Корзина пуста", "Savat bo'sh")
    val cartEmptySubtitle = t(
        "Добавьте косметику, товары для дома или чай из каталога.",
        "Katalogdan kosmetika, uy buyumlari yoki choy qo'shing."
    )
    val subtotal = t("Товары", "Mahsulotlar")
    val deliveryFee = t("Доставка", "Yetkazib berish")
    val freeLabel = t("Бесплатно", "Bepul")
    val total = t("Итого", "Jami")
    val checkoutBtn = t("Оформить заказ", "Buyurtma berish")
    val freeDeliveryHint = t(
        "Бесплатная доставка при заказе от 300 000 сум",
        "300 000 so'mdan boshlab yetkazib berish bepul"
    )
    val checkoutTitle = t("Оформление заказа", "Buyurtmani rasmiylashtirish")
    val fullNameLabel = t("ФИО получателя", "Qabul qiluvchi F.I.Sh.")
    val phoneLabel = t("Телефон (+998 XX XXX XX XX)", "Telefon (+998 XX XXX XX XX)")
    val cityLabel = t("Город / Регион", "Shahar / Viloyat")
    val addressLabel = t("Адрес доставки", "Yetkazib berish manzili")
    val chooseSavedAddress = t("Сохранённые адреса", "Saqlangan manzillar")
    val chooseOnMap = t("Указать на карте", "Xaritadan tanlash")
    val checkoutAddressRequired = t(
        "Пожалуйста, укажите или выберите действительный адрес доставки.",
        "Iltimos, amaldagi yetkazib berish manzilini kiriting yoki tanlang."
    )
    val deliveryMethodTitle = t("Способ получения", "Qabul qilish usuli")
    val homeDelivery = t("Доставка до двери", "Eshikkacha yetkazish")
    val storePickup = t("Самовывоз из Fargo", "Fargo punktidan olib ketish")
    val selectStore = t("Выберите пункт Fargo", "Fargo punktini tanlang")
    val deliveryPartnerNotice = t(
        "Приоритетный партнёр доставки — сеть Fargo (подключение в процессе согласования). Позже также планируются EMU Express, BTS Express и Uchar Express. Точный пункт и срок подтвердит оператор.",
        "Ustuvor yetkazib berish hamkori — Fargo tarmog'i (hamkorlik kelishuv jarayonida). Keyinchalik EMU Express, BTS Express va Uchar Express ham rejalashtirilgan. Aniq punkt va muddatni operator tasdiqlaydi."
    )
    val paymentMethodTitle = t("Способ оплаты", "To'lov usuli")
    val orderCommentLabel = t("Комментарий к заказу (необязательно)", "Buyurtma izohi (ixtiyoriy)")
    val orderSummary = t("Состав заказа", "Buyurtma tarkibi")
    val confirmOrderBtn = t("Подтвердить заказ", "Buyurtmani tasdiqlash")
    val onlinePaymentNotice = t(
        "Оплата принимается только банковской картой онлайн (Uzcard / Humo / Visa / Mastercard). Наличные и оплата курьеру недоступны.",
        "To'lov faqat bank kartasi orqali onlayn qabul qilinadi (Uzcard / Humo / Visa / Mastercard). Naqd pul va kuryerga to'lov mavjud emas."
    )
    val orderSuccessTitle = t("Заказ оформлен!", "Buyurtma qabul qilindi!")
    val orderNumberLabel = t("Номер заказа", "Buyurtma raqami")
    val viewOrdersBtn = t("Перейти к заказам", "Buyurtmalarga o'tish")
    val continueShopping = t("Продолжить покупки", "Xaridni davom ettirish")

    // Profile, Orders, Notifications, Settings, Support
    val editProfile = t("Редактировать профиль", "Profilni tahrirlash")
    val save = t("Сохранить", "Saqlash")
    val cancel = t("Отмена", "Bekor qilish")
    val orderHistory = t("Мои заказы", "Buyurtmalarim")
    val noOrdersYet = t("У вас пока нет заказов", "Sizda hali buyurtmalar yo'q")
    val ordersTabActive = t("Активные", "Faol")
    val ordersTabAll = t("Все", "Barchasi")
    val noActiveOrders = t("Сейчас нет активных заказов", "Hozirda faol buyurtmalar yo'q")
    val orderWord = t("Заказ", "Buyurtma")
    val copyOrderNumberCd = t("Скопировать номер заказа", "Buyurtma raqamini nusxalash")
    val copiedToast = t("Номер заказа скопирован", "Buyurtma raqami nusxalandi")
    val orderToPickupPoint = t("В пункт выдачи", "Topshirish punktiga")
    val orderCourierDelivery = t("Доставка до двери", "Eshikkacha yetkazish")
    val orderRecipientTitle = t("Получатель заказа", "Buyurtma qabul qiluvchi")
    val moreDetailsBtn = t("Подробнее", "Batafsil")
    val hideDetailsBtn = t("Скрыть", "Yopish")
    val showItemsBtn = t("Показать товары", "Mahsulotlarni ko'rish")
    val quantityLabel = t("Количество", "Soni")
    val priceCostLabel = t("Стоимость", "Narxi")
    val paymentStatusLabel = t("Статус оплаты", "To'lov holati")
    val updatedAtLabel = t("Обновлён", "Yangilangan")
    val changeOrderStatusLabel = t("Статус заказа", "Buyurtma holati")
    fun orderItemsCountLabel(count: Int): String = t(
        when {
            count % 10 == 1 && count % 100 != 11 -> "$count товар"
            count % 10 in 2..4 && count % 100 !in 12..14 -> "$count товара"
            else -> "$count товаров"
        },
        "$count ta mahsulot"
    )
    val savedAddressesTitle = t("Сохранённые адреса", "Saqlangan manzillar")
    val addAddress = t("Добавить адрес", "Manzil qo'shish")
    val languageLabel = t("Язык интерфейса", "Interfeys tili")
    val themeLabel = t("Тема оформления", "Mavzu ko'rinishi")
    val themeSystem = t("Системная", "Tizim")
    val themeLight = t("Светлая", "Yorug'")
    val themeDark = t("Тёмная", "Qorong'i")
    val notificationsTitle = t("Уведомления о заказах", "Buyurtma bildirishnomalari")
    val enableNotifications = t("Разрешить push-уведомления", "Push-bildirishnomalarga ruxsat")
    val supportTitle = t("Поддержка TAVEN", "TAVEN qo'llab-quvvatlash")
    val supportBrandTitle = "TAVEN"
    val supportDepartment = t("Центральная служба поддержки", "Markaziy qo'llab-quvvatlash xizmati")
    val supportPhone = "+998 91 337 42 11"
    val supportWorkingHoursLabel = t("Режим работы", "Ish vaqti")
    val supportWorkingHours = t("Ежедневно, 10:00–18:00", "Har kuni, 10:00–18:00")
    val supportCallBtn = t("Позвонить в поддержку", "Qo'ng'iroq qilish")
    val supportChatOperatorBtn = t("Чат с оператором", "Operator bilan chat")
    val supportTelegramError = t(
        "Не удалось открыть чат в Telegram.",
        "Telegram chatini ochib bo'lmadi."
    )
    val supportOnlyCentralNote = t(
        "Официальная центральная линия поддержки клиентов TAVEN в Узбекистане по вопросам заказов, доставки и защиты данных.",
        "O'zbekistondagi TAVEN mijozlarni qo'llab-quvvatlash markaziy liniyasi — buyurtmalar, yetkazib berish va ma'lumotlar himoyasi bo'yicha."
    )
    val logout = t("Выйти из аккаунта", "Hisobdan chiqish")
    val cancelOrder = t("Отменить заказ", "Buyurtmani bekor qilish")
    val adminPanelEntry = t("Админ-панель и аналитика", "Admin panel va analitika")

    // Admin Panel & RBAC
    val adminTitle = t("Админ-панель TAVEN", "TAVEN Admin paneli")
    val adminTabAnalytics = t("Аналитика", "Analitika")
    val adminTabInventory = t("Товары", "Mahsulotlar")
    val adminTabOrders = t("Заказы", "Buyurtmalar")
    val adminTabCustomers = t("Клиенты", "Mijozlar")
    val adminTabCatalogMeta = t("Категории/Бренды", "Kategoriyalar")
    val adminTabHomeContent = t("Главная", "Bosh sahifa")
    val adminHomeHeroTitle = t("Баннеры на главной", "Bosh sahifa bannerlari")
    val adminHomeHeroSubtitle = t(
        "Карусель промо-слайдов в верхней части экрана",
        "Ekran tepasidagi promo-slaydlar karuseli"
    )
    val adminHomeAnnouncementsTitle = t("Объявления", "E'lonlar")
    val adminHomeAnnouncementsSubtitle = t(
        "Важные уведомления, акции и новости под каруселью",
        "Karusel ostidagi muhim xabarlar, aksiyalar va yangiliklar"
    )
    val adminHomeNewArrivalsTitle = t("Новинки на главной", "Bosh sahifadagi yangiliklar")
    val adminHomeNewArrivalsSubtitle = t(
        "Выберите товары, которые отображаются в ленте «Новинки»",
        "«Yangi kelganlar» bo'limida ko'rsatiladigan mahsulotlarni tanlang"
    )
    val adminAddBanner = t("Добавить баннер", "Banner qo'shish")
    val adminEditBanner = t("Редактировать баннер", "Bannerni tahrirlash")
    val adminAddAnnouncement = t("Добавить объявление", "E'lon qo'shish")
    val adminEditAnnouncement = t("Редактировать объявление", "E'lonni tahrirlash")
    val adminNoHeroBanners = t(
        "Нет пользовательских баннеров. На главной показываются стандартные.",
        "Maxsus bannerlar yo'q. Bosh sahifada standartlari ko'rsatilmoqda."
    )
    val adminNoAnnouncements = t(
        "Объявлений пока нет. Добавьте первое, чтобы показать его покупателям.",
        "Hozircha e'lonlar yo'q. Xaridorlarga ko'rsatish uchun birinchisini qo'shing."
    )
    val adminBannerTitleRu = t("Заголовок (RU)", "Sarlavha (RU)")
    val adminBannerTitleUz = t("Заголовок (UZ)", "Sarlavha (UZ)")
    val adminBannerSubtitleRu = t("Описание (RU)", "Tavsif (RU)")
    val adminBannerSubtitleUz = t("Описание (UZ)", "Tavsif (UZ)")
    val adminBannerCtaRu = t("Текст кнопки (RU)", "Tugma matni (RU)")
    val adminBannerCtaUz = t("Текст кнопки (UZ)", "Tugma matni (UZ)")
    val adminBannerImagePreset = t("Изображение (пресет)", "Rasm (shablon)")
    val adminBannerImageUrl = t("Ссылка на фото HTTPS (необязательно)", "HTTPS rasm havolasi (ixtiyoriy)")
    val adminBannerImageUrlInvalid = t(
        "Ссылка должна начинаться с https://",
        "Havola https:// bilan boshlanishi kerak"
    )
    val adminBannerTargetLabel = t("Переход при нажатии", "Bosilganda o'tish")
    val adminBannerTargetCatalog = t("Каталог", "Katalog")
    val adminBannerTargetCategory = t("Категория", "Kategoriya")
    val adminBannerTargetBrand = t("Бренд", "Brend")
    val adminBannerTargetProduct = t("Товар", "Mahsulot")
    val adminBannerSortOrder = t("Порядок", "Tartib")
    val adminBannerActiveLabel = t("Показывать на главной", "Bosh sahifada ko'rsatish")
    val adminBannerDeleteConfirmTitle = t("Удалить запись?", "Yozuvni o'chirasizmi?")
    val adminBannerDeleteConfirmBody = t(
        "Элемент исчезнет с главной страницы у всех покупателей.",
        "Element barcha xaridorlarning bosh sahifasidan olib tashlanadi."
    )
    val adminBannerSavedMsg = t("Изменения на главной сохранены", "Bosh sahifa o'zgarishlari saqlandi")
    val adminBannerDeletedMsg = t("Удалено", "O'chirildi")
    val adminDelete = t("Удалить", "O'chirish")
    val adminSearchProductsHint = t("Поиск товара для «Новинок»...", "«Yangiliklar» uchun mahsulot qidirish...")
    val exportPdf = t("Экспорт PDF", "PDF eksport")
    val exportExcel = t("Экспорт Excel", "Excel eksport")
    val addProduct = t("Добавить товар", "Mahsulot qo'shish")
    val editProduct = t("Редактировать товар", "Mahsulotni tahrirlash")
    val pickPhoto = t("Выбрать фото с устройства", "Qurilmadan rasm tanlash")
    val addSpec = t("Добавить характеристику", "Xususiyat qo'shish")
    val seedCatalogBtn = t("Загрузить базовый каталог", "Asosiy katalogni yuklash")
    val roleSuperAdminBadge = t("SUPER ADMIN", "SUPER ADMIN")
    val roleAdminBadge = t("ADMIN", "ADMIN")
    val roleCustomerBadge = t("Покупатель", "Xaridor")
    val superAdminProtectedHint = t("Защищённая роль (неизменяема)", "Himoyalangan rol (o'zgartirilmaydi)")
    val adminCannotEditRolesHint = t(
        "Управление ролями администраторов доступно только владельцу (SUPER ADMIN).",
        "Administrator rollarini boshqarish faqat SUPER ADMIN uchun mavjud."
    )

    // Google Play Account Deletion
    val deleteAccountTitle = t("Удалить аккаунт и данные", "Akkount va ma'lumotlarni o'chirish")
    val deleteAccountSubtitle = t(
        "Безвозвратно удалить профиль, адреса и корзину",
        "Profil, manzillar va savatchani butunlay o'chirish"
    )
    val deleteAccountDialogTitle = t("Удалить аккаунт TAVEN?", "TAVEN akkountini o'chirasizmi?")
    val deleteAccountDialogBody = t(
        "Ваш профиль, подтверждённый телефон, сохранённые адреса, корзина, избранное и уведомления будут удалены немедленно. Обезличенные записи по выполненным заказам могут храниться согласно требованиям налогового учёта.\n\nВосстановить аккаунт после удаления невозможно.",
        "Profilingiz, tasdiqlangan telefoningiz, saqlangan manzillaringiz, savatchangiz, sevimlilar va bildirishnomalaringiz darhol o'chiriladi. Tugallangan buyurtmalar bo'yicha shaxssizlantirilgan yozuvlar soliq hisoboti talablariga ko'ra saqlanishi mumkin.\n\nO'chirilgandan so'ng akkountni tiklab bo'lmaydi."
    )
    val deleteAccountConfirmBtn = t("Удалить навсегда", "Butunlay o'chirish")
    val deleteAccountSuccess = t("Аккаунт и персональные данные удалены", "Akkount va shaxsiy ma'lumotlar o'chirildi")
    val deleteAccountRecentLoginError = t(
        "Для подтверждения удаления выйдите из аккаунта и войдите снова через Google.",
        "Xavfsizlik uchun tizimdan chiqing va Google orqali qayta kiring."
    )
    val deleteAccountSuperAdminBlocked = t(
        "Корневой аккаунт владельца платформы защищён от удаления через приложение.",
        "Platforma egasining asosiy akkounti ilova orqali o'chirishdan himoyalangan."
    )

    // Post-login Permission Onboarding
    val permNotifTitle = t("Уведомления о заказах", "Buyurtma bildirishnomalari")
    val permNotifBody = t(
        "Разрешите push-уведомления, чтобы сразу узнавать о статусе сборки, доставки и акциях TAVEN.",
        "Buyurtma yig'ilishi, yetkazib berish holati va TAVEN aksiyalari haqida darhol xabardor bo'lish uchun bildirishnomalarga ruxsat bering."
    )
    val permLocationTitle = t("Доступ к геолокации", "Joylashuvga ruxsat")
    val permLocationBody = t(
        "Разрешите доступ к местоположению, чтобы автоматически определять ваш адрес и город доставки на карте. При подтверждении GPS включится автоматически.",
        "Yetkazib berish manzili va shaharni xaritada avtomatik aniqlash uchun joylashuvga ruxsat bering. Tasdiqlanganda GPS avtomatik yoqiladi."
    )
    val permAllowBtn = t("Разрешить", "Ruxsat berish")
    val permLaterBtn = t("Позже", "Keyinroq")

    // Profile Settings Screen
    val profileSettingsTitle = t("Настройки профиля", "Profil sozlamalari")
    val profileAvatarUpload = t("Изменить фото", "Rasmni o'zgartirish")
    val profileAvatarRemove = t("Удалить фото", "Rasmni o'chirish")
    val profilePersonalInfoTitle = t("Личные данные", "Shaxsiy ma'lumotlar")
    val profileBirthDateLabel = t("Дата рождения", "Tug'ilgan sana")
    val profileBirthDatePlaceholder = t("Не указана", "Kiritilmagan")
    val profileGenderLabel = t("Пол", "Jins")
    val profileGenderNotSpecified = t("Не указан", "Ko'rsatilmagan")
    val profileGenderMale = t("Мужской", "Erkak")
    val profileGenderFemale = t("Женский", "Ayol")
    val profileEmailSectionTitle = t("Электронная почта", "Elektron pochta")
    val profileNewEmailLabel = t("Новый email", "Yangi email")
    val profileSendEmailConfirmBtn = t("Подтвердить смену почты", "Emailni o'zgartirishni tasdiqlash")
    val profileEmailVerifySent = t(
        "Письмо для подтверждения отправлено на новый адрес. После перехода по ссылке почта обновится.",
        "Tasdiqlash xati yangi manzilga yuborildi. Havola orqali o'tgach email yangilanadi."
    )
    val profileEmailRecentLoginError = t(
        "В целях безопасности выйдите и войдите заново, чтобы сменить почту.",
        "Xavfsizlik uchun emailni o'zgartirishdan oldin hisobdan chiqib qayta kiring."
    )
    val profileSavedSuccess = t("Профиль обновлён", "Profil yangilandi")
    val profileActionsTitle = t("Действия с профилем", "Profil amallari")
    val profileLogoutAction = t("Выйти из профиля", "Profildan chiqish")
    val profileLogoutConfirmTitle = t("Выйти из профиля?", "Profildan chiqasizmi?")
    val profileLogoutConfirmBody = t(
        "Вы уверены, что хотите выйти из текущего аккаунта TAVEN?",
        "Joriy TAVEN hisobidan chiqishni xohlaysizmi?"
    )
    val profileDeleteAction = t("Удалить профиль", "Profilni o'chirish")
    val profileDeleteNotice = t(
        "Можно навсегда удалить профиль: историю заказов, приходы и адреса. Если зайдёте снова в течение 180 дней — профиль останется",
        "Profilni butunlay o'chirish mumkin: buyurtmalar tarixi, bildirishnomalar va manzillar. 180 kun ichida qayta kirsangiz — profil saqlanib qoladi"
    )
    val profileDeleteConfirmTitle = t("Удалить профиль?", "Profilni o'chirasizmi?")
    val profileAccountRestoredMsg = t(
        "С возвращением! Ваш профиль успешно восстановлен.",
        "Xush kelibsiz! Profilingiz muvaffaqiyatli tiklandi."
    )
    val yesBtn = t("Да", "Ha")
    val noBtn = t("Нет", "Yo'q")

    // Help Center
    val helpTitle = t("Справка", "Yordam")
    val helpSubtitle = t(
        "Подробное руководство по использованию маркетплейса TAVEN",
        "TAVEN marketpleysidan foydalanish bo'yicha to'liq qo'llanma"
    )
    val helpFaqTitle = t("Частые вопросы", "Ko'p beriladigan savollar")
    val helpContactSupportBtn = t("Перейти в поддержку", "Qo'llab-quvvatlashga o'tish")

    // Online-only catalog states
    val offlineCatalogTitle = t("Нет подключения к сети", "Internet aloqasi yo'q")
    val offlineCatalogSubtitle = t(
        "Каталог загружается только онлайн. Проверьте подключение и попробуйте снова.",
        "Katalog faqat onlayn yuklanadi. Internetni tekshiring va qayta urinib ko'ring."
    )
    val retryBtn = t("Повторить", "Qayta urinish")
    val emptyCatalogTitle = t("Каталог пока пуст", "Katalog hozircha bo'sh")

    // Startup Promo Banners & Banner Constructor
    val adminTabPromos = t("Реклама", "Reklama")
    val adminPromosTitle = t("Реклама при входе", "Kirishdagi reklama")
    val adminPromosSubtitle = t(
        "Конструктор полноэкранных сторис и всплывающих окон при запуске приложения с рабочими кнопками.",
        "Ilova ochilganda ko'rsatiladigan to'liq ekranli storis va pastki oynalar konstruktori."
    )
    val adminCreateStoryPromo = t("Сторис при входе", "Kirish storisi")
    val adminCreateSheetPromo = t("Окно снизу", "Pastki oyna")
    val adminNoPromosYet = t(
        "Пока нет рекламных баннеров при входе. Создайте сторис или всплывающее окно.",
        "Hozircha kirish reklama bannerlari yo'q. Storis yoki pastki oyna yarating."
    )
    val promoConstructorCreateTitle = t("Конструктор баннера", "Banner konstruktori")
    val promoConstructorEditTitle = t("Редактор баннера", "Banner tahrirlagichi")
    val promoPreviewLabel = t("Предпросмотр", "Oldindan ko'rish")
    val promoTestLaunchBtn = t("Протестировать на экране", "Ekranda sinash")
    val promoDefaultCta = t("За покупками", "Xaridga o'tish")
    val promoPreviewDefaultTitle = t("Выгодное предложение", "Foydali taklif")
    val promoPreviewDefaultSubtitle = t("Откройте каталог TAVEN и выберите лучшее", "TAVEN katalogini oching va eng yaxshisini tanlang")
    val promoFormatLabel = t("Формат показа", "Ko'rsatish formati")
    val promoFormatStory = t("Полный экран (Сторис)", "To'liq ekran (Storis)")
    val promoFormatSheet = t("Окно снизу (Sheet)", "Pastki oyna (Sheet)")
    val promoQuickFillProduct = t("Заполнить из товара", "Mahsulotdan to'ldirish")
    val promoBadgeLabel = t("Метка / бренд на ценнике", "Yorliq / brend")
    val promoPriceLabel = t("Цена на ценнике", "Yangi narx")
    val promoOldPriceLabel = t("Старая цена", "Eski narx")
    val promoBgColorLabel = t("Цвет фона", "Fon rangi")
    val promoBtnColorLabel = t("Цвет кнопки", "Tugma rangi")
    val promoDecorationsLabel = t("Декор (фигуры на фоне)", "Bezak shakllar")
    val promoDurationLabel = t("Таймер автозакрытия", "Avto-yopilish vaqti")
    val promoFrequencyLabel = t("Частота показа", "Ko'rsatish tezligi")
    val promoFreqSession = t("Раз за сессию", "Sessiyada 1 marta")
    val promoFreqDay = t("Раз в день", "Kuniga 1 marta")
    val promoFreqOnce = t("1 раз пользователю", "Foydalanuvchiga 1 marta")
    val promoFreqAlways = t("При каждом входе", "Har kirishda")
    val adminBannerTargetUrl = t("Ссылка HTTPS", "HTTPS havola")
    val adminBannerTargetNone = t("Только закрыть", "Faqat yopish")
    val adminBannerTargetUrlHint = t("https://...", "https://...")
    val promoOpenPalette = t("Палитра", "Palitra")
    val promoApplyColor = t("Выбрать цвет", "Rangni tanlash")
    val promoHexColorLabel = t("HEX-код цвета", "HEX rang kodi")
    val promoPickFromGallery = t("Из памяти устройства", "Qurilma xotirasidan")
    val promoUseProductPhoto = t("Фото из карточки товара", "Mahsulot rasmini olish")
    val promoImageSectionTitle = t("Изображение баннера", "Banner rasmi")
    val promoImageUploadError = t(
        "Не удалось загрузить фото в облако. Проверьте интернет или вставьте HTTPS-ссылку.",
        "Rasmni bulutga yuklab bo‘lmadi. Internetni tekshiring yoki HTTPS havola kiriting."
    )
    val promoSearchProductsHint = t("Поиск товара или бренда...", "Mahsulot yoki brend qidirish...")
    val promoAllFilter = t("Все", "Barchasi")
    val promoProductFillEmpty = t("Товары не найдены", "Mahsulotlar topilmadi")
    val promoTapToExpand = t("Нажмите, чтобы выбрать из всех товаров", "Barcha mahsulotlardan tanlash uchun bosing")
    val promoSelectedProductPrefix = t("Выбрано:", "Tanlandi:")
    val promoMorePresetsLabel = t("Готовые фоны / HTTPS-ссылка", "Tayyor fonlar / HTTPS havola")
    val promoButtonColorTextLabel = t("Цвет текста кнопки", "Tugma matn rangi")
    val promoTextColorLabel = t("Цвет текста", "Matn rangi")

    fun promoDurationOption(sec: Long): String = t("${sec} сек", "${sec} son")

    fun appVersionLabel(versionName: String, versionCode: Int): String = t(
        "Версия $versionName ($versionCode)",
        "Versiya $versionName ($versionCode)"
    )

    fun paymentLabel(method: PaymentMethod): String = when (method) {
        PaymentMethod.CASH -> t("Наличными (архив)", "Naqd pul (arxiv)")
        PaymentMethod.CARD -> t("Картой курьеру (архив)", "Kuryer orqali karta (arxiv)")
        PaymentMethod.ONLINE_PLACEHOLDER -> t("Картой онлайн (Uzcard / Humo / Visa)", "Karta orqali onlayn (Uzcard / Humo / Visa)")
    }

    fun statusLabel(status: OrderStatus): String = when (status) {
        OrderStatus.PENDING -> t("Ожидает", "Kutilmoqda")
        OrderStatus.CONFIRMED -> t("Подтверждён", "Tasdiqlangan")
        OrderStatus.PROCESSING -> t("В сборке", "Yig'ilmoqda")
        OrderStatus.SHIPPED -> t("В пути", "Yo'lda")
        OrderStatus.DELIVERED -> t("Доставлен", "Yetkazildi")
        OrderStatus.CANCELLED -> t("Отменён", "Bekor qilindi")
    }

    fun featuredLabel(tag: FeaturedTag): String = when (tag) {
        FeaturedTag.BESTSELLER -> t("Хит", "Xit")
        FeaturedTag.NEW -> t("Новинка", "Yangi")
        FeaturedTag.SPECIAL -> t("Акция", "Aksiya")
        FeaturedTag.RECOMMENDED -> t("Выбор", "Tavsiya")
        FeaturedTag.NONE -> ""
    }
}
