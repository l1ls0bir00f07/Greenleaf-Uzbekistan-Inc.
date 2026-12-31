/**
 * Static bilingual (RU / UZ) Google Play compliance pages for GREENLEAF Uzbekistan.
 * Zero dynamic user input interpolation, zero inline scripts (enforced via strict CSP).
 */

const SHARED_CSS = `
  :root {
    color-scheme: light;
    --bg: #f4f8f3;
    --card: #ffffff;
    --text: #16241b;
    --muted: #4b5e51;
    --accent: #1d7a46;
    --accent-soft: #e6f3eb;
    --border: #d8e5da;
  }
  * { box-sizing: border-box; }
  body {
    margin: 0;
    font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
    background: var(--bg);
    color: var(--text);
    line-height: 1.6;
  }
  header {
    background: linear-gradient(135deg, #165e36, #1d7a46);
    color: #fff;
    padding: 28px 20px;
  }
  .wrap { max-width: 860px; margin: 0 auto; padding: 0 18px; }
  nav { display: flex; flex-wrap: wrap; gap: 10px; margin-top: 14px; }
  nav a {
    color: #fff;
    text-decoration: none;
    background: rgba(255,255,255,0.16);
    padding: 6px 12px;
    border-radius: 999px;
    font-size: 14px;
    font-weight: 600;
  }
  main { padding: 26px 0 48px; }
  .card {
    background: var(--card);
    border: 1px solid var(--border);
    border-radius: 18px;
    padding: 22px;
    margin-bottom: 18px;
  }
  h1 { margin: 0 0 6px; font-size: 26px; }
  h2 { margin: 0 0 12px; font-size: 19px; color: var(--accent); }
  ul { padding-left: 20px; margin: 8px 0; }
  .pill {
    display: inline-block;
    background: var(--accent-soft);
    color: var(--accent);
    padding: 3px 10px;
    border-radius: 999px;
    font-size: 12px;
    font-weight: 700;
    margin-bottom: 8px;
  }
  table { width: 100%; border-collapse: collapse; margin-top: 8px; font-size: 14px; }
  th, td { text-align: left; padding: 10px 8px; border-bottom: 1px solid var(--border); vertical-align: top; }
  th { color: var(--muted); font-weight: 600; }
  footer { color: var(--muted); font-size: 13px; text-align: center; padding: 16px; }
`;

function renderDocument(title, heading, subtitle, bodyHtml) {
  return `<!DOCTYPE html>
<html lang="ru">
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1" />
  <title>${title}</title>
  <style>${SHARED_CSS}</style>
</head>
<body>
  <header>
    <div class="wrap">
      <h1>GREENLEAF — ${heading}</h1>
      <div>${subtitle}</div>
      <nav aria-label="Legal navigation">
        <a href="/privacy-policy">Privacy Policy / Maxfiylik</a>
        <a href="/account-deletion">Account Deletion / Akkountni o'chirish</a>
        <a href="/terms">Terms of Use / Shartlar</a>
      </nav>
    </div>
  </header>
  <main class="wrap">
    ${bodyHtml}
  </main>
  <footer class="wrap">
    GREENLEAF Uzbekistan &middot; Support: +998 99 133 74 211 &middot; HTTPS Protected
  </footer>
</body>
</html>`;
}

export const PRIVACY_POLICY_HTML = renderDocument(
  'GREENLEAF Privacy Policy & Data Safety',
  'Политика конфиденциальности / Maxfiylik siyosati',
  'Дата обновления / Yangilangan sana: 2026 &middot; Официальное приложение GREENLEAF Uzbekistan',
  `
  <section class="card">
    <span class="pill">Google Play Data Safety &amp; Privacy</span>
    <h2>Какие данные обрабатываются / Qanday ma'lumotlar qayta ishlanadi</h2>
    <table>
      <thead>
        <tr>
          <th>Категория / Toifa</th>
          <th>Цель / Maqsad</th>
          <th>Защита / Himoya</th>
        </tr>
      </thead>
      <tbody>
        <tr>
          <td>Имя и электронная почта (Google Sign-In)<br/>Ism va email</td>
          <td>Авторизация, история заказов, защита аккаунта<br/>Kirish va buyurtmalar tarixi</td>
          <td>HTTPS + Firebase Auth, без передачи рекламным сетям<br/>HTTPS + shifrlash</td>
        </tr>
        <tr>
          <td>Номер телефона (+998) и адреса доставки<br/>Telefon va yetkazish manzili</td>
          <td>SMS-подтверждение и курьерская доставка<br/>SMS tasdiqlash va kuryer yetkazishi</td>
          <td>Android Keystore AES-256-GCM локально, правила доступа по UID<br/>Lokal AES-256-GCM shifrlash</td>
        </tr>
        <tr>
          <td>Точные/приблизительные координаты карты (по разрешению)<br/>Xarita koordinatalari (ruxsat bilan)</td>
          <td>Выбор точки доставки на карте Узбекистана<br/>Xaritada yetkazish nuqtasini tanlash</td>
          <td>Обрабатывается только при явном выборе пользователем, валидация границ РУз<br/>Faqat foydalanuvchi tanlovida</td>
        </tr>
        <tr>
          <td>Заказы, корзина, избранное и уведомления<br/>Buyurtmalar, savatcha, sevimlilar</td>
          <td>Оформление покупок и статусы доставки<br/>Xarid va yetkazish holati</td>
          <td>Не продаётся третьим лицам, рекламные SDK отсутствуют<br/>Uchinchi shaxslarga sotilmaydi</td>
        </tr>
      </tbody>
    </table>
  </section>

  <section class="card">
    <h2>Разрешения устройства / Qurilma ruxsatlari</h2>
    <ul>
      <li><strong>Геолокация (только во время использования)</strong> — необязательна; адрес можно ввести вручную. / <em>Joylashuv majburiy emas, manzilni qo'lda kiritish mumkin.</em></li>
      <li><strong>Уведомления (Android 13+)</strong> — только для статусов ваших заказов. / <em>Bildirishnomalar faqat buyurtma holati uchun.</em></li>
      <li><strong>Фото и хранилище</strong> — широкие разрешения на память не запрашиваются; используется системный Photo Picker.</li>
    </ul>
  </section>

  <section class="card">
    <h2>Удаление и права пользователя / Foydalanuvchi huquqlari</h2>
    <p>Вы можете в любой момент удалить свой аккаунт и персональные данные прямо в приложении (<strong>Профиль &rarr; Удалить аккаунт</strong>) или оформить запрос через страницу <a href="/account-deletion">удаления аккаунта</a>.</p>
    <p>Siz istalgan vaqtda ilova ichida (<strong>Profil &rarr; Akkountni o'chirish</strong>) yoki <a href="/account-deletion">veb-sahifa</a> orqali ma'lumotlaringizni o'chirishingiz mumkin.</p>
  </section>
  `
);

