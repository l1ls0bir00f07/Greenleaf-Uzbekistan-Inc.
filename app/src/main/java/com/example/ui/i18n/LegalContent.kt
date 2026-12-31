package com.example.ui.i18n

import androidx.compose.runtime.Immutable
import com.example.data.AppLanguage
import com.example.data.LegalMetadata

@Immutable
data class LegalSection(
    val number: Int,
    val title: String,
    val body: String
)

object LegalContent {

    fun termsSections(lang: AppLanguage): List<LegalSection> =
        if (lang == AppLanguage.UZ) uzTermsSections else ruTermsSections

    fun privacySections(lang: AppLanguage): List<LegalSection> =
        if (lang == AppLanguage.UZ) uzPrivacySections else ruPrivacySections

    private val ruTermsSections: List<LegalSection> = listOf(
        LegalSection(
            1,
            "Общие положения",
            "Настоящие Условия использования (редакция ${LegalMetadata.TERMS_VERSION} от ${LegalMetadata.LAST_UPDATED_ISO}) устанавливают официальный порядок использования мобильного приложения TAVEN (далее — «Приложение») и приобретения товаров на территории Республики Узбекистан. Актуальные реквизиты Оператора предоставляются по официальному запросу в Службу поддержки TAVEN."
        ),
        LegalSection(
            2,
            "Принятие условий и внесение изменений",
            "Регистрация, авторизация, подтверждение контактного номера либо нажатие кнопки согласия означают полное и безоговорочное принятие Пользователем настоящих Условий в соответствии с законодательством Республики Узбекистан. Оператор вправе вносить изменения в документ; при существенном обновлении Приложение уведомляет Пользователя и запрашивает повторное подтверждение."
        ),
        LegalSection(
            3,
            "Требования к пользователям",
            "Оформлять заказы в Приложении вправе полностью дееспособные физические лица, достигшие 18-летнего возраста, а также надлежащим образом уполномоченные представители юридических лиц. Используя Приложение, Пользователь подтверждает соответствие указанным требованиям."
        ),
        LegalSection(
            4,
            "Учётная запись и аутентификация",
            "Доступ к функциональности оформления заказов предоставляется после прохождения аутентификации и обязательного подтверждения действующего номера мобильного телефона Республики Узбекистан (+998). Пользователь несёт ответственность за сохранность учётных данных и достоверность предоставленной информации, включая имя, фамилию, адрес электронной почты и контактный телефон."
        ),
        LegalSection(
            5,
            "Безопасность и разграничение доступа",
            "В Приложении применяется строгое разграничение прав доступа между Пользователями и уполномоченными сотрудниками Оператора. Каждому Пользователю доступен исключительно его собственный профиль, корзина, избранное, адреса доставки и история заказов. Любые попытки несанкционированного доступа, вмешательства в работу сервиса или обхода защитных механизмов строго запрещены."
        ),
        LegalSection(
            6,
            "Ассортимент, описания и наличие товаров",
            "Изображения, описания, состав и характеристики товаров в каталоге носят информационный характер. Фактическое наличие позиций на складе и комплектность подтверждаются Оператором при обработке заказа. В случае временного отсутствия позиции Оператор уведомляет Пользователя для согласования замены либо отмены заказа."
        ),
        LegalSection(
            7,
            "Цены, валюта и специальные предложения",
            "Все расчётные цены отображаются в национальной валюте Республики Узбекистан — узбекских сумах (UZS). Оператор оставляет за собой право изменять стоимость товаров и условия акций до момента подтверждения заказа. После подтверждения заказа итоговая стоимость зафиксированных в нём позиций изменению не подлежит. Информация о скидках и пороге бесплатной доставки отображается в корзине до оформления."
        ),
        LegalSection(
            8,
            "Оформление и подтверждение заказа",
            "Заказ считается принятым к обработке после корректного заполнения данных получателя, указания адреса доставки (либо пункта самовывоза), выбора способа оплаты и присвоения уникального номера заказа. При необходимости Оператор вправе уточнить детали заказа по телефону +998 91 337 42 11."
        ),
        LegalSection(
            9,
            "Адрес доставки и использование геолокации",
            "Для осуществления курьерской доставки Пользователь указывает действительный адрес на территории Республики Узбекистан (город, район, улица, дом и дополнительные ориентиры). Доступ к службам геолокации запрашивается исключительно с предварительного согласия Пользователя во время активного использования соответствующего экрана. При отказе в доступе адрес может быть указан вручную или выбран непосредственно на карте."
        ),
        LegalSection(
            10,
            "Условия и сроки доставки",
            "Доставка осуществляется через партнёрские почтово-логистические службы (в приоритете — сеть Fargo, по мере подключения партнёров) либо путём самовывоза из пунктов выдачи в обслуживаемых городах Республики Узбекистан. Расчётные сроки и стоимость доставки доводятся до сведения Пользователя до момента подтверждения заказа. Сроки могут быть скорректированы при неблагоприятных погодных, дорожных или иных объективных обстоятельствах."
        ),
        LegalSection(
            11,
            "Порядок оплаты",
            "Оплата заказов осуществляется исключительно безналично банковской картой онлайн через защищённые платёжные сервисы. Оплата наличными или картой курьеру не производится. Электронные платежи обрабатываются исключительно через лицензированных платёжных операторов Республики Узбекистан с соблюдением применимых стандартов безопасности. Оператор не запрашивает PIN-коды, CVV/CVC и одноразовые пароли банковских карт вне защищённого платёжного шлюза."
        ),
        LegalSection(
            12,
            "Приёмка и проверка товара",
            "При получении заказа Пользователь обязан проверить целостность упаковки, соответствие наименований, количество и внешний вид товаров. Подтверждение получения заказа свидетельствует об отсутствии видимых повреждений и неполной комплектности на момент передачи."
        ),
        LegalSection(
            13,
            "Отмена заказа, возврат и обмен",
            "Пользователь вправе самостоятельно отменить заказ в статусе «Ожидает» в разделе «История заказов». Возврат и обмен товаров надлежащего и ненадлежащего качества (с учётом установленных законодательством ограничений для отдельных категорий, включая косметические средства и предметы личной гигиены) осуществляются в соответствии с Законом Республики Узбекистан «О защите прав потребителей»."
        ),
        LegalSection(
            14,
            "Качество продукции и отказ от медицинских рекомендаций",
            "Оператор реализует продукцию от официальных поставщиков и производителей. Документы, подтверждающие соответствие продукции установленным требованиям (если применимо), предоставляются по запросу через Службу поддержки. Информация о товарах в Приложении не является медицинской консультацией или рекомендацией по лечению."
        ),
        LegalSection(
            15,
            "Правила добросовестного использования",
            "Пользователю запрещается: применять автоматизированные средства сбора информации (парсинг, скрейпинг), оформлять заведомо фиктивные заказы, предпринимать попытки нарушения работоспособности инфраструктуры, искажать передаваемые запросы, а также выдавать себя за представителей Оператора или третьих лиц. Оператор вправе ограничить доступ к учётной записи при выявлении нарушений."
        ),
        LegalSection(
            16,
            "Интеллектуальная собственность",
            "Товарный знак TAVEN, фирменное оформление, тексты, графические материалы, элементы интерфейса и программное обеспечение Приложения охраняются законодательством об интеллектуальной собственности. Воспроизведение, распространение, модификация или коммерческое использование указанных объектов без письменного согласия правообладателя запрещены."
        ),
        LegalSection(
            17,
            "Персональные данные",
            "Порядок сбора, обработки, хранения, защиты и удаления персональных данных Пользователя регулируется Политикой конфиденциальности TAVEN, являющейся неотъемлемой частью настоящих Условий."
        ),
        LegalSection(
            18,
            "Ограничение ответственности и форс-мажор",
            "Оператор принимает разумные меры для поддержания стабильной работы Приложения, однако не несёт ответственности за сбои на стороне операторов связи, интернет-провайдеров, сторонних картографических или платёжных сервисов, а также за неисполнение обязательств вследствие обстоятельств непреодолимой силы (форс-мажор). Совокупная ответственность Оператора по подтверждённому заказу ограничивается фактически оплаченной Пользователем стоимостью соответствующего товара, если иное прямо не предусмотрено законодательством."
        ),
        LegalSection(
            19,
            "Применимое право и разрешение споров",
            "Настоящие Условия регулируются и толкуются в соответствии с законодательством Республики Узбекистан. Все разногласия подлежат предварительному досудебному урегулированию путём направления обращения в Центральную службу поддержки TAVEN. При недостижении соглашения спор передаётся на рассмотрение компетентного суда Республики Узбекистан."
        ),
        LegalSection(
            20,
            "Контактная информация",
            "Центральная служба поддержки TAVEN:\n" +
                "• Телефон: +998 91 337 42 11\n" +
                "• Режим работы: ежедневно, с 10:00 до 18:00\n" +
                "• Официальный чат поддержки доступен в разделе «Профиль → Поддержка»."
        )
    )

