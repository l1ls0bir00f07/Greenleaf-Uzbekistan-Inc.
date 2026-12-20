package com.example.ui.i18n

import androidx.compose.runtime.Immutable
import com.example.data.AppLanguage
import com.example.data.FeaturedTag
import com.example.data.LegalMetadata
import com.example.data.OrderStatus
import com.example.data.PaymentMethod

@Immutable
class AppStrings(val lang: AppLanguage) {
    private fun t(ru: String, uz: String): String = if (lang == AppLanguage.UZ) uz else ru

    // Brand & Auth
    val brandName = "GREENLEAF"
    val brandSubtitle = t("Узбекистан • Современная ботаника", "O'zbekiston • Zamonaviy botanika")
    val authHeadline = t("Природа в каждой детали", "Har bir detalda tabiat")
    val authSubheadline = t(
        "Войдите, чтобы открыть каталог для красоты, здоровья и дома, сохранять избранное и отслеживать заказы.",
        "Go'zallik, salomatlik va uy uchun katalogni ochish, sevimlilarni saqlash va buyurtmalarni kuzatish uchun kiring."
    )
    val signInGoogle = t("Войти через Google", "Google orqali kirish")
    val authSigningIn = t("Выполняем вход...", "Kirish amalga oshirilmoqda...")
    val authTermsNote = t(
        "Ознакомьтесь и подтвердите согласие с Условиями использования и Политикой конфиденциальности (v${LegalMetadata.TERMS_VERSION}).",
        "Foydalanish shartlari va Maxfiylik siyosati (v${LegalMetadata.TERMS_VERSION}) bilan tanishib, rozilik bildiring."
    )
    val acceptTermsCheckbox = t(
        "Я принимаю Условия использования и Политику конфиденциальности",
        "Men Foydalanish shartlari va Maxfiylik siyosatini qabul qilaman"
    )
    val termsAcceptRequiredError = t(
        "Пожалуйста, подтвердите согласие с Условиями использования и Политикой конфиденциальности перед входом.",
        "Kirishdan oldin Foydalanish shartlari va Maxfiylik siyosatiga rozilik bildiring."
    )
    val termsUpdatedNoticeTitle = t(
        "Обновлённые правила GREENLEAF",
        "GREENLEAF yangilangan qoidalari"
    )
    val termsUpdatedNoticeBody = t(
        "Мы обновили Условия использования и Политику конфиденциальности до версии ${LegalMetadata.TERMS_VERSION}. Пожалуйста, ознакомьтесь и подтвердите согласие.",
        "Foydalanish shartlari va Maxfiylik siyosati ${LegalMetadata.TERMS_VERSION}-versiyagacha yangilandi. Iltimos, tanishib chiqing va tasdiqlang."
    )
    val termsAcceptAndContinueBtn = t("Принять и продолжить", "Qabul qilish va davom etish")
    val termsVersionBadge = t(
        "Версия ${LegalMetadata.TERMS_VERSION} • Обновлено ${LegalMetadata.LAST_UPDATED_ISO}",
        "Versiya ${LegalMetadata.TERMS_VERSION} • Yangilangan ${LegalMetadata.LAST_UPDATED_ISO}"
    )
    val authProvidersNote = t(
        "Защищённая авторизация Google • Безопасность данных",
        "Himoyalangan Google avtorizatsiyasi • Ma'lumotlar xavfsizligi"
    )
    val termsOfUse = t("Условия использования", "Foydalanish shartlari")
    val privacyPolicy = t("Политика конфиденциальности", "Maxfiylik siyosati")

