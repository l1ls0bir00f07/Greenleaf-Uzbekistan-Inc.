package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.TavenIndigo
import com.example.ui.theme.TavenIndigoSoft
import com.example.ui.theme.TavenMutedText
import com.example.ui.theme.TavenObsidian
import com.example.ui.theme.TavenOutlineLight
import com.example.ui.theme.TavenSurfaceSoft
import com.example.ui.theme.TavenWhite

private data class HelpGuideSection(
    val icon: ImageVector,
    val title: String,
    val body: String
)

private data class HelpFaqItem(
    val question: String,
    val answer: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HelpCenterScreen(
    lang: AppLanguage,
    strings: AppStrings,
    onBack: () -> Unit,
    onOpenSupport: () -> Unit
) {
    BackHandler(onBack = onBack)
    val isUz = lang == AppLanguage.UZ

    val guides = remember(isUz) {
        if (isUz) {
            listOf(
                HelpGuideSection(
                    Icons.Rounded.AccountCircle,
                    "Ro'yxatdan o'tish va kirish",
                    "Gmail yoki Email orqali kiring, so'ng Telegram botda +998 telefon raqamingizni tasdiqlang. Mehmon sifatida katalogni ko'rishingiz mumkin, lekin savatga qo'shish uchun kirish talab etiladi."
                ),
                HelpGuideSection(
                    Icons.Rounded.Search,
                    "Katalog va qidiruv",
                    "Mahsulotlarni nom, brend yoki kategoriya bo'yicha toping. Filtrlardan narx, chegirma va saralash (ommabop, yangi, arzon/qimmat) bo'yicha foydalaning."
                ),
                HelpGuideSection(
                    Icons.Rounded.ShoppingBag,
                    "Savat va buyurtma berish",
                    "Mahsulot miqdorini tanlang, savatga o'ting va qabul qilish usulini (eshikkacha yetkazish yoki Fargo punktidan olib ketish) hamda karta orqali onlayn to'lovni tasdiqlang."
                ),
                HelpGuideSection(
                    Icons.Rounded.LocalShipping,
                    "Yetkazib berish va manzillar",
                    "Manzilni xaritadan tanlang: tizim uni Shahar, Tuman, Ko'cha, Uy formatida saqlaydi. Ustuvor pochta hamkori — Fargo (kelishuv jarayonida); keyinchalik EMU Express, BTS Express va Uchar Express qo'shilishi rejalashtirilgan. 300 000 so'mdan boshlab yetkazib berish bepul."
                ),
                HelpGuideSection(
                    Icons.Rounded.Payments,
                    "To'lov usullari",
                    "To'lov faqat bank kartasi orqali onlayn (Uzcard / Humo / Visa / Mastercard) amalga oshiriladi. Naqd pul va kuryerga to'lov qabul qilinmaydi."
                ),
                HelpGuideSection(
                    Icons.Rounded.Replay,
                    "Buyurtmani kuzatish va bekor qilish",
                    "Profil → «Buyurtmalar tarixi» bo'limida buyurtma holatini kuzating. «Kutilmoqda» holatidagi buyurtmani bekor qilish mumkin."
                ),
                HelpGuideSection(
                    Icons.Rounded.Notifications,
                    "Bildirishnomalar va profil sozlamalari",
                    "«Profil sozlamalari»da rasm, F.I.Sh., tug'ilgan sana, jins va emailni yangilashingiz mumkin. Push-bildirishnomalar yoqilganda holat o'zgarishlari darhol ko'rsatiladi."
                )
            )
        } else {
            listOf(
                HelpGuideSection(
                    Icons.Rounded.AccountCircle,
                    "Регистрация и вход",
                    "Войдите через Gmail или Email, затем подтвердите номер +998 в Telegram-боте. Каталог доступен в гостевом режиме, а для добавления товара в корзину потребуется войти в аккаунт."
                ),
                HelpGuideSection(
                    Icons.Rounded.Search,
                    "Каталог и поиск",
                    "Ищите товары по названию, бренду или категории. Используйте фильтры по цене, наличию скидки и сортировке (популярные, новинки, дешевле/дороже)."
                ),
                HelpGuideSection(
                    Icons.Rounded.ShoppingBag,
                    "Корзина и оформление заказа",
                    "Добавьте товары в корзину, проверьте итоговую сумму, выберите доставку до двери или самовывоз из Fargo и подтвердите заказ с оплатой картой онлайн."
                ),
                HelpGuideSection(
                    Icons.Rounded.LocalShipping,
                    "Доставка и адреса на карте",
                    "Выберите точку доставки на карте — адрес сохраняется в формате «Город, Район, Улица, Дом». Приоритетный партнёр доставки — сеть Fargo (подключение на этапе согласования); далее планируются EMU Express, BTS Express и Uchar Express. При заказе от 300 000 сум доставка бесплатная."
                ),
                HelpGuideSection(
                    Icons.Rounded.Payments,
                    "Способы оплаты",
                    "Оплата принимается только банковской картой онлайн (Uzcard / Humo / Visa / Mastercard). Наличные и оплата картой курьеру не предусмотрены."
                ),
                HelpGuideSection(
                    Icons.Rounded.Replay,
                    "Отслеживание и отмена заказа",
                    "Статус каждого заказа отображается в разделе «История заказов». Заказ в статусе «Ожидает» можно отменить прямо из приложения."
                ),
                HelpGuideSection(
                    Icons.Rounded.Notifications,
                    "Уведомления и настройки профиля",
                    "В разделе «Настройки профиля» можно добавить фото, изменить имя и фамилию, дату рождения, пол и email. Разрешив push-уведомления, вы сразу получите оповещения о смене статуса заказов."
                )
            )
        }
    }

    val faqs = remember(isUz) {
        if (isUz) {
            listOf(
                HelpFaqItem(
                    "Savatga qo'shishda nega kirish so'raladi?",
                    "Buyurtma, manzil va sevimlilaringiz xavfsiz saqlanishi uchun tizimga kirish kerak. Kirganingizdan so'ng darhol ko'rayotgan mahsulotingizga qaytasiz."
                ),
                HelpFaqItem(
                    "Profilni o'chirsam nima bo'ladi?",
                    "Buyurtmalar tarixi, bildirishnomalar va manzillar o'chirishga belgilanadi. Agar 180 kun ichida qayta kirsangiz, profilingiz saqlanib qoladi."
                ),
                HelpFaqItem(
                    "Operator bilan qanday bog'lanish mumkin?",
                    "«Qo'llab-quvvatlash» bo'limida +998 91 337 42 11 raqamiga qo'ng'iroq qilishingiz yoki «Operator bilan chat» tugmasi orqali Telegramda yozishingiz mumkin."
                ),
                HelpFaqItem(
                    "Tovar qaytarish tartibi qanday?",
                    "Sifatsiz yoki mos kelmagan tovarni qabul qilgandan so'ng qo'llab-quvvatlash xizmatiga murojaat qiling."
                )
            )
        } else {
            listOf(
                HelpFaqItem(
                    "Почему при добавлении в корзину нужен вход?",
                    "Чтобы сохранить вашу корзину, адреса и историю заказов. После входа вы автоматически вернётесь именно к тому товару, который рассматривали."
                ),
                HelpFaqItem(
                    "Что будет, если удалить профиль?",
                    "Профиль, история заказов, уведомления и адреса будут отмечены к удалению. Если вы зайдёте снова в течение 180 дней — профиль останется и восстановится."
                ),
                HelpFaqItem(
                    "Как связаться с оператором?",
                    "В разделе «Поддержка TAVEN» можно позвонить по номеру +998 91 337 42 11 или нажать «Чат с оператором» для перехода в Telegram."
                ),
                HelpFaqItem(
                    "Как вернуть или обменять товар?",
                    "Свяжитесь с нашей службой поддержки по телефону или в Telegram — оператор поможет оформить возврат или обмен."
                )
            )
        }
    }

    var expandedFaqIndex by remember { mutableStateOf<Int?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(strings.helpTitle) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("help_center_back")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = TavenIndigoSoft,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = TavenWhite,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                                    contentDescription = null,
                                    tint = TavenIndigo,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.helpTitle,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = TavenObsidian
                            )
                            Text(
                                text = strings.helpSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = TavenMutedText
                            )
                        }
                    }
                }
            }

            itemsIndexed(guides, key = { idx, _ -> "guide_$idx" }) { _, guide ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = TavenSurfaceSoft,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = TavenWhite,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = guide.icon,
                                    contentDescription = null,
                                    tint = TavenIndigo,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = guide.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = TavenObsidian
                            )
                            Text(
                                text = guide.body,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TavenMutedText
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = strings.helpFaqTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TavenObsidian,
                    modifier = Modifier.padding(top = 6.dp, start = 4.dp)
                )
            }

            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = TavenSurfaceSoft,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        faqs.forEachIndexed { idx, faq ->
                            val expanded = expandedFaqIndex == idx
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        expandedFaqIndex = if (expanded) null else idx
                                    }
                                    .padding(horizontal = 16.dp, vertical = 14.dp)
                                    .testTag("help_faq_item_$idx")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 32.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = faq.question,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = TavenObsidian,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = null,
                                        tint = TavenMutedText
                                    )
                                }
                                AnimatedVisibility(visible = expanded) {
                                    Text(
                                        text = faq.answer,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TavenMutedText,
                                        modifier = Modifier.padding(top = 8.dp)
                                    )
                                }
                            }
                            if (idx < faqs.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    color = TavenOutlineLight
                                )
                            }
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = onOpenSupport,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TavenIndigo,
                        contentColor = TavenWhite
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("help_open_support_button")
                ) {
                    Icon(Icons.Rounded.SupportAgent, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.helpContactSupportBtn, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