    private val uzTermsSections: List<LegalSection> = listOf(
        LegalSection(
            1,
            "Umumiy qoidalar",
            "Ushbu Foydalanish shartlari (${LegalMetadata.TERMS_VERSION}-tahrir, ${LegalMetadata.LAST_UPDATED_ISO}) TAVEN mobil ilovasidan (keyingi o'rinlarda — «Ilova») foydalanish hamda O'zbekiston Respublikasi hududida tovarlarni xarid qilishning rasmiy tartibini belgilaydi. Operatorning amaldagi rekvizitlari TAVEN Qo'llab-quvvatlash xizmatiga rasmiy so'rov yuborish orqali taqdim etiladi."
        ),
        LegalSection(
            2,
            "Shartlarni qabul qilish va o'zgartirishlar",
            "Ro'yxatdan o'tish, avtorizatsiya, aloqa raqamini tasdiqlash yoki rozilik tugmasini bosish O'zbekiston Respublikasi qonunchiligiga muvofiq ushbu Shartlarni to'liq qabul qilishni anglatadi. Operator hujjatga o'zgartirishlar kiritish huquqiga ega; muhim yangilanishlarda Ilova davom etishdan oldin qayta rozilik so'raydi."
        ),
        LegalSection(
            3,
            "Foydalanuvchilarga qo'yiladigan talablar",
            "Ilova orqali buyurtma berish 18 yoshga to'lgan, to'liq muomala layoqatiga ega jismoniy shaxslarga hamda tegishli vakolatga ega yuridik shaxs vakillariga ruxsat etiladi."
        ),
        LegalSection(
            4,
            "Hisob qaydnomasi va autentifikatsiya",
            "Buyurtmalarni rasmiylashtirish imkoniyati autentifikatsiyadan o'tgandan va O'zbekiston Respublikasining amaldagi mobil telefon raqami (+998) tasdiqlangandan so'ng taqdim etiladi. Foydalanuvchi o'z hisob ma'lumotlarining xavfsizligi hamda kiritilgan ism, familiya, elektron pochta va telefon raqamining to'g'riligi uchun javobgardir."
        ),
        LegalSection(
            5,
            "Xavfsizlik va kirish huquqlarini ajratish",
            "Ilovada Foydalanuvchilar va Operatorning vakolatli xodimlari o'rtasida qat'iy kirish huquqlari ajratilishi amal qiladi. Har bir Foydalanuvchi faqat o'z profili, savati, sevimlilari, manzillari va buyurtmalar tarixiga kira oladi. Ruxsatsiz kirish yoki himoya mexanizmlarini chetlab o'tishga urinishlar qat'iyan man etiladi."
        ),
        LegalSection(
            6,
            "Assortiment, tavsif va mavjudlik",
            "Katalogdagi rasmlar, tavsiflar va texnik xususiyatlar ma'lumot berish xarakteriga ega. Tovarlarning ombordagi amaldagi mavjudligi buyurtmani qayta ishlash bosqichida Operator tomonidan tasdiqlanadi. Pozitsiya vaqtincha mavjud bo'lmaganda, Operator almashtirish yoki bekor qilishni kelishish uchun Foydalanuvchi bilan bog'lanadi."
        ),
        LegalSection(
            7,
            "Narxlar, valyuta va maxsus takliflar",
            "Barcha narxlar O'zbekiston Respublikasining milliy valyutasi — so'mda (UZS) ko'rsatiladi. Operator buyurtma tasdiqlangunga qadar narxlar va aksiya shartlarini o'zgartirish huquqiga ega. Tasdiqlangan buyurtmadagi narxlar o'zgarmaydi."
        ),
        LegalSection(
            8,
            "Buyurtmani rasmiylashtirish va tasdiqlash",
            "Buyurtma qabul qiluvchi ma'lumotlari, yetkazib berish manzili (yoki olib ketish nuqtasi) va to'lov usuli kiritilib, noyob buyurtma raqami berilgandan so'ng qabul qilingan hisoblanadi. Zarurat tug'ilganda Operator +998 91 337 42 11 raqami orqali tafsilotlarni aniqlashtirishi mumkin."
        ),
        LegalSection(
            9,
            "Yetkazib berish manzili va geolokatsiya",
            "Kuryer yetkazib berishi uchun Foydalanuvchi O'zbekiston Respublikasidagi amaldagi manzilni (shahar, tuman, ko'cha, uy) ko'rsatadi. Joylashuv xizmatlariga ruxsat faqat Foydalanuvchining oldindan bergan roziligi bilan, tegishli ekran ochiq bo'lgan paytda so'raladi. Ruxsat berilmasa, manzilni qo'lda yoki xaritada kiritish mumkin."
        ),
        LegalSection(
            10,
            "Yetkazib berish shartlari va muddatlari",
            "Yetkazib berish hamkor pochta-logistika xizmatlari (ustuvor hamkor — Fargo tarmog'i) orqali yoki O'zbekiston Respublikasining xizmat ko'rsatiladigan shaharlaridagi olib ketish punktlaridan amalga oshiriladi. Taxminiy muddat va narx buyurtmani tasdiqlashdan oldin ko'rsatiladi."
        ),
        LegalSection(
            11,
            "To'lov tartibi",
            "Buyurtmalar uchun to'lov faqat bank kartasi orqali onlayn tarzda amalga oshiriladi; naqd pul va kuryerga karta orqali to'lov qabul qilinmaydi. Elektron to'lovlar faqat O'zbekiston Respublikasida litsenziyalangan to'lov operatorlari orqali amalga oshiriladi. Operator himoyalangan to'lov shlyuzidan tashqarida bank kartasining PIN, CVV/CVC yoki bir martalik kodlarini so'ramaydi."
        ),
        LegalSection(
            12,
            "Tovarni qabul qilish va tekshirish",
            "Buyurtmani olishda Foydalanuvchi qadoq butunligini, tovar nomlari, soni va tashqi ko'rinishini tekshirishi shart. Buyurtmani qabul qilib olish topshirish paytida ko'rinadigan nuqsonlar yo'qligini tasdiqlaydi."
        ),
        LegalSection(
            13,
            "Bekor qilish, qaytarish va almashtirish",
            "Foydalanuvchi «Kutilmoqda» maqomidagi buyurtmani «Buyurtmalar tarixi» bo'limida mustaqil bekor qilishi mumkin. Tovarlarni qaytarish va almashtirish O'zbekiston Respublikasining «Iste'molchilarning huquqlarini himoya qilish to'g'risida»gi Qonuniga muvofiq amalga oshiriladi."
        ),
        LegalSection(
            14,
            "Mahsulot sifati va tibbiy tavsiyalardan voz kechish",
            "Operator rasmiy yetkazib beruvchilar va ishlab chiqaruvchilar mahsulotlarini taklif etadi. Zarur muvofiqlik hujjatlari Qo'llab-quvvatlash xizmatiga so'rov yuborish orqali taqdim etiladi. Ilovadagi ma'lumotlar tibbiy maslahat hisoblanmaydi."
        ),
        LegalSection(
            15,
            "Halol foydalanish qoidalari",
            "Avtomatlashtirilgan ma'lumot yig'ish (parsing, skreyping), soxta buyurtmalar joylashtirish, tizim ishini izdan chiqarishga urinish, so'rovlarni soxtalashtirish hamda o'zini Operator vakili sifatida ko'rsatish qat'iyan taqiqlanadi. Qoidabuzarlik aniqlanganda Operator hisobga kirishni cheklash huquqiga ega."
        ),
        LegalSection(
            16,
            "Intellektual mulk",
            "TAVEN savdo belgisi, dizayn, matnlar, grafik materiallar, interfeys elementlari va dasturiy ta'minot intellektual mulk to'g'risidagi qonunchilik bilan himoyalangan. Huquq egasining yozma ruxsatisiz ulardan tijorat maqsadlarida foydalanish taqiqlanadi."
        ),
        LegalSection(
            17,
            "Shaxsga doir ma'lumotlar",
            "Shaxsiy ma'lumotlarni yig'ish, qayta ishlash, saqlash, himoya qilish va o'chirish tartibi ushbu Shartlarning ajralmas qismi bo'lgan TAVEN Maxfiylik siyosatida belgilanadi."
        ),
        LegalSection(
            18,
            "Javobgarlikni cheklash va fors-major",
            "Operator aloqa operatorlari, internet-provayderlar, tashqi xarita yoki to'lov xizmatlaridagi uzilishlar hamda yengib bo'lmas kuch (fors-major) holatlari uchun javobgar bo'lmaydi. Tasdiqlangan buyurtma bo'yicha javobgarlik, qonunchilikda boshqacha tartib nazarda tutilmagan bo'lsa, tegishli tovar uchun amalda to'langan summa bilan cheklanadi."
        ),
        LegalSection(
            19,
            "Qo'llaniladigan huquq va nizolarni hal qilish",
            "Ushbu Shartlar O'zbekiston Respublikasi qonunchiligiga muvofiq tartibga solinadi. Barcha nizolar avvalo TAVEN Markaziy qo'llab-quvvatlash xizmati orqali sudgacha tartibda ko'rib chiqiladi, kelishuvga erishilmaganda vakolatli sudda hal etiladi."
        ),
        LegalSection(
            20,
            "Aloqa ma'lumotlari",
            "TAVEN Markaziy qo'llab-quvvatlash xizmati:\n" +
                "• Telefon: +998 91 337 42 11\n" +
                "• Ish vaqti: har kuni, 10:00–18:00\n" +
                "• Rasmiy operator chati «Profil → Qo'llab-quvvatlash» bo'limida mavjud."
        )
    )