    // Mandatory Telegram Phone Verification
    val phoneVerifyTitle = t("Подтверждение номера", "Telefon raqamini tasdiqlash")
    val phoneVerifySubtitle = t(
        "Для защиты аккаунта и доставки заказов подтвердите узбекский номер через Telegram.",
        "Hisobingizni himoyalash va yetkazib berish uchun O‘zbekiston raqamini Telegram orqali tasdiqlang."
    )
    val phoneVerifySignedInAs = t("Вы вошли как:", "Siz tizimga kirdingiz:")
    val phoneVerifyTelegramHint = t(
        "Нажмите кнопку, отправьте боту свой контакт через кнопку Telegram и вернитесь в приложение. Номер подтверждается бесплатно.",
        "Tugmani bosing, Telegram tugmasi orqali botga kontaktingizni yuboring va ilovaga qayting. Raqam bepul tasdiqlanadi."
    )
    val phoneVerifyTelegramButton = t("Подтвердить через Telegram", "Telegram orqali tasdiqlash")
    val phoneVerifyOpenTelegramButton = t("Открыть Telegram", "Telegram'ni ochish")
    val phoneVerifyStarting = t("Открываем Telegram...", "Telegram ochilmoqda...")
    val phoneVerifyWaiting = t(
        "Ожидаем подтверждение. Статус проверяется автоматически.",
        "Tasdiqlash kutilmoqda. Holat avtomatik tekshiriladi."
    )
    val phoneVerifyConfirmedButton = t("Я подтвердил", "Tasdiqladim")
    val phoneVerifyExpired = t(
        "Сессия истекла. Нажмите кнопку, чтобы начать подтверждение заново.",
        "Sessiya muddati tugadi. Tasdiqlashni qayta boshlash uchun tugmani bosing."
    )
    val phoneVerifyServiceError = t(
        "Не удалось связаться с сервисом подтверждения. Проверьте подключение и попробуйте ещё раз.",
        "Tasdiqlash xizmatiga ulanib bo‘lmadi. Internetni tekshirib, qayta urinib ko‘ring."
    )
    val phoneVerifyOpenTelegramError = t(
        "Не удалось открыть Telegram. Установите Telegram и попробуйте снова.",
        "Telegram'ni ochib bo‘lmadi. Telegram ilovasini o‘rnating va qayta urinib ko‘ring."
    )
    val switchAccountBtn = t("Сменить аккаунт", "Hisobni almashtirish")
    val phoneVerifiedBadge = t("Подтверждён через Telegram", "Telegram orqali tasdiqlangan")

    // Mandatory Delivery Address Onboarding & Address Management
    val addressSetupTitle = t("Укажите адрес доставки", "Yetkazib berish manzilini kiriting")
    val addressSetupSubtitle = t(
        "Сохраните первый адрес для доставки заказов GREENLEAF по Узбекистану.",
        "GREENLEAF buyurtmalarini yetkazib berish uchun birinchi manzilingizni saqlang."
    )
    val locationPermissionTitle = t("Геолокация для карты доставки", "Yetkazib berish xaritasi uchun joylashuv")
    val locationPermissionRationale = t(
        "GREENLEAF запрашивает доступ к местоположению только во время использования экрана адреса, чтобы центрировать карту и подсказать ближайшую улицу. В фоне координаты не собираются. При отказе вы сможете указать адрес вручную или на карте.",
        "GREENLEAF xaritani markazlashtirish va yaqin ko'chani aniqlash uchun joylashuvga faqat manzil tanlash ekranida ruxsat so'raydi. Fonda ma'lumot yig'ilmaydi. Rad etsangiz, manzilni qo'lda yoki xaritada belgilashingiz mumkin."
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
        "Гео-карта GREENLEAF (для фирменных тайлов Yandex MapKit добавьте ключ Mobile SDK в Secrets).",
        "GREENLEAF geo-xaritasi (Yandex MapKit tayllari uchun Secrets bo'limiga Mobile SDK kalitini qo'shing)."
    )
    val mapLoadingTiles = t("Загрузка карты...", "Xarita yuklanmoqda...")
    val mapTileError = t(
        "Не удалось загрузить тайлы Yandex MapKit. Проверьте интернет или привязку ключа MapKit SDK.",
        "Yandex MapKit tayllarini yuklab bo'lmadi. Internet yoki MapKit SDK kaliti sozlamalarini tekshiring."
    )
    val mapRetryBtn = t("Повторить", "Qayta urinish")
    val mapOsmModeChip = t("Live Geo Map", "Live Geo Xarita")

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
    val homeDelivery = t("Курьером до двери", "Kuryer orqali uyga")
    val storePickup = t("Самовывоз из магазина Greenleaf", "Greenleaf do'konidan olib ketish")
    val selectStore = t("Выберите филиал", "Filialni tanlang")
    val paymentMethodTitle = t("Способ оплаты", "To'lov usuli")
    val orderCommentLabel = t("Комментарий к заказу (необязательно)", "Buyurtma izohi (ixtiyoriy)")
    val orderSummary = t("Состав заказа", "Buyurtma tarkibi")
    val confirmOrderBtn = t("Подтвердить заказ", "Buyurtmani tasdiqlash")
    val onlinePaymentNotice = t(
        "Демо-режим онлайн-оплаты: реальное списание средств не производится.",
        "Onlayn to'lov demo-rejimi: haqiqiy pul yechilmaydi."
    )
    val orderSuccessTitle = t("Заказ оформлен!", "Buyurtma qabul qilindi!")
    val orderNumberLabel = t("Номер заказа", "Buyurtma raqami")
    val viewOrdersBtn = t("Перейти к заказам", "Buyurtmalarga o'tish")
    val continueShopping = t("Продолжить покупки", "Xaridni davom ettirish")

