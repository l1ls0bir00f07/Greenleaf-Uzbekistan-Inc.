package com.example.data

object GreenleafSeedData {
    const val BOOTSTRAP_ADMIN_EMAIL = "l1ls0bir00f07@gmail.com"
    const val FREE_DELIVERY_THRESHOLD_UZS = 300_000L
    const val STANDARD_DELIVERY_FEE_UZS = 25_000L

    val uzbekistanCities = listOf(
        "Ташкент",
        "Самарканд",
        "Бухара",
        "Фергана",
        "Наманган",
        "Андижан",
        "Нукус",
        "Карши",
        "Навои",
        "Ургенч"
    )

    val pickupStores = listOf(
        "Пункт выдачи Fargo — Ташкент",
        "Пункт выдачи Fargo — Самарканд",
        "Пункт выдачи Fargo — Бухара",
        "Пункт выдачи Fargo — Фергана",
        "Пункт выдачи Fargo — Нукус",
        "Пункт выдачи Fargo — Наманган",
        "Пункт выдачи Fargo — Андижан",
        "Пункт выдачи Fargo — Карши",
        "Пункт выдачи Fargo — Навои",
        "Пункт выдачи Fargo — Ургенч"
    )

    val deliveryPartnersPlanned = listOf(
        "Fargo",
        "EMU Express",
        "BTS Express",
        "Uchar Express"
    )

    val categories: List<CategoryItem> = listOf(
        CategoryItem(
            id = "cat_decorative",
            nameRu = "Декоративная косметика",
            nameUz = "Dekorativ kosmetika",
            subtitleRu = "Демо-каталог: тон, помады и тушь",
            subtitleUz = "Demo-katalog: ton, lab bo'yoqlari va tush",
            imageKey = "img_cat_cosmetics",
            sortOrder = 1L,
            active = true
        ),
        CategoryItem(
            id = "cat_skincare",
            nameRu = "Уход за кожей и красота",
            nameUz = "Teri parvarishi va go'zallik",
            subtitleRu = "Демо-каталог: сыворотки, кремы и маски",
            subtitleUz = "Demo-katalog: zardoblar, kremlar va niqoblar",
            imageKey = "img_hero_botanical",
            sortOrder = 2L,
            active = true
        ),
        CategoryItem(
            id = "cat_hygiene",
            nameRu = "Личная гигиена",
            nameUz = "Shaxsiy gigiyena",
            subtitleRu = "Демо-каталог: гели, зубные пасты и уход",
            subtitleUz = "Demo-katalog: gellar, tish pastalari va parvarish",
            imageKey = "img_cat_cosmetics",
            sortOrder = 3L,
            active = true
        ),
        CategoryItem(
            id = "cat_household",
            nameRu = "Товары для дома",
            nameUz = "Uy-ro'zg'or mahsulotlari",
            subtitleRu = "Демо-каталог: эко-средства для стирки и уборки",
            subtitleUz = "Demo-katalog: kir yuvish va tozalash vositalari",
            imageKey = "img_cat_home_wellness",
            sortOrder = 4L,
            active = true
        ),
        CategoryItem(
            id = "cat_wellness",
            nameRu = "Чай, витамины и здоровье",
            nameUz = "Choy, vitaminlar va salomatlik",
            subtitleRu = "Демо-каталог: травяные сборы и напитки",
            subtitleUz = "Demo-katalog: o'simlik choylari va ichimliklar",
            imageKey = "img_cat_home_wellness",
            sortOrder = 5L,
            active = true
        ),
        CategoryItem(
            id = "cat_baby",
            nameRu = "Товары для детей и малышей",
            nameUz = "Bolalar va chaqaloqlar uchun",
            subtitleRu = "Демо-каталог: бережный детский уход",
            subtitleUz = "Demo-katalog: bolalar uchun yumshoq parvarish",
            imageKey = "img_cat_family_kitchen",
            sortOrder = 6L,
            active = true
        ),
        CategoryItem(
            id = "cat_footwear",
            nameRu = "Обувь",
            nameUz = "Poyabzal",
            subtitleRu = "Демо-каталог: комфортная повседневная обувь",
            subtitleUz = "Demo-katalog: qulay kundalik poyabzal",
            imageKey = "img_cat_family_kitchen",
            sortOrder = 7L,
            active = true
        ),
        CategoryItem(
            id = "cat_kitchen",
            nameRu = "Посуда и товары для кухни",
            nameUz = "Idish-tovoq va oshxona buyumlari",
            subtitleRu = "Демо-каталог: керамика и кухонные принадлежности",
            subtitleUz = "Demo-katalog: keramika va oshxona anjomlari",
            imageKey = "img_cat_family_kitchen",
            sortOrder = 8L,
            active = true
        )
    )