    private val ruPrivacySections: List<LegalSection> = listOf(
        LegalSection(
            1,
            "Общие положения",
            "Настоящая Политика конфиденциальности (редакция ${LegalMetadata.PRIVACY_VERSION} от ${LegalMetadata.LAST_UPDATED_ISO}) определяет порядок обработки и защиты персональных данных пользователей приложения TAVEN в соответствии с законодательством Республики Узбекистан о персональных данных."
        ),
        LegalSection(
            2,
            "Принципы обработки",
            "Обработка персональных данных осуществляется на законной и справедливой основе исключительно в объёме, необходимом для работы сервиса, идентификации пользователя, исполнения заказов и оказания клиентской поддержки."
        ),
        LegalSection(
            3,
            "Категории обрабатываемых данных",
            "Оператор вправе обрабатывать: идентификационные сведения учётной записи, имя и фамилию, адрес электронной почты, подтверждённый номер телефона (+998), выбранную дату рождения и пол (при добровольном указании), аватар профиля (при загрузке пользователем), адреса и координаты точек доставки, а также сведения о заказах, корзине, избранном и отзывах."
        ),
        LegalSection(
            4,
            "Подтверждение номера телефона и электронной почты",
            "Номер мобильного телефона Республики Узбекистан (+998) и адрес электронной почты подтверждаются в целях защиты учётной записи, информирования о статусах заказов и обеспечения связи службы доставки с получателем."
        ),
        LegalSection(
            5,
            "Адреса доставки и координаты",
            "Сохранённые пользователем адреса (город, район, улица, дом, дополнительные уточнения) и выбранные на карте координаты используются исключительно для расчёта и осуществления доставки."
        ),
        LegalSection(
            6,
            "Сведения о местоположении",
            "Доступ к геолокации запрашивается исключительно в активном режиме (при работе с приложением) после получения явного согласия пользователя в системном окне разрешений. Фоновое отслеживание местоположения не ведётся. При отказе в предоставлении разрешения пользователь вправе указать адрес вручную либо выбрать точку на карте."
        ),
        LegalSection(
            7,
            "Изображения профиля",
            "При загрузке фотографии профиля используется системный инструмент выбора медиафайлов Android без запроса широких разрешений на доступ к хранилищу устройства. Изображение применяется исключительно для оформления профиля пользователя."
        ),
        LegalSection(
            8,
            "Локальное хранение и настройки",
            "Для корректного отображения интерфейса, ускорения загрузки и сохранения удобства использования на устройстве локально хранятся выбранный язык, предпочтения интерфейса, недавние поисковые запросы и вспомогательные данные сессии."
        ),
        LegalSection(
            9,
            "Цели обработки персональных данных",
            "Персональные данные обрабатываются исключительно для: регистрации и безопасной аутентификации, приёма и доставки заказов, отправки сервисных уведомлений о статусах заказов (при наличии согласия), улучшения качества сервиса и обработки обращений в Службу поддержки."
        ),
        LegalSection(
            10,
            "Передача данных третьим лицам",
            "Оператор не продаёт персональные данные пользователей и не передаёт их сторонним рекламным организациям. Доступ к данным предоставляется исключительно уполномоченным сотрудникам Оператора в объёме, необходимом для исполнения заказа, а также проверенным поставщикам облачной инфраструктуры, сервисов аутентификации, уведомлений и геокодирования, либо по законному требованию уполномоченных государственных органов."
        ),
        LegalSection(
            11,
            "Защита и конфиденциальность данных",
            "Передача данных между Приложением и серверной инфраструктурой осуществляется по защищённым каналам с применением шифрования HTTPS/TLS. На уровне хранилища реализуется строгая изоляция пользовательских данных и контроль доступа, исключающий просмотр или изменение чужих учётных записей."
        ),
        LegalSection(
            12,
            "Срок хранения и удаление учётной записи",
            "Персональные данные хранятся в течение срока действия учётной записи и срока, установленного законодательством для учёта выполненных операций. Пользователь вправе инициировать удаление профиля в разделе «Профиль → Настройки профиля → Действия с профилем». После запроса на удаление профиль деактивируется; при повторном входе в течение 180 календарных дней учётная запись может быть восстановлена. По истечении указанного срока данные подлежат безвозвратному удалению (за исключением обезличенных записей, подлежащих хранению в силу требований закона)."
        ),
        LegalSection(
            13,
            "Права субъекта персональных данных",
            "Пользователь вправе: получать сведения об обработке своих данных, изменять и актуализировать профиль, управлять сохранёнными адресами, отзывать разрешения на геолокацию и уведомления в системных настройках Android, а также запрашивать удаление профиля."
        ),
        LegalSection(
            14,
            "Конфиденциальность несовершеннолетних",
            "Приложение не предназначено для самостоятельной регистрации лиц, не достигших 18 лет. При выявлении факта ошибочной обработки данных несовершеннолетнего без согласия законного представителя Оператор принимает меры по их удалению."
        ),
        LegalSection(
            15,
            "Обновление Политики и контакты",
            "Актуальная редакция Политики конфиденциальности постоянно размещена в Приложении. По всем вопросам, связанным с обработкой и защитой персональных данных, обращайтесь в Центральную службу поддержки TAVEN по телефону +998 91 337 42 11 (ежедневно, с 10:00 до 18:00)."
        )
    )