    // Profile, Orders, Notifications, Settings, Support
    val editProfile = t("Редактировать профиль", "Profilni tahrirlash")
    val save = t("Сохранить", "Saqlash")
    val cancel = t("Отмена", "Bekor qilish")
    val orderHistory = t("История заказов", "Buyurtmalar tarixi")
    val noOrdersYet = t("У вас пока нет заказов", "Sizda hali buyurtmalar yo'q")
    val savedAddressesTitle = t("Сохранённые адреса", "Saqlangan manzillar")
    val addAddress = t("Добавить адрес", "Manzil qo'shish")
    val languageLabel = t("Язык интерфейса", "Interfeys tili")
    val themeLabel = t("Тема оформления", "Mavzu ko'rinishi")
    val themeSystem = t("Системная", "Tizim")
    val themeLight = t("Светлая", "Yorug'")
    val themeDark = t("Тёмная", "Qorong'i")
    val notificationsTitle = t("Уведомления о заказах", "Buyurtma bildirishnomalari")
    val enableNotifications = t("Разрешить push-уведомления", "Push-bildirishnomalarga ruxsat")
    val supportTitle = t("Поддержка Greenleaf Узбекистан", "Greenleaf O'zbekiston qo'llab-quvvatlash")
    val supportBrandTitle = "GREENLEAF Uzbekistan"
    val supportDepartment = t("Центральная служба поддержки", "Markaziy qo'llab-quvvatlash xizmati")
    val supportPhone = "+998 99 133 74 211"
    val supportWorkingHoursLabel = t("Режим работы", "Ish vaqti")
    val supportWorkingHours = t("Ежедневно, 10:00–18:00", "Har kuni, 10:00–18:00")
    val supportCallBtn = t("Позвонить в поддержку", "Qo'ng'iroq qilish")
    val supportOnlyCentralNote = t(
        "Официальная центральная линия поддержки клиентов GREENLEAF в Узбекистане по вопросам заказов, доставки и защиты данных.",
        "O'zbekistondagi GREENLEAF mijozlarni qo'llab-quvvatlash markaziy liniyasi — buyurtmalar, yetkazib berish va ma'lumotlar himoyasi bo'yicha."
    )
    val logout = t("Выйти из аккаунта", "Hisobdan chiqish")
    val cancelOrder = t("Отменить заказ", "Buyurtmani bekor qilish")
    val adminPanelEntry = t("Админ-панель и аналитика", "Admin panel va analitika")

    // Admin Panel & RBAC
    val adminTitle = t("Админ-панель GREENLEAF", "GREENLEAF Admin paneli")
    val adminTabAnalytics = t("Аналитика", "Analitika")
    val adminTabInventory = t("Товары", "Mahsulotlar")
    val adminTabOrders = t("Заказы", "Buyurtmalar")
    val adminTabCustomers = t("Клиенты", "Mijozlar")
    val adminTabCatalogMeta = t("Категории/Бренды", "Kategoriyalar")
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
    val deleteAccountDialogTitle = t("Удалить аккаунт GREENLEAF?", "GREENLEAF akkountini o'chirasizmi?")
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

    fun paymentLabel(method: PaymentMethod): String = when (method) {
        PaymentMethod.CASH -> t("Наличными при получении", "Qabul qilishda naqd pul")
        PaymentMethod.CARD -> t("Картой курьеру (Humo / Uzcard)", "Kuryer orqali karta (Humo / Uzcard)")
        PaymentMethod.ONLINE_PLACEHOLDER -> t("Онлайн-оплата (Демо-шлюз)", "Onlayn to'lov (Demo-shlyuz)")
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