    val brands: List<BrandItem> = listOf(
        BrandItem(
            id = "brand_sealuxe",
            name = "SEALUXE",
            taglineRu = "Премиальный уход за кожей и декоративная косметика",
            taglineUz = "Premium teri parvarishi va dekorativ kosmetika",
            active = true,
            sortOrder = 1L
        ),
        BrandItem(
            id = "brand_ilife",
            name = "iLIFE",
            taglineRu = "Экологичные решения для дома и чистоты",
            taglineUz = "Uy va tozalik uchun ekologik yechimlar",
            active = true,
            sortOrder = 2L
        ),
        BrandItem(
            id = "brand_carich",
            name = "CARICH",
            taglineRu = "Ежедневная забота о всей семье",
            taglineUz = "Butun oila uchun kundalik g'amxo'rlik",
            active = true,
            sortOrder = 3L
        ),
        BrandItem(
            id = "brand_nilrich",
            name = "NILRICH",
            taglineRu = "Функциональное питание, чай и баланс",
            taglineUz = "Funksional ovqatlanish, choy va muvozanat",
            active = true,
            sortOrder = 4L
        ),
        BrandItem(
            id = "brand_kardli",
            name = "KARDLI",
            taglineRu = "Эстетика кухни и уютные детали интерьера",
            taglineUz = "Oshxona estetikasi va shinam interyer detallari",
            active = true,
            sortOrder = 5L
        ),
        BrandItem(
            id = "brand_yibelle",
            name = "YIBELLE",
            taglineRu = "Лёгкость шага и комфортная обувь",
            taglineUz = "Yengil qadam va qulay poyabzal",
            active = true,
            sortOrder = 6L
        )
    )