    private val uzPrivacySections: List<LegalSection> = listOf(
        LegalSection(
            1,
            "Umumiy qoidalar",
            "Ushbu Maxfiylik siyosati (${LegalMetadata.PRIVACY_VERSION}-tahrir, ${LegalMetadata.LAST_UPDATED_ISO}) TAVEN ilovasida foydalanuvchilarning shaxsga doir ma'lumotlarini O'zbekiston Respublikasi qonunchiligiga muvofiq qayta ishlash va himoya qilish tartibini belgilaydi."
        ),
        LegalSection(
            2,
            "Qayta ishlash tamoyillari",
            "Shaxsga doir ma'lumotlar qonuniy va adolatli asosda, faqat xizmat ko'rsatish, foydalanuvchini identifikatsiya qilish, buyurtmalarni bajarish va mijozlarni qo'llab-quvvatlash uchun zarur hajmda qayta ishlanadi."
        ),
        LegalSection(
            3,
            "Qayta ishlanadigan ma'lumotlar toifalari",
            "Operator quyidagilarni qayta ishlashi mumkin: hisob identifikatorlari, ism va familiya, elektron pochta, tasdiqlangan telefon raqami (+998), ixtiyoriy ko'rsatilgan tug'ilgan sana va jins, profil rasmi (foydalanuvchi yuklaganda), yetkazib berish manzillari va koordinatalari, shuningdek buyurtmalar, savat, sevimlilar va sharhlar."
        ),
        LegalSection(
            4,
            "Telefon va elektron pochtani tasdiqlash",
            "Telefon raqami (+998) va elektron pochta manzili hisobni himoyalash, buyurtma holati haqida xabardor qilish hamda kuryer bilan bog'lanishni ta'minlash maqsadida tasdiqlanadi."
        ),
        LegalSection(
            5,
            "Yetkazib berish manzillari va koordinatalar",
            "Kiritilgan manzillar (shahar, tuman, ko'cha, uy, qo'shimcha ma'lumot) va xaritada tanlangan koordinatalar faqat buyurtmani yetkazib berish maqsadida ishlatiladi."
        ),
        LegalSection(
            6,
            "Joylashuv ma'lumotlari",
            "Joylashuvga ruxsat faqat ilovadan faol foydalanish vaqtida va foydalanuvchining aniq roziligi bilan so'raladi. Fonda kuzatuv olib borilmaydi. Ruxsat rad etilganda manzilni qo'lda yoki xaritada belgilash mumkin."
        ),
        LegalSection(
            7,
            "Profil rasmlari",
            "Profil suratini yuklashda qurilma xotirasiga keng ruxsat so'ramaydigan tizim Android Photo Picker vositasidan foydalaniladi. Rasm faqat foydalanuvchi profilini aks ettirish uchun ishlatiladi."
        ),
        LegalSection(
            8,
            "Qurilmada lokal saqlash",
            "Interfeysning barqaror ishlashi va foydalanuvchi qulayligi uchun tanlangan til, sozlamalar, so'nggi qidiruvlar va yordamchi sessiya ma'lumotlari qurilmada lokal saqlanadi."
        ),
        LegalSection(
            9,
            "Qayta ishlash maqsadlari",
            "Ma'lumotlar faqat ro'yxatdan o'tish va xavfsiz kirish, buyurtmalarni qabul qilish va yetkazib berish, holat bildirishnomalarini yuborish, xizmat sifatini yaxshilash hamda qo'llab-quvvatlash murojaatlarini ko'rib chiqish uchun qo'llaniladi."
        ),
        LegalSection(
            10,
            "Uchinchi shaxslarga uzatish",
            "Operator shaxsiy ma'lumotlarni sotmaydi va reklama tashkilotlariga uzatmaydi. Ma'lumotlarga faqat buyurtmani bajaruvchi vakolatli xodimlar, ishonchli bulut infratuzilmasi, autentifikatsiya, bildirishnoma va geokodlash provayderlari hamda qonuniy talabga binoan vakolatli davlat organlari kirishi mumkin."
        ),
        LegalSection(
            11,
            "Ma'lumotlarni himoya qilish",
            "Ilova va server infratuzilmasi o'rtasidagi ma'lumotlar almashinuvi HTTPS/TLS shifrlash protokollari orqali himoyalanadi. Saqlash tizimida foydalanuvchi ma'lumotlarining qat'iy izolyatsiyasi va kirish nazorati ta'minlanadi."
        ),
        LegalSection(
            12,
            "Saqlash muddati va hisobni o'chirish",
            "Ma'lumotlar hisob faol bo'lgan davrda hamda qonunchilik talablariga muvofiq zarur muddat davomida saqlanadi. Foydalanuvchi «Profil → Profil sozlamalari → Profil amallari» bo'limida profilni o'chirishni boshlashi mumkin. So'rovdan so'ng 180 kalendar kun ichida qayta kirilsa, profil tiklanadi; ushbu muddat tugagach ma'lumotlar qaytarib bo'lmaydigan tarzda o'chiriladi (qonun talab qiladigan shaxssizlantirilgan yozuvlar bundan mustasno)."
        ),
        LegalSection(
            13,
            "Foydalanuvchi huquqlari",
            "Foydalanuvchi o'z ma'lumotlarini ko'rish, tahrirlash, saqlangan manzillarni boshqarish, Android sozlamalarida geolokatsiya va bildirishnoma ruxsatlarini bekor qilish hamda profilni o'chirishni so'rash huquqiga ega."
        ),
        LegalSection(
            14,
            "Voyaga yetmaganlar maxfiyligi",
            "Ilova 18 yoshga to'lmagan shaxslarning mustaqil ro'yxatdan o'tishi uchun mo'ljallanmagan."
        ),
        LegalSection(
            15,
            "Siyosatni yangilash va aloqa",
            "Maxfiylik siyosatining amaldagi tahriri ilovada doimiy mavjud. Shaxsiy ma'lumotlarni himoya qilish bo'yicha savollar yuzasidan TAVEN Markaziy qo'llab-quvvatlash xizmatiga +998 91 337 42 11 raqami orqali murojaat qiling (har kuni, 10:00–18:00)."
        )
    )
}
