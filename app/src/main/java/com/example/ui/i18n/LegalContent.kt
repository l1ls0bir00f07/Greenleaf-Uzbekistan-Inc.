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
            "Общие положения и статус документа",
            "Настоящие Условия использования (версия ${LegalMetadata.TERMS_VERSION}, дата обновления: ${LegalMetadata.LAST_UPDATED_ISO}) регулируют порядок использования мобильного приложения GREENLEAF (далее — «Приложение») и оформления заказов на территории Республики Узбекистан.\n" +
                "Оператор Приложения: [ТРЕБУЕТСЯ ЗАПОЛНЕНИЕ РУКОВОДСТВОМ GREENLEAF: полное наименование юридического лица / ООО, ИНН, юридический адрес и банковские реквизиты компании в Республике Узбекистан]."
        ),
        LegalSection(
            2,
            "Акцепт условий и изменения",
            "Создавая учётную запись, подтверждая номер телефона или нажимая кнопку согласия, пользователь подтверждает полное и безоговорочное принятие настоящих Условий в соответствии с гражданским законодательством Республики Узбекистан. Оператор вправе обновлять Условия; при существенном обновлении Приложение запрашивает повторное подтверждение перед продолжением работы."
        ),
        LegalSection(
            3,
            "Требования к возрасту и правоспособности",
            "Использовать Приложение и оформлять заказы могут полностью дееспособные физические лица, достигшие 18 лет, а также представители юридических лиц при наличии надлежащих полномочий. Регистрируясь, пользователь подтверждает достижение установленного возраста."
        ),
        LegalSection(
            4,
            "Регистрация, авторизация и верификация по SMS",
            "Доступ к Приложению осуществляется через учётную запись Google (Credential Manager) с обязательным подтверждением номера мобильного телефона Республики Узбекистан (+998) с помощью одноразового SMS-кода (OTP). Пользователь обязан указывать достоверные контактные данные и не передавать доступ третьим лицам."
        ),
        LegalSection(
            5,
            "Ролевой доступ и безопасность аккаунта",
            "В системе действует строгое разграничение прав доступа (CUSTOMER, ADMIN, SUPER_ADMIN). Покупатели имеют доступ исключительно к собственному профилю, корзине, адресам, избранному, заказам и уведомлениям. Любые попытки обхода ограничений доступа или несанкционированного вмешательства запрещены."
        ),
        LegalSection(
            6,
            "Каталог товаров, характеристики и наличие",
            "Описания, фотографии, составы, объёмы и характеристики товаров носят информационный характер. Позиции с пометкой «Демо» предназначены для демонстрации витрины до заполнения актуальных товарных карточек администратором. Фактическое наличие на складе проверяется при подтверждении заказа."
        ),
        LegalSection(
            7,
            "Цены, валюта расчётов и акции",
            "Все цены в Приложении указаны в национальной валюте Республики Узбекистан — узбекских сумах (UZS). Стоимость товаров может изменяться Оператором до момента оформления заказа; после оформления цена в подтверждённом заказе остаётся фиксированной. Информация о скидках и условиях бесплатной доставки отображается в корзине и при оформлении заказа."
        ),
        LegalSection(
            8,
            "Оформление заказа и договор купли-продажи",
            "Заказ считается принятым к обработке после заполнения обязательных данных получателя, указания подтверждённого адреса доставки (или способа получения), выбора способа оплаты и присвоения уникального номера заказа. Оператор оставляет за собой право уточнить детали по телефону +998 99 133 74 211."
        ),
        LegalSection(
            9,
            "Обязательный адрес доставки и геолокация",
            "Для выполнения курьерской доставки пользователь обязан указать хотя бы один действительный адрес доставки в Республике Узбекистан (город, улица/ориентир, детали подъезда/квартиры). Определение местоположения на карте запрашивается исключительно при активном использовании экрана выбора адреса с предварительным согласием пользователя; при отказе от разрешения адрес вводится вручную или выбирается на карте."
        ),
        LegalSection(
            10,
            "Сроки и условия доставки",
            "Доставка осуществляется курьерской службой в согласованные интервалы в пределах обслуживаемых городов Республики Узбекистан. Ориентировочные сроки и стоимость доставки (либо условие бесплатной доставки от пороговой суммы) отображаются в Приложении до подтверждения заказа."
        ),
        LegalSection(
            11,
            "Оплата заказов и электронные шлюзы",
            "Доступные способы оплаты включают оплату наличными при получении, банковской картой курьеру (Humo / Uzcard) и демонстрационный онлайн-шлюз. Раздел «Онлайн-оплата (Демо-шлюз)» работает исключительно в демонстрационном режиме без списания реальных денежных средств до подключения сертифицированного платёжного провайдера ([ТРЕБУЕТСЯ ЗАПОЛНЕНИЕ РУКОВОДСТВОМ GREENLEAF: реквизиты лицензированного платёжного оператора при запуске онлайн-эквайринга])."
        ),
        LegalSection(
            12,
            "Проверка товара при получении",
            "При передаче заказа курьером покупатель обязан осмотреть целостность упаковки, соответствие наименований и количества позиций. Подписание накладной или подтверждение получения фиксирует передачу товара надлежащего качества по внешним признакам."
        ),
        LegalSection(
            13,
            "Отмена заказа и возврат товаров",
            "Покупатель может самостоятельно отменить заказ в статусе «Ожидает» в разделе «История заказов». Возврат и обмен товаров надлежащего и ненадлежащего качества (включая особенности парфюмерно-косметической продукции и средств личной гигиены) осуществляются в соответствии с законодательством Республики Узбекистан о защите прав потребителей."
        ),
        LegalSection(
            14,
            "Гарантии и сертификация продукции",
            "Оператор реализует продукцию оригинальных брендов каталога GREENLEAF. Документы о соответствии и сертификаты (если применимы к конкретной категории товаров) предоставляются по запросу в Центральную службу поддержки. Сведения о косметических и бытовых товарах не являются медицинской консультацией."
        ),
        LegalSection(
            15,
            "Допустимое использование Приложения",
            "Пользователю запрещается использовать автоматизированные скрипты для парсинга каталога, размещать заведомо ложные заказы, предпринимать попытки перегрузки серверов, подделывать запросы к базе данных или выдавать себя за сотрудника GREENLEAF."
        ),
        LegalSection(
            16,
            "Интеллектуальная собственность",
            "Официальный логотип GREENLEAF, фирменные знаки, тексты, элементы дизайна Liquid Glass, иллюстрации и программный код Приложения принадлежат их правообладателям и охраняются законодательством об интеллектуальной собственности. Любое несанкционированное копирование и коммерческое воспроизведение запрещено."
        ),
        LegalSection(
            17,
            "Обработка персональных данных",
            "Порядок сбора, хранения, защиты и удаления персональных данных (включая имя, email, номер телефона, адреса доставки и историю заказов) подробно определён в Политике конфиденциальности GREENLEAF, являющейся неотъемлемой частью настоящих Условий."
        ),
        LegalSection(
            18,
            "Ограничение ответственности и форс-мажор",
            "Оператор стремится обеспечивать бесперебойную работу Приложения, однако не несёт ответственности за временные перерывы связи на стороне интернет-провайдеров, сбои сторонних SMS/картографических сервисов, а также обстоятельства непреодолимой силы (форс-мажор)."
        ),
        LegalSection(
            19,
            "Разрешение споров и применимое право",
            "К настоящим Условиям применяется право Республики Узбекистан. Все споры и претензии стороны стремятся урегулировать в досудебном претензионном порядке путём обращения в Центральную службу поддержки. При недостижении согласия спор подлежит рассмотрению в уполномоченном суде Республики Узбекистан."
        ),
        LegalSection(
            20,
            "Контактная информация и реквизиты поддержки",
            "Центральная служба поддержки GREENLEAF Узбекистан:\n" +
                "• Телефон: +998 99 133 74 211\n" +
                "• График работы: ежедневно, 10:00–18:00\n" +
                "• Юридический адрес и реквизиты: [ТРЕБУЕТСЯ ЗАПОЛНЕНИЕ РУКОВОДСТВОМ GREENLEAF: адрес офиса, ИНН, расчётный счёт и контактный email организации]."
        )
    )

    private val uzTermsSections: List<LegalSection> = listOf(
        LegalSection(
            1,
            "Umumiy qoidalar va hujjat maqomi",
            "Ushbu Foydalanish shartlari (${LegalMetadata.TERMS_VERSION}-versiya, yangilangan sana: ${LegalMetadata.LAST_UPDATED_ISO}) GREENLEAF mobil ilovasidan (keyingi o'rinlarda — «Ilova») foydalanish va O'zbekiston Respublikasi hududida buyurtmalarni rasmiylashtirish tartibini belgilaydi.\n" +
                "Ilova operatori: [GREENLEAF RAHBARIYATI TOMONIDAN TO'LDIRILISHI SHART: yuridik shaxsning to'liq nomi / MChJ, STIR (INN), yuridik manzili va bank rekvizitlari]."
        ),
        LegalSection(
            2,
            "Shartlarni qabul qilish va o'zgartirishlar",
            "Hisob yaratish, telefon raqamini tasdiqlash yoki rozilik tugmasini bosish orqali foydalanuvchi O'zbekiston Respublikasi fuqarolik qonunchiligiga muvofiq ushbu Shartlarni to'liq qabul qilganligini tasdiqlaydi. Muhim o'zgarishlar kiritilganda Ilova davom etishdan oldin qayta tasdiqlashni so'raydi."
        ),
        LegalSection(
            3,
            "Yosh va huquqiy layoqat talablari",
            "Ilovadan foydalanish va buyurtma berish 18 yoshga to'lgan to'liq muomala layoqatiga ega jismoniy shaxslar hamda tegishli vakolatga ega yuridik shaxs vakillari uchun mo'ljallangan."
        ),
        LegalSection(
            4,
            "Ro'yxatdan o'tish va SMS orqali tasdiqlash",
            "Ilovaga kirish Google hisobi (Credential Manager) orqali amalga oshiriladi va O'zbekiston Respublikasi mobil telefon raqamini (+998) bir martalik SMS-kod (OTP) yordamida majburiy tasdiqlashni talab qiladi. Foydalanuvchi haqiqiy ma'lumotlarni ko'rsatishi shart."
        ),
        LegalSection(
            5,
            "Rol asosidagi kirish nazorati va xavfsizlik",
            "Tizimda qat'iy kirish huquqlari (CUSTOMER, ADMIN, SUPER_ADMIN) amal qiladi. Xaridorlar faqat o'z profili, savati, manzillari, sevimlilari va buyurtmalariga kira oladi. Kirish cheklovlarini chetlab o'tishga urinish qat'iyan man etiladi."
        ),
        LegalSection(
            6,
            "Mahsulotlar katalogi, xususiyatlar va qoldiq",
            "Mahsulot tavsiflari, fotosuratlari va texnik xususiyatlari ma'lumot berish xarakteriga ega. «Demo» belgisi bilan ko'rsatilgan kartochkalar administrator real tovarlarni kiritgunga qadar namoyish uchun mo'ljallangan. Haqiqiy ombor qoldig'i buyurtmani tasdiqlashda tekshiriladi."
        ),
        LegalSection(
            7,
            "Narxlar, hisob-kitob valyutasi va aksiyalar",
            "Barcha narxlar O'zbekiston Respublikasining milliy valyutasi — O'zbekiston so'mida (UZS) ko'rsatiladi. Buyurtma tasdiqlangandan so'ng uning narxi o'zgarmaydi. Chegirmalar va bepul yetkazib berish shartlari savat hamda rasmiylashtirish oynasida ko'rsatiladi."
        ),
        LegalSection(
            8,
            "Buyurtma berish va oldi-sotdi shartnomasi",
            "Buyurtma qabul qiluvchi ma'lumotlari, yetkazib berish manzili va to'lov usuli tanlanib, noyob buyurtma raqami berilgandan keyin qabul qilingan hisoblanadi. Operator +998 99 133 74 211 raqami orqali tafsilotlarni aniqlashtirish huquqiga ega."
        ),
        LegalSection(
            9,
            "Majburiy yetkazib berish manzili va geolokatsiya",
            "Kuryer yetkazib berishi uchun foydalanuvchi O'zbekiston Respublikasida kamida bitta amaldagi manzilni (shahar, ko'cha/mo'ljal, xonadon tafsilotlari) saqlashi shart. Joylashuv ruxsati faqat foydalanuvchi roziligi bilan va xarita ekrani ochiq bo'lgan paytda (foreground) so'raladi; ruxsat rad etilsa, manzil qo'lda yoki xaritada belgilanadi."
        ),
        LegalSection(
            10,
            "Yetkazib berish muddatlari va shartlari",
            "Yetkazib berish O'zbekiston Respublikasining xizmat ko'rsatiladigan shaharlari bo'ylab kelishilgan vaqt oralig'ida amalga oshiriladi. Taxminiy muddat va yetkazib berish narxi buyurtmani tasdiqlashdan oldin ko'rsatiladi."
        ),
        LegalSection(
            11,
            "Buyurtmalarni to'lash va onlayn to'lov shlyuzi",
            "Mavjud to'lov usullari: qabul qilishda naqd pul, kuryerga bank kartasi (Humo / Uzcard) va demo onlayn-shlyuz. «Onlayn to'lov (Demo-shlyuz)» bo'limi sertifikatlangan to'lov provayderi ulangunga qadar haqiqiy mablag' yechmasdan demo-rejimda ishlaydi ([GREENLEAF RAHBARIYATI TOMONIDAN TO'LDIRILISHI SHART: litsenziyalangan to'lov tizimi rekvizitlari])."
        ),
        LegalSection(
            12,
            "Mahsulotni qabul qilishda tekshirish",
            "Kuryerdan buyurtmani olishda xaridor qadoq butunligini, mahsulot nomlari va sonining mosligini tekshirishi shart."
        ),
        LegalSection(
            13,
            "Buyurtmani bekor qilish va qaytarish tartibi",
            "Xaridor «Kutilmoqda» maqomidagi buyurtmani «Buyurtmalar tarixi» bo'limida mustaqil ravishda bekor qilishi mumkin. Tovarlarni qaytarish va almashtirish O'zbekiston Respublikasining iste'molchilar huquqlarini himoya qilish to'g'risidagi qonunchiligiga muvofiq amalga oshiriladi."
        ),
        LegalSection(
            14,
            "Kafolatlar va sertifikatlashtirish",
            "Operator GREENLEAF katalogidagi original brend mahsulotlarini taqdim etadi. Zarur hollarda muvofiqlik sertifikatlari Markaziy qo'llab-quvvatlash xizmati so'roviga binoan taqdim etiladi. Mahsulot tavsiflari tibbiy maslahat hisoblanmaydi."
        ),
        LegalSection(
            15,
            "Ilovadan ruxsat etilgan foydalanish qoidalari",
            "Katalogni avtomatlashtirilgan tarzda yig'ish (scraping), soxta buyurtmalar joylashtirish, serverlarga ortiqcha yuklama berish yoki ma'lumotlar bazasi cheklovlarini buzishga urinish taqiqlanadi."
        ),
        LegalSection(
            16,
            "Intellektual mulk huquqlari",
            "GREENLEAF rasmiy logotipi, savdo belgilari, dizayn elementlari, matnlar va dasturiy kod huquq egalariga tegishli bo'lib, qonun bilan himoyalangan."
        ),
        LegalSection(
            17,
            "Shaxsga doir ma'lumotlarni qayta ishlash",
            "Shaxsiy ma'lumotlarni (ism, email, telefon raqami, manzillar va buyurtmalar tarixi) yig'ish, saqlash va himoya qilish tartibi ushbu Shartlarning ajralmas qismi bo'lgan Maxfiylik siyosatida batafsil bayon etilgan."
        ),
        LegalSection(
            18,
            "Javobgarlikni cheklash va fors-major",
            "Operator aloqa provayderlari, tashqi SMS yoki xarita xizmatlaridagi vaqtinchalik uzilishlar hamda yengib bo'lmas kuch (fors-major) holatlari uchun javobgar bo'lmaydi."
        ),
        LegalSection(
            19,
            "Nizolarni hal qilish va qo'llaniladigan huquq",
            "Ushbu Shartlarga O'zbekiston Respublikasi huquqi qo'llaniladi. Barcha nizolar avvalo Markaziy qo'llab-quvvatlash xizmati orqali sudgacha tartibda hal qilinadi, kelishuvga erishilmaganda O'zbekiston Respublikasining vakolatli sudida ko'rib chiqiladi."
        ),
        LegalSection(
            20,
            "Aloqa va qo'llab-quvvatlash ma'lumotlari",
            "GREENLEAF O'zbekiston Markaziy qo'llab-quvvatlash xizmati:\n" +
                "• Telefon: +998 99 133 74 211\n" +
                "• Ish vaqti: har kuni, 10:00–18:00\n" +
                "• Yuridik manzil va rekvizitlar: [GREENLEAF RAHBARIYATI TOMONIDAN TO'LDIRILISHI SHART: ofis manzili, STIR, hisob raqami va rasmiy aloqa pochtasi]."
        )
    )

    private val ruPrivacySections: List<LegalSection> = listOf(
        LegalSection(
            1,
            "Общие сведения и оператор данных",
            "Настоящая Политика конфиденциальности (версия ${LegalMetadata.PRIVACY_VERSION}, дата обновления: ${LegalMetadata.LAST_UPDATED_ISO}) описывает, как приложение GREENLEAF обрабатывает и защищает персональные данные пользователей в соответствии с законодательством Республики Узбекистан о персональных данных.\n" +
                "Ответственный оператор: [ТРЕБУЕТСЯ ЗАПОЛНЕНИЕ РУКОВОДСТВОМ GREENLEAF: наименование компании, ИНН и адрес обработки данных в Узбекистане]."
        ),
        LegalSection(
            2,
            "Принципы обработки данных",
            "Мы обрабатываем персональные данные на законной и справедливой основе, строго ограничиваясь целями функционирования каталога, подтверждения личности, доставки заказов и клиентской поддержки, не собирая избыточной информации."
        ),
        LegalSection(
            3,
            "Данные учётной записи (Google Sign-In)",
            "При входе через Google мы получаем уникальный идентификатор пользователя (UID), имя и адрес электронной почты, необходимые для создания профиля, разделения ролей доступа (RBAC) и отображения истории ваших заказов."
        ),
        LegalSection(
            4,
            "Номер телефона и SMS-подтверждение",
            "После входа мы запрашиваем и подтверждаем номер телефона Узбекистана (+998) через сервис SMS-кодов (OTP) для защиты учётной записи от несанкционированного доступа и связи курьера с получателем заказа."
        ),
        LegalSection(
            5,
            "Адреса доставки и координаты на карте",
            "Мы сохраняем указанные вами адреса доставки (тип адреса, город, улица, дом, квартира/комментарий) и, если вы выбрали точку на карте, координаты этой точки, чтобы курьер точно доставил заказ."
        ),
        LegalSection(
            6,
            "Данные о местоположении (только на переднем плане)",
            "Доступ к геолокации запрашивается только на переднем плане (foreground) и только в момент, когда вы сами нажимаете кнопку определения местоположения для центрирования карты доставки. Мы не отслеживаем местоположение в фоновом режиме и не запрашиваем фоновые разрешения. Если вы отклоните доступ к геолокации, Приложение не подставляет фиктивные координаты — вы можете свободно ввести адрес вручную или выбрать точку на карте."
        ),
        LegalSection(
            7,
            "Данные о заказах, корзине и действиях",
            "Мы сохраняем состав корзины, список избранного, оформленные заказы, выбранные способы доставки/оплаты и уведомления о статусе заказов для обеспечения непрерывности покупок и исполнения договоров."
        ),
        LegalSection(
            8,
            "Технические и диагностические сведения",
            "Для стабильной работы Приложения на устройстве локально сохраняются настройки языка (RU/UZ), темы оформления (по умолчанию светлая), недавние поисковые запросы и кэш корзины/адресов."
        ),
        LegalSection(
            9,
            "Цели обработки персональных данных",
            "Персональные данные используются исключительно для: авторизации и безопасности аккаунта, обработки и доставки заказов, отправки сервисных уведомлений о статусе заказов, ведения внутренней аналитики продаж (для администраторов) и консультаций в службе поддержки."
        ),
        LegalSection(
            10,
            "Доступ к данным и передача третьим лицам",
            "Мы НЕ продаём и НЕ передаём ваши персональные данные сторонним рекламным сетям. Доступ к данным имеют только сам пользователь, уполномоченные сотрудники/администраторы GREENLEAF для выполнения заказа, а также техническая инфраструктура Google/Firebase и (при вводе адреса на карте) картографический сервис геокодирования."
        ),
        LegalSection(
            11,
            "Меры безопасности и изоляция в базе данных",
            "Передача данных защищена шифрованием HTTPS/TLS. На уровне облачной базы данных Firebase Firestore действуют правила безопасности, строго изолирующие профили, корзины, избранное, уведомления и заказы покупателей друг от друга, а также защищающие административные права."
        ),
        LegalSection(
            12,
            "Срок хранения и удаление данных",
            "Персональные данные хранятся в течение срока активности учётной записи и срока, необходимого для ведения учёта выполненных заказов и соблюдения требований законодательства Республики Узбекистан. Вы можете удалить отдельные сохранённые адреса прямо в разделе «Профиль → Сохранённые адреса»."
        ),
        LegalSection(
            13,
            "Права пользователя",
            "Вы имеете право просматривать и обновлять свои персональные данные в профиле, управлять адресами доставки, отозвать системное разрешение на геолокацию или уведомления в настройках Android, а также запросить разъяснение или удаление учётной записи через поддержку."
        ),
        LegalSection(
            14,
            "Защита данных несовершеннолетних",
            "Приложение не предназначено для самостоятельной регистрации лиц младше 18 лет. Если нам станет известно об ошибочном сборе данных несовершеннолетнего без согласия законного представителя, мы примем меры по их удалению."
        ),
        LegalSection(
            15,
            "Обновления политики и контакты по вопросам конфиденциальности",
            "Актуальная версия Политики конфиденциальности всегда доступна в Приложении (на экране входа и в разделе Профиля). По любым вопросам защиты персональных данных обращайтесь в Центральную службу поддержки GREENLEAF Узбекистан по телефону +998 99 133 74 211 (ежедневно, 10:00–18:00). Юридический контакт: [ТРЕБУЕТСЯ ЗАПОЛНЕНИЕ РУКОВОДСТВОМ GREENLEAF: email ответственного за защиту данных и почтовый адрес]."
        )
    )

    private val uzPrivacySections: List<LegalSection> = listOf(
        LegalSection(
            1,
            "Umumiy ma'lumotlar va ma'lumotlar operatori",
            "Ushbu Maxfiylik siyosati (${LegalMetadata.PRIVACY_VERSION}-versiya, yangilangan sana: ${LegalMetadata.LAST_UPDATED_ISO}) GREENLEAF ilovasida foydalanuvchilarning shaxsga doir ma'lumotlarini O'zbekiston Respublikasining shaxsiy ma'lumotlarni himoya qilish to'g'risidagi qonunchiligiga muvofiq qayta ishlash va himoyalash tartibini belgilaydi.\n" +
                "Mas'ul operator: [GREENLEAF RAHBARIYATI TOMONIDAN TO'LDIRILISHI SHART: kompaniya nomi, STIR va O'zbekistondagi yuridik manzil]."
        ),
        LegalSection(
            2,
            "Ma'lumotlarni qayta ishlash tamoyillari",
            "Biz shaxsiy ma'lumotlarni qonuniy va adolatli asosda, faqat katalog ishlashi, shaxsni tasdiqlash, buyurtmalarni yetkazib berish va mijozlarni qo'llab-quvvatlash maqsadlarida qayta ishlaymiz."
        ),
        LegalSection(
            3,
            "Hisob ma'lumotlari (Google Sign-In)",
            "Google orqali kirilganda profil yaratish, kirish huquqlarini (RBAC) ajratish va buyurtmalar tarixini ko'rsatish uchun foydalanuvchi identifikatori (UID), ismi va elektron pochta manzili olinadi."
        ),
        LegalSection(
            4,
            "Telefon raqami va SMS tasdiqlash",
            "Kirishdan so'ng hisobni himoyalash va kuryer bilan bog'lanish uchun O'zbekiston telefon raqami (+998) bir martalik SMS-kod (OTP) orqali tasdiqlanadi."
        ),
        LegalSection(
            5,
            "Yetkazib berish manzillari va xarita koordinatalari",
            "Buyurtmani aniq yetkazib berish uchun siz kiritgan manzillar (manzil turi, shahar, ko'cha, uy, xonadon/izoh) va xaritada belgilangan nuqta koordinatalari saqlanadi."
        ),
        LegalSection(
            6,
            "Joylashuv ma'lumotlari (faqat faol ekranda)",
            "Joylashuvga ruxsat faqat siz yetkazib berish xaritasi ekranida joylashuvni aniqlash tugmasini bosganingizda (foreground) so'raladi. Fonda kuzatuv olib borilmaydi. Ruxsat berilmasa, soxta koordinatalar yaratilmaydi — manzilni qo'lda kiritishingiz yoki xaritadan tanlashingiz mumkin."
        ),
        LegalSection(
            7,
            "Buyurtmalar, savat va harakatlar haqida ma'lumotlar",
            "Xarid qilish qulayligi va buyurtmalarni bajarish uchun savat tarkibi, sevimlilar, buyurtmalar tarixi, to'lov usuli va buyurtma bildirishnomalari saqlanadi."
        ),
        LegalSection(
            8,
            "Texnik va sozlama ma'lumotlari",
            "Qurilmada til sozlamasi (RU/UZ), mavzu ko'rinishi (standart yorug' rejim), so'nggi qidiruvlar hamda savat/manzil kesh ma'lumotlari saqlanadi."
        ),
        LegalSection(
            9,
            "Ma'lumotlarni qayta ishlash maqsadlari",
            "Ma'lumotlar faqat hisob xavfsizligi, buyurtmalarni qabul qilish va yetkazib berish, status bildirishnomalarini yuborish, ichki savdo tahlili (administratorlar uchun) va qo'llab-quvvatlash xizmati uchun ishlatiladi."
        ),
        LegalSection(
            10,
            "Ma'lumotlarga kirish va uchinchi shaxslarga uzatish",
            "Biz shaxsiy ma'lumotlaringizni reklama tarmoqlariga SOTMAYMIZ va uzatmaymiz. Ma'lumotlarga faqat foydalanuvchining o'zi, buyurtmani bajaruvchi vakolatli GREENLEAF xodimlari hamda Firebase/Google infratuzilmasi va manzil qidirishda geokodlash xizmati kirishi mumkin."
        ),
        LegalSection(
            11,
            "Xavfsizlik choralari va bazadagi izolyatsiya",
            "Barcha ma'lumotlar almashinuvi HTTPS/TLS orqali shifrlanadi. Firebase Firestore xavfsizlik qoidalari har bir mijozning profili, savati, manzillari va buyurtmalarini boshqa foydalanuvchilardan qat'iy izolyatsiya qiladi."
        ),
        LegalSection(
            12,
            "Saqlash muddati va ma'lumotlarni o'chirish",
            "Ma'lumotlar hisob faol bo'lgan davrda va O'zbekiston Respublikasi qonunchiligi talablariga muvofiq buyurtmalar hisobini yuritish uchun zarur muddat davomida saqlanadi. Saqlangan manzillarni «Profil → Saqlangan manzillar» bo'limida o'chirishingiz mumkin."
        ),
        LegalSection(
            13,
            "Foydalanuvchi huquqlari",
            "Siz profildagi shaxsiy ma'lumotlaringizni tahrirlash, manzillarni boshqarish, Android sozlamalarida joylashuv yoki bildirishnoma ruxsatini bekor qilish hamda qo'llab-quvvatlash xizmati orqali ma'lumotlarni o'chirishni so'rash huquqiga egasiz."
        ),
        LegalSection(
            14,
            "Voyaga yetmaganlar ma'lumotlarini himoya qilish",
            "Ilova 18 yoshga to'lmagan shaxslarning mustaqil ro'yxatdan o'tishi uchun mo'ljallanmagan."
        ),
        LegalSection(
            15,
            "Siyosatni yangilash va aloqa ma'lumotlari",
            "Maxfiylik siyosatining amaldagi versiyasi ilovada doimiy mavjud. Shaxsiy ma'lumotlarni himoya qilish bo'yicha barcha savollar yuzasidan GREENLEAF O'zbekiston Markaziy qo'llab-quvvatlash xizmatiga +998 99 133 74 211 raqami orqali murojaat qiling (har kuni, 10:00–18:00). Mas'ul aloqa: [GREENLEAF RAHBARIYATI TOMONIDAN TO'LDIRILISHI SHART: ma'lumotlar himoyasi uchun mas'ul email va pochta manzili]."
        )
    )
}