    val products: List<ProductItem> = listOf(
        ProductItem(
            id = "prod_sealuxe_serum",
            nameRu = "Ботаническая сыворотка для сияния (Демо)",
            nameUz = "Yorqinlik uchun botanik zardob (Demo)",
            brand = "SEALUXE",
            categoryId = "cat_skincare",
            descriptionRu = "Демонстрационная карточка товара. Лёгкая увлажняющая сыворотка с растительными экстрактами для ежедневного утреннего и вечернего ритуала ухода.",
            descriptionUz = "Namoyish mahsulot kartochkasi. Kundalik ertalabki va kechki parvarish uchun o'simlik ekstraktli yengil namlantiruvchi zardob.",
            priceUzs = 245_000L,
            originalPriceUzs = 295_000L,
            stock = 24L,
            popularity = 98L,
            imageKey = "img_hero_botanical",
            specs = listOf(
                "Объём / Hajmi: 30 мл",
                "Серия / Seriya: SEALUXE Botanical",
                "Текстура / Tekstura: Лёгкая эмульсия",
                "Применение / Qo'llanilishi: Утро и вечер"
            ),
            featuredTag = "bestseller",
            active = true
        ),
        ProductItem(
            id = "prod_sealuxe_cream",
            nameRu = "Питательный крем для лица (Демо)",
            nameUz = "Yuz uchun oziqlantiruvchi krem (Demo)",
            brand = "SEALUXE",
            categoryId = "cat_skincare",
            descriptionRu = "Демонстрационная карточка товара. Бархатистый крем для глубокого комфорта кожи и поддержания естественного водного баланса.",
            descriptionUz = "Namoyish mahsulot kartochkasi. Terining tabiiy namlik muvozanatini saqlash uchun baxmaldek yumshoq krem.",
            priceUzs = 210_000L,
            originalPriceUzs = 0L,
            stock = 18L,
            popularity = 91L,
            imageKey = "img_hero_botanical",
            specs = listOf(
                "Объём / Hajmi: 50 мл",
                "Формат / Format: Стеклянная баночка",
                "Тип кожи / Teri turi: Нормальная и сухая"
            ),
            featuredTag = "recommended",
            active = true
        ),
        ProductItem(
            id = "prod_sealuxe_lipstick",
            nameRu = "Матовая помада Velvet Terracotta (Демо)",
            nameUz = "Velvet Terracotta mat lab bo'yog'i (Demo)",
            brand = "SEALUXE",
            categoryId = "cat_decorative",
            descriptionRu = "Демонстрационная карточка товара. Стойкий сатиново-матовый оттенок с комфортным нанесением в течение всего дня.",
            descriptionUz = "Namoyish mahsulot kartochkasi. Kun bo'yi qulay surtiladigan barqaror mat tus.",
            priceUzs = 135_000L,
            originalPriceUzs = 165_000L,
            stock = 32L,
            popularity = 94L,
            imageKey = "img_cat_cosmetics",
            specs = listOf(
                "Вес / Og'irligi: 3.8 г",
                "Финиш / Finish: Бархатный матовый",
                "Оттенок / Rang: 04 Terracotta"
            ),
            featuredTag = "bestseller",
            active = true
        ),
        ProductItem(
            id = "prod_sealuxe_cushion",
            nameRu = "Тональный кушон Soft Glow (Демо)",
            nameUz = "Soft Glow tonal kushon (Demo)",
            brand = "SEALUXE",
            categoryId = "cat_decorative",
            descriptionRu = "Демонстрационная карточка товара. Невесомое выравнивающее покрытие для естественного свежего тона лица.",
            descriptionUz = "Namoyish mahsulot kartochkasi. Yuz rangini tabiiy tekislovchi yengil qoplama.",
            priceUzs = 260_000L,
            originalPriceUzs = 0L,
            stock = 14L,
            popularity = 87L,
            imageKey = "img_cat_cosmetics",
            specs = listOf(
                "Вес / Og'irligi: 15 г + рефил",
                "Покрытие / Qoplama: Среднее, сияющее",
                "Оттенок / Rang: 02 Natural Ivory"
            ),
            featuredTag = "new",
            active = true
        ),
        ProductItem(
            id = "prod_carich_cleanser",
            nameRu = "Мягкий гель для душа Green Tea (Демо)",
            nameUz = "Green Tea yumshoq dush geli (Demo)",
            brand = "CARICH",
            categoryId = "cat_hygiene",
            descriptionRu = "Демонстрационная карточка товара. Деликатное очищение с освежающим ароматом зелёного чая и трав.",
            descriptionUz = "Namoyish mahsulot kartochkasi. Ko'k choy va o'tlarning tetiklantiruvchi ifori bilan mayin tozalash.",
            priceUzs = 78_000L,
            originalPriceUzs = 95_000L,
            stock = 45L,
            popularity = 89L,
            imageKey = "img_cat_cosmetics",
            specs = listOf(
                "Объём / Hajmi: 400 мл",
                "Аромат / Ifor: Зелёный чай и бергамот",
                "Подходит / Mos keladi: Ежедневный уход"
            ),
            featuredTag = "special",
            active = true
        ),
        ProductItem(
            id = "prod_carich_toothpaste",
            nameRu = "Травяная зубная паста Fresh Mint (Демо)",
            nameUz = "Fresh Mint o'simlik tish pastasi (Demo)",
            brand = "CARICH",
            categoryId = "cat_hygiene",
            descriptionRu = "Демонстрационная карточка товара. Бережная забота о полости рта с натуральной мятой и экстрактом шалфея.",
            descriptionUz = "Namoyish mahsulot kartochkasi. Tabiiy yalpiz va mavrak ekstrakti bilan og'iz bo'shlig'i parvarishi.",
            priceUzs = 48_000L,
            originalPriceUzs = 0L,
            stock = 60L,
            popularity = 93L,
            imageKey = "img_cat_home_wellness",
            specs = listOf(
                "Вес / Og'irligi: 140 г",
                "Вкус / Ta'mi: Свежая мята",
                "Упаковка / Qadoq: Семейный формат"
            ),
            featuredTag = "recommended",
            active = true
        ),
        ProductItem(
            id = "prod_ilife_detergent",
            nameRu = "Эко-гель для стирки iLIFE Botanical (Демо)",
            nameUz = "iLIFE Botanical eko kir yuvish geli (Demo)",
            brand = "iLIFE",
            categoryId = "cat_household",
            descriptionRu = "Демонстрационная карточка товара. Концентрированное средство на растительной основе для бережной стирки цветных и белых тканей.",
            descriptionUz = "Namoyish mahsulot kartochkasi. Rangli va oq matolarni ehtiyotkorlik bilan yuvish uchun o'simlik asosidagi konsentrat.",
            priceUzs = 115_000L,
            originalPriceUzs = 140_000L,
            stock = 38L,
            popularity = 96L,
            imageKey = "img_cat_home_wellness",
            specs = listOf(
                "Объём / Hajmi: 1000 мл",
                "Расход / Sarfi: До 35 стирок",
                "Аромат / Ifor: Герань и бергамот"
            ),
            featuredTag = "bestseller",
            active = true
        ),
        ProductItem(
            id = "prod_ilife_dish",
            nameRu = "Средство для мытья посуды Aloe & Lime (Демо)",
            nameUz = "Aloe & Lime idish yuvish vositasi (Demo)",
            brand = "iLIFE",
            categoryId = "cat_household",
            descriptionRu = "Демонстрационная карточка товара. Быстро смывается водой, подходит для мытья детской посуды и овощей (демо-описание).",
            descriptionUz = "Namoyish mahsulot kartochkasi. Suv bilan oson chayiladi, yumshoq o'simlik formulasi.",
            priceUzs = 58_000L,
            originalPriceUzs = 0L,
            stock = 52L,
            popularity = 85L,
            imageKey = "img_cat_home_wellness",
            specs = listOf(
                "Объём / Hajmi: 500 мл",
                "Дозатор / Dozator: Удобная помпа",
                "Формула / Formula: Мягкая для рук"
            ),
            featuredTag = "recommended",
            active = true
        ),
        ProductItem(
            id = "prod_nilrich_tea",
            nameRu = "Органический зелёный травяной чай (Демо)",
            nameUz = "Organik ko'k o'simlik choyi (Demo)",
            brand = "NILRICH",
            categoryId = "cat_wellness",
            descriptionRu = "Демонстрационная карточка товара. Купаж листового зелёного чая с мелиссой и мятой в герметичной металлической банке.",
            descriptionUz = "Namoyish mahsulot kartochkasi. Yalpiz va melissa bilan boyitilgan bargli ko'k choy.",
            priceUzs = 89_000L,
            originalPriceUzs = 110_000L,
            stock = 29L,
            popularity = 95L,
            imageKey = "img_cat_home_wellness",
            specs = listOf(
                "Вес / Og'irligi: 120 г",
                "Состав / Tarkibi: Зелёный чай, мята, мелисса",
                "Упаковка / Qadoq: Металлическая банка"
            ),
            featuredTag = "bestseller",
            active = true
        ),
        ProductItem(
            id = "prod_nilrich_balance",
            nameRu = "Комплекс ежедневного тонуса Daily Balance (Демо)",
            nameUz = "Daily Balance kundalik tonus majmuasi (Demo)",
            brand = "NILRICH",
            categoryId = "cat_wellness",
            descriptionRu = "Демонстрационная карточка товара. Пищевая добавка с растительными экстрактами для активного образа жизни (демо-карточка, не является лекарством).",
            descriptionUz = "Namoyish mahsulot kartochkasi. Faol hayot tarzi uchun o'simlik ekstraktli qo'shimcha (demo-kartochka).",
            priceUzs = 195_000L,
            originalPriceUzs = 0L,
            stock = 19L,
            popularity = 84L,
            imageKey = "img_cat_home_wellness",
            specs = listOf(
                "Количество / Soni: 60 капсул",
                "Курс / Kurs: 30 дней",
                "Упаковка / Qadoq: Тёмное стекло"
            ),
            featuredTag = "new",
            active = true
        ),
        ProductItem(
            id = "prod_carich_baby_lotion",
            nameRu = "Нежный детский лосьон с ромашкой (Демо)",
            nameUz = "Moychechakli yumshoq bolalar losyoni (Demo)",
            brand = "CARICH",
            categoryId = "cat_baby",
            descriptionRu = "Демонстрационная карточка товара. Увлажняющий детский лосьон с экстрактом ромашки и овса для ежедневного ухода после купания.",
            descriptionUz = "Namoyish mahsulot kartochkasi. Cho'milishdan keyin bolalar terisini parvarish qilish uchun moychechak va suli ekstraktli losyon.",
            priceUzs = 92_000L,
            originalPriceUzs = 112_000L,
            stock = 27L,
            popularity = 90L,
            imageKey = "img_cat_family_kitchen",
            specs = listOf(
                "Объём / Hajmi: 200 мл",
                "Возраст / Yosh: 0+",
                "Отдушка / Ifor: Без резких ароматов"
            ),
            featuredTag = "special",
            active = true
        ),
        ProductItem(
            id = "prod_carich_baby_wipes",
            nameRu = "Детские влажные салфетки Pure Water (Демо)",
            nameUz = "Pure Water bolalar nam salfetkalari (Demo)",
            brand = "CARICH",
            categoryId = "cat_baby",
            descriptionRu = "Демонстрационная карточка товара. Мягкое нетканое полотно с очищенной водой для чувствительной кожи малыша.",
            descriptionUz = "Namoyish mahsulot kartochkasi. Bolalar nozik terisi uchun tozalangan suvli yumshoq salfetkalar.",
            priceUzs = 32_000L,
            originalPriceUzs = 0L,
            stock = 80L,
            popularity = 88L,
            imageKey = "img_cat_family_kitchen",
            specs = listOf(
                "Количество / Soni: 80 шт.",
                "Клапан / Qopqoq: Герметичная крышка",
                "Материал / Material: Мягкий хлопок"
            ),
            featuredTag = "recommended",
            active = true
        ),
        ProductItem(
            id = "prod_yibelle_sneakers",
            nameRu = "Дышащие повседневные кроссовки YIBELLE Air (Демо)",
            nameUz = "YIBELLE Air nafas oluvchi krossovka (Demo)",
            brand = "YIBELLE",
            categoryId = "cat_footwear",
            descriptionRu = "Демонстрационная карточка товара. Ультралёгкая текстильная пара с амортизирующей подошвой для долгих прогулок по городу.",
            descriptionUz = "Namoyish mahsulot kartochkasi. Shahar bo'ylab uzoq yurishlar uchun yengil va yumshoq taglikli poyabzal.",
            priceUzs = 340_000L,
            originalPriceUzs = 410_000L,
            stock = 12L,
            popularity = 86L,
            imageKey = "img_cat_family_kitchen",
            specs = listOf(
                "Размеры / O'lchamlar: 36 – 43",
                "Материал верха / Ustki qismi: Дышащий трикотаж",
                "Подошва / Taglik: Лёгкий EVA"
            ),
            featuredTag = "special",
            active = true
        ),
        ProductItem(
            id = "prod_yibelle_slippers",
            nameRu = "Домашние эргономичные тапочки Soft Step (Демо)",
            nameUz = "Soft Step uy shippaklari (Demo)",
            brand = "YIBELLE",
            categoryId = "cat_footwear",
            descriptionRu = "Демонстрационная карточка товара. Мягкие нескользящие тапочки с анатомической поддержкой свода стопы.",
            descriptionUz = "Namoyish mahsulot kartochkasi. Sirpanmaydigan va oyoq uchun qulay uy shippaklari.",
            priceUzs = 125_000L,
            originalPriceUzs = 0L,
            stock = 34L,
            popularity = 82L,
            imageKey = "img_cat_family_kitchen",
            specs = listOf(
                "Размеры / O'lchamlar: 36 – 44",
                "Цвет / Rang: Тёплый бежевый",
                "Уход / Parvarish: Можно мыть"
            ),
            featuredTag = "new",
            active = true
        ),
        ProductItem(
            id = "prod_kardli_bowls",
            nameRu = "Набор матовых керамических пиал Kardli (3 шт.) (Демо)",
            nameUz = "Kardli mat keramika piyolalar to'plami (3 dona) (Demo)",
            brand = "KARDLI",
            categoryId = "cat_kitchen",
            descriptionRu = "Демонстрационная карточка товара. Минималистичная посуда из матовой керамики в природных оттенках для сервировки стола.",
            descriptionUz = "Namoyish mahsulot kartochkasi. Dasturxon bezagi uchun tabiiy rangdagi mat keramik idishlar to'plami.",
            priceUzs = 175_000L,
            originalPriceUzs = 215_000L,
            stock = 21L,
            popularity = 92L,
            imageKey = "img_cat_family_kitchen",
            specs = listOf(
                "Комплект / To'plam: 3 пиалы по 450 мл",
                "Материал / Material: Высокотемпературная керамика",
                "СВЧ и ПММ / Mikroto'lqinli pech: Да"
            ),
            featuredTag = "bestseller",
            active = true
        ),
        ProductItem(
            id = "prod_kardli_bamboo",
            nameRu = "Набор кухонных лопаток из бамбука (3 предм.) (Демо)",
            nameUz = "Bambuk oshxona kurakchalari to'plami (3 dona) (Demo)",
            brand = "KARDLI",
            categoryId = "cat_kitchen",
            descriptionRu = "Демонстрационная карточка товара. Экологичные кухонные приборы из натурального бамбука, бережные к антипригарной посуде.",
            descriptionUz = "Namoyish mahsulot kartochkasi. Yopishmaydigan qozon va tovalar uchun tabiiy bambukdan yasalgan oshxona anjomlari.",
            priceUzs = 72_000L,
            originalPriceUzs = 0L,
            stock = 40L,
            popularity = 83L,
            imageKey = "img_cat_family_kitchen",
            specs = listOf(
                "Материал / Material: 100% натуральный бамбук",
                "Количество / Soni: 3 предмета",
                "Длина / Uzunligi: 30 см"
            ),
            featuredTag = "new",
            active = true
        )
    )