export const ACCOUNT_DELETION_HTML = renderDocument(
  'GREENLEAF Account & Data Deletion',
  'Удаление аккаунта / Akkountni o‘chirish',
  'Инструкция для пользователей GREENLEAF и проверки Google Play',
  `
  <section class="card">
    <span class="pill">Step 1 &mdash; Instant In-App Deletion</span>
    <h2>Удаление прямо в приложении / Ilova ichida o‘chirish</h2>
    <ol>
      <li>Откройте приложение <strong>GREENLEAF</strong> и войдите в свой профиль. / <em>GREENLEAF ilovasini oching va Profil bo‘limiga kiring.</em></li>
      <li>Прокрутите вниз и нажмите <strong>«Удалить аккаунт и данные»</strong>. / <em>«Akkount va ma'lumotlarni o'chirish» tugmasini bosing.</em></li>
      <li>Подтвердите удаление. При давнем входе система попросит повторно войти через Google для безопасности.</li>
    </ol>
  </section>

  <section class="card">
    <span class="pill">Step 2 &mdash; Web &amp; Support Request</span>
    <h2>Удаление без доступа к приложению / Ilovasiz o‘chirish so‘rovi</h2>
    <p>Если вы удалили приложение, свяжитесь с поддержкой GREENLEAF с номера или email, привязанного к аккаунту, либо отправьте авторизованный запрос с Firebase ID-токеном на защищённый API-маршрут <code>POST /api/v1/account/delete-request</code>.</p>
    <ul>
      <li><strong>Горячая линия / Qo'llab-quvvatlash:</strong> +998 99 133 74 211</li>
      <li><strong>Срок обработки / Ko'rib chiqish muddati:</strong> до 72 часов / 72 soatgacha</li>
    </ul>
  </section>

  <section class="card">
    <h2>Что удаляется и что хранится / Nima o‘chiriladi</h2>
    <ul>
      <li><strong>Удаляется немедленно / Darhol o‘chiriladi:</strong> профиль пользователя, привязанный телефон, сохранённые адреса и координаты, корзина, избранное, персональные уведомления и локальный зашифрованный кэш на устройстве.</li>
      <li><strong>Хранится по закону / Qonun talabi bo‘yicha:</strong> обезличенные финансовые записи о завершённых заказах могут храниться для бухгалтерской отчётности и налогового учёта в установленный законодательством РУз срок без использования в маркетинге.</li>
    </ul>
  </section>
  `
);

export const TERMS_HTML = renderDocument(
  'GREENLEAF Terms of Use',
  'Пользовательское соглашение / Foydalanish shartlari',
  'GREENLEAF Uzbekistan E-Commerce Platform',
  `
  <section class="card">
    <h2>Основные условия / Asosiy shartlar</h2>
    <ul>
      <li>Платформа предназначена для розничного заказа сертифицированной продукции GREENLEAF на территории Республики Узбекистан.</li>
      <li>Оформление заказа доступно после подтверждения номера телефона (+998) и указания точного адреса доставки.</li>
      <li>Администраторы и курьеры обязаны соблюдать конфиденциальность данных получателя и не использовать их вне исполнения заказа.</li>
      <li>Полный текст из 20 разделов (RU/UZ) также доступен внутри приложения в разделе <strong>Профиль &rarr; Пользовательское соглашение</strong>.</li>
    </ul>
  </section>
  `
);