    val homeBanners: List<HomeBannerItem> = listOf(
        HomeBannerItem(
            id = "banner_hero_botanical",
            kind = HomeBannerKind.HERO.code,
            titleRu = "Природа в каждой детали",
            titleUz = "Har bir detalda tabiat",
            subtitleRu = "Откройте повседневные средства для красоты, здоровья и дома.",
            subtitleUz = "Go'zallik, salomatlik va uy uchun kundalik vositalarni kashf eting.",
            ctaLabelRu = "Перейти в каталог",
            ctaLabelUz = "Xarid qilish",
            imageKey = "img_hero_botanical",
            targetType = HomeBannerTargetType.CATALOG.code,
            targetValue = "",
            sortOrder = 1L,
            active = true
        ),
        HomeBannerItem(
            id = "banner_hero_wellness",
            kind = HomeBannerKind.HERO.code,
            titleRu = "Забота о доме и семье",
            titleUz = "Uy va oila g'amxo'rligi",
            subtitleRu = "Эко-формулы iLIFE, натуральные чаи NILRICH и уход CARICH.",
            subtitleUz = "iLIFE eko-formulalari, NILRICH tabiiy choylari va CARICH parvarishi.",
            ctaLabelRu = "Перейти в каталог",
            ctaLabelUz = "Xarid qilish",
            imageKey = "img_cat_home_wellness",
            targetType = HomeBannerTargetType.CATALOG.code,
            targetValue = "",
            sortOrder = 2L,
            active = true
        )
    )
}
