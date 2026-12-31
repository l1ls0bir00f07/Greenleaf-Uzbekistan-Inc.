(function () {
  'use strict';

  // Keep admin auth token strictly in memory (never in localStorage/sessionStorage).
  let sessionToken = null;
  let sessionEmail = '';
  let lang = 'ru';
  let activeTab = 'analytics';
  let searchQuery = '';
  let dashboard = {
    products: [],
    categories: [],
    brands: [],
    homeBanners: [],
    orders: [],
    customers: [],
    analytics: {
      totalRevenueUzs: 0,
      averageOrderValueUzs: 0,
      activeOrdersCount: 0,
      totalOrdersCount: 0,
      customersCount: 0,
      productsCount: 0,
      lowStockCount: 0,
      statusBreakdown: {},
      topCategories: [],
    },
  };
  let toastTimer = null;

  const PRESET_KEYS = [
    { key: 'img_hero_botanical', label: 'Serum' },
    { key: 'img_cat_cosmetics', label: 'Cosmetics' },
    { key: 'img_cat_home_wellness', label: 'Wellness' },
    { key: 'img_cat_family_kitchen', label: 'Home/Baby' },
  ];

  const FEATURED_TAGS = ['none', 'bestseller', 'new', 'special', 'recommended'];
  const ORDER_STATUSES = ['pending', 'confirmed', 'processing', 'shipped', 'delivered', 'cancelled'];

  const I18N = {
    ru: {
      adminConsoleSub: 'Админ-панель управления',
      loginTitle: 'Вход администратора',
      loginSubtitle: 'Введите логин и пароль для управления магазином, товарами и заказами.',
      setupTitle: 'Первичная настройка доступа',
      setupSubtitle: 'Задайте логин и надёжный пароль для веб-панели TAVEN.',
      emailLabel: 'Email / Логин',
      passwordLabel: 'Пароль',
      confirmPasswordLabel: 'Повторите пароль',
      loginBtn: 'Войти в панель',
      createAdminBtn: 'Создать доступ',
      setupNotice: 'Первый запуск: задайте email и пароль администратора (минимум 8 символов). Для продакшена задайте ADMIN_PANEL_PASSWORD в Render.',
      passwordMismatch: 'Пароли не совпадают.',
      tabAnalytics: 'Аналитика',
      tabProducts: 'Товары и склад',
      tabOrders: 'Заказы',
      tabCustomers: 'Клиенты и роли',
      tabTaxonomy: 'Категории и бренды',
      tabHome: 'Главная',
      logoutBtn: 'Выйти',
      refreshBtn: 'Обновить',
      kpiRevenue: 'Выручка',
      kpiAvgOrder: 'Средний чек',
      kpiActiveOrders: 'Активные заказы',
      kpiCustomers: 'Клиенты',
      kpiLowStock: 'Мало на складе (≤10)',
      kpiProducts: 'Всего товаров',
      statusFunnel: 'Статусы заказов',
      revenueByCategory: 'Выручка по категориям',
      exportCsv: 'Экспорт CSV',
      printPdf: 'Печать / PDF',
      addProduct: 'Добавить товар',
      editProduct: 'Редактировать товар',
      searchPlaceholder: 'Поиск по названию или бренду...',
      edit: 'Изменить',
      delete: 'Удалить',
      save: 'Сохранить',
      cancel: 'Отмена',
      activeLabel: 'Активен',
      hiddenLabel: 'Скрыт',
      lowStock: 'Мало',
      stockLabel: 'Склад',
      uploadImage: 'Загрузить фото',
      uploading: 'Загрузка...',
      imageUrlLabel: 'Ссылка на фото (HTTPS)',
      addCategory: 'Добавить категорию',
      addBrand: 'Добавить бренд',
      categoriesTitle: 'Категории',
      brandsTitle: 'Бренды',
      heroBannersTitle: 'Баннеры главной',
      announcementsTitle: 'Объявления',
      newArrivalsTitle: 'Секция «Новинки»',
      addBanner: 'Добавить баннер',
      addAnnouncement: 'Добавить объявление',
      makeAdmin: 'Назначить админом',
      removeAdmin: 'Снять права админа',
      superAdminBadge: 'Владелец (защищён)',
      adminBadge: 'Админ',
      customerBadge: 'Покупатель',
      noData: 'Пока нет данных в облачной базе.',
      savedToast: 'Изменения сохранены в облаке',
      deletedToast: 'Запись удалена',
      uploadOk: 'Изображение загружено в облако',
      firestoreSetupTitle: 'Требуется подключение Firestore на сервере',
      firestoreSetupBody: 'Задайте переменные окружения FIREBASE_PROJECT_ID, FIRESTORE_DATABASE_ID и FIREBASE_SERVICE_ACCOUNT_JSON в панели Render и перезапустите сервис.',
      diagMissingSa: 'FIREBASE_SERVICE_ACCOUNT_JSON: переменная не найдена или пуста на сервере (проверьте точное имя и нажмите Manual Deploy / Save & Deploy).',
      diagInvalidSaJson: 'FIREBASE_SERVICE_ACCOUNT_JSON: значение не распознано как JSON или Base64 (вставьте полное содержимое файла сервисного ключа без лишних символов).',
      diagMissingSaFields: 'FIREBASE_SERVICE_ACCOUNT_JSON: JSON прочитан, но в нём нет полей client_email или private_key (нужен ключ типа Service Account).',
      diagSaLooksLikePath: 'FIREBASE_SERVICE_ACCOUNT_JSON: указан путь к файлу, а не сам текст JSON. Вставьте содержимое файла (или его Base64).',
      diagWrongGoogleServices: 'FIREBASE_SERVICE_ACCOUNT_JSON: вставлен клиентский файл google-services.json вместо ключа Service Account. Скачайте ключ в Firebase Console → Настройки проекта → Сервисные аккаунты → Создать новый закрытый ключ.',
      diagMissingProject: 'FIREBASE_PROJECT_ID: не задан (и отсутствует project_id внутри ключа).',
      diagMissingDb: 'FIRESTORE_DATABASE_ID: не задан (будет использована база (default)).',
      diagWhitespaceKey: 'В имени одной из переменных Render обнаружены лишние пробелы — перепроверьте имена ключей.',
      diagCaseMismatchKey: 'Имя одной из переменных Render указано в неверном регистре — используйте строго ЗАГЛАВНЫЕ буквы.',
      orderWord: 'Заказ',
      orderDetailsTitle: 'Подробности заказа',
      recipientLabel: 'Получатель',
      fullNameLabel: 'ФИО',
      phoneLabel: 'Телефон',
      deliveryLabel: 'Доставка и оплата',
      cityLabel: 'Город',
      addressLabel: 'Адрес',
      pickupStoreLabel: 'Пункт выдачи',
      paymentLabel: 'Способ оплаты',
      paymentMethodOnline: 'Картой онлайн',
      paymentMethodCard: 'Картой',
      paymentMethodCash: 'Наличными',
      paymentStatusLabel: 'Статус оплаты',
      commentLabel: 'Комментарий',
      itemsTitle: 'Товары в заказе',
      openDetails: 'Подробнее →',
      copyBtn: 'Копировать номер',
      copiedToast: 'Номер заказа скопирован',
      subtotalLabel: 'Товары',
      deliveryFeeLabel: 'Доставка',
      totalLabel: 'Итого',
      freeLabel: 'Бесплатно',
      createdAtLabel: 'Создан',
      updatedAtLabel: 'Обновлён',
      pickupLabel: 'Самовывоз Fargo',
      courierLabel: 'Доставка до двери',
      callPhone: 'Позвонить клиенту',
      statusLabel: 'Статус заказа',
      itemsCountSuffix: 'шт.',
      status: {
        pending: 'Ожидает',
        confirmed: 'Подтверждён',
        processing: 'В сборке',
        shipped: 'В пути',
        delivered: 'Доставлен',
        cancelled: 'Отменён',
      },
      subtitles: {
        analytics: 'Оперативный обзор продаж, статусов и остатков',
        products: 'Управление карточками товаров, фото и складом (мгновенная синхронизация)',
        orders: 'Контроль статусов заказов и уведомление клиентов',
        customers: 'Просмотр покупателей и управление ролями доступа',
        taxonomy: 'Настройка видимости категорий и брендов в каталоге',
        home: 'Hero-баннеры, объявления и новинки главного экрана',
      },
    },
    uz: {
      adminConsoleSub: 'Boshqaruv paneli',
      loginTitle: 'Administrator kirishi',
      loginSubtitle: 'Do‘kon, mahsulotlar va buyurtmalarni boshqarish uchun login va parolni kiriting.',
      setupTitle: 'Birlamchi kirishni sozlash',
      setupSubtitle: 'TAVEN veb-paneli uchun email va kuchli parol yarating.',
      emailLabel: 'Email / Login',
      passwordLabel: 'Parol',
      confirmPasswordLabel: 'Parolni tasdiqlang',
      loginBtn: 'Panelga kirish',
      createAdminBtn: 'Kirishni yaratish',
      setupNotice: 'Birinchi ishga tushirish: email va parolni kiriting (kamida 8 ta belgi). Ishlab chiqarish uchun Render da ADMIN_PANEL_PASSWORD belgilang.',
      passwordMismatch: 'Parollar mos emas.',
      tabAnalytics: 'Tahlil',
      tabProducts: 'Mahsulotlar',
      tabOrders: 'Buyurtmalar',
      tabCustomers: 'Mijozlar va rollar',
      tabTaxonomy: 'Toifalar va brendlar',
      tabHome: 'Bosh sahifa',
      logoutBtn: 'Chiqish',
      refreshBtn: 'Yangilash',
      kpiRevenue: 'Tushum',
      kpiAvgOrder: 'O‘rtacha chek',
      kpiActiveOrders: 'Faol buyurtmalar',
      kpiCustomers: 'Mijozlar',
      kpiLowStock: 'Kam qolgan (≤10)',
      kpiProducts: 'Jami mahsulotlar',
      statusFunnel: 'Buyurtma holatlari',
      revenueByCategory: 'Toifa bo‘yicha tushum',
      exportCsv: 'CSV eksport',
      printPdf: 'Chop etish / PDF',
      addProduct: 'Mahsulot qo‘shish',
      editProduct: 'Mahsulotni tahrirlash',
      searchPlaceholder: 'Nomi yoki brend bo‘yicha qidirish...',
      edit: 'Tahrirlash',
      delete: 'O‘chirish',
      save: 'Saqlash',
      cancel: 'Bekor qilish',
      activeLabel: 'Faol',
      hiddenLabel: 'Yashirilgan',
      lowStock: 'Kam',
      stockLabel: 'Ombor',
      uploadImage: 'Rasm yuklash',
      uploading: 'Yuklanmoqda...',
      imageUrlLabel: 'Rasm havolasi (HTTPS)',
      addCategory: 'Toifa qo‘shish',
      addBrand: 'Brend qo‘shish',
      categoriesTitle: 'Toifalar',
      brandsTitle: 'Brendlar',
      heroBannersTitle: 'Bosh sahifa bannerlari',
      announcementsTitle: 'E‘lonlar',
      newArrivalsTitle: '«Yangi mahsulotlar» bo‘limi',
      addBanner: 'Banner qo‘shish',
      addAnnouncement: 'E‘lon qo‘shish',
      makeAdmin: 'Admin qilish',
      removeAdmin: 'Admin huquqini olish',
      superAdminBadge: 'Egasi (himoyalangan)',
      adminBadge: 'Admin',
      customerBadge: 'Xaridor',
      noData: 'Bulutli bazada hozircha ma‘lumot yo‘q.',
      savedToast: 'O‘zgarishlar bulutda saqlandi',
      deletedToast: 'Yozuv o‘chirildi',
      uploadOk: 'Rasm bulutga yuklandi',
      firestoreSetupTitle: 'Serverda Firestore ulanishi kerak',
      firestoreSetupBody: 'Render panelida FIREBASE_PROJECT_ID, FIRESTORE_DATABASE_ID va FIREBASE_SERVICE_ACCOUNT_JSON o‘zgaruvchilarini sozlab, xizmatni qayta ishga tushiring.',
      diagMissingSa: 'FIREBASE_SERVICE_ACCOUNT_JSON: serverda topilmadi yoki bo‘sh (kalit nomini tekshiring va Save & Deploy / Manual Deploy bosing).',
      diagInvalidSaJson: 'FIREBASE_SERVICE_ACCOUNT_JSON: qiymat JSON yoki Base64 sifatida o‘qilmadi (kalit faylining to‘liq matnini qo‘ying).',
      diagMissingSaFields: 'FIREBASE_SERVICE_ACCOUNT_JSON: JSON o‘qildi, lekin client_email yoki private_key maydoni yo‘q (Service Account kaliti kerak).',
      diagSaLooksLikePath: 'FIREBASE_SERVICE_ACCOUNT_JSON: fayl yo‘li kiritilgan, JSON matni emas. Fayl ichidagi JSON (yoki Base64) ni joylashtiring.',
      diagWrongGoogleServices: 'FIREBASE_SERVICE_ACCOUNT_JSON: Service Account kaliti o‘rniga google-services.json qo‘yilgan. Kalitni Firebase Console → Loyiha sozlamalari → Xizmat hisoblari bo‘limidan yuklab oling.',
      diagMissingProject: 'FIREBASE_PROJECT_ID: ko‘rsatilmagan (kalit ichida ham project_id topilmadi).',
      diagMissingDb: 'FIRESTORE_DATABASE_ID: ko‘rsatilmagan ((default) baza ishlatiladi).',
      diagWhitespaceKey: 'Render o‘zgaruvchilari nomida ortiqcha bo‘sh joy aniqlandi — nomlarni tekshiring.',
      diagCaseMismatchKey: 'Render o‘zgaruvchisi nomi noto‘g‘ri registrda — faqat KATTA harflardan foydalaning.',
      orderWord: 'Buyurtma',
      orderDetailsTitle: 'Buyurtma tafsilotlari',
      recipientLabel: 'Qabul qiluvchi',
      fullNameLabel: 'F.I.Sh.',
      phoneLabel: 'Telefon',
      deliveryLabel: 'Yetkazish va to‘lov',
      cityLabel: 'Shahar',
      addressLabel: 'Manzil',
      pickupStoreLabel: 'Topshirish punkti',
      paymentLabel: 'To‘lov usuli',
      paymentMethodOnline: 'Karta orqali onlayn',
      paymentMethodCard: 'Karta bilan',
      paymentMethodCash: 'Naqd pul',
      paymentStatusLabel: 'To‘lov holati',
      commentLabel: 'Izoh',
      itemsTitle: 'Buyurtmadagi mahsulotlar',
      openDetails: 'Batafsil →',
      copyBtn: 'Raqamni nusxalash',
      copiedToast: 'Buyurtma raqami nusxalandi',
      subtotalLabel: 'Mahsulotlar',
      deliveryFeeLabel: 'Yetkazib berish',
      totalLabel: 'Jami',
      freeLabel: 'Bepul',
      createdAtLabel: 'Yaratilgan',
      updatedAtLabel: 'Yangilangan',
      pickupLabel: 'Fargo punktidan olib ketish',
      courierLabel: 'Eshikkacha yetkazish',
      callPhone: 'Mijozga qo‘ng‘iroq qilish',
      statusLabel: 'Buyurtma holati',
      itemsCountSuffix: 'dona',
      status: {
        pending: 'Kutilmoqda',
        confirmed: 'Tasdiqlangan',
        processing: 'Yig‘ilmoqda',
        shipped: 'Yo‘lda',
        delivered: 'Yetkazildi',
        cancelled: 'Bekor qilindi',
      },
      subtitles: {
        analytics: 'Savdo, buyurtma holatlari va qoldiqlar tahlili',
        products: 'Mahsulotlar, rasmlar va ombor boshqaruvi',
        orders: 'Buyurtma holatlari va mijoz bildirishnomalari',
        customers: 'Xaridorlar ro‘yxati va kirish rollari',
        taxonomy: 'Katalog toifalari va brendlarni boshqarish',
        home: 'Hero bannerlar, e‘lonlar va yangi mahsulotlar',
      },
    },
  };

  function t(key) {
    return (I18N[lang] && I18N[lang][key]) || I18N.ru[key] || key;
  }

  function formatUzs(value) {
    const num = Math.round(Number(value) || 0);
    return num.toString().replace(/\B(?=(\d{3})+(?!\d))/g, ' ') + ' UZS';
  }

  function formatOrderDate(raw) {
    if (!raw) return '—';
    try {
      const date = typeof raw === 'number' ? new Date(raw) : new Date(raw);
      if (Number.isNaN(date.getTime())) return String(raw);
      return date.toLocaleString(lang === 'uz' ? 'uz-UZ' : 'ru-RU', {
        year: 'numeric',
        month: 'short',
        day: '2-digit',
        hour: '2-digit',
        minute: '2-digit',
      });
    } catch {
      return String(raw);
    }
  }

  function getOrderPhone(order) {
    return (order && (order.customerPhone || order.phone)) ? String(order.customerPhone || order.phone) : '';
  }

  function getItemUnitPrice(item) {
    return Number((item && (item.priceUzs ?? item.unitPriceUzs)) ?? 0) || 0;
  }

  function getPaymentLabel(code) {
    const c = String(code || '').toLowerCase();
    if (c === 'cash') return t('paymentMethodCash');
    if (c === 'card') return t('paymentMethodCard');
    return t('paymentMethodOnline');
  }

  function orderStatusBadgeClass(status) {
    const s = String(status || 'pending').toLowerCase();
    if (s === 'delivered') return 'badge-success';
    if (s === 'cancelled') return 'badge-error';
    if (s === 'pending') return 'badge-amber';
    return 'badge-indigo';
  }

  function safeImageUrl(raw) {
    if (typeof raw !== 'string') return '';
    const trimmed = raw.trim();
    if (!trimmed) return '';
    if (trimmed.startsWith('/uploads/')) {
      const rest = trimmed.slice('/uploads/'.length);
      return /^[A-Za-z0-9_-]+\.(jpg|png|webp)$/.test(rest) ? trimmed : '';
    }
    try {
      const u = new URL(trimmed);
      if (u.protocol === 'https:' || u.protocol === 'http:') return u.toString();
    } catch {
      return '';
    }
    return '';
  }

  function el(tag, props, children) {
    const node = document.createElement(tag);
    if (props) {
      for (const [k, v] of Object.entries(props)) {
        if (v === null || v === undefined || v === false) continue;
        if (k === 'className') node.className = String(v);
        else if (k === 'text') node.textContent = String(v);
        else if (k.startsWith('on') && typeof v === 'function') {
          node.addEventListener(k.slice(2).toLowerCase(), v);
        } else if (k === 'value') node.value = String(v);
        else if (k === 'checked') node.checked = Boolean(v);
        else if (k === 'disabled') node.disabled = Boolean(v);
        else node.setAttribute(k, String(v));
      }
    }
    if (Array.isArray(children)) {
      for (const child of children) {
        if (child === null || child === undefined || child === false) continue;
        node.appendChild(typeof child === 'string' ? document.createTextNode(child) : child);
      }
    }
    return node;
  }

  function clearNode(node) {
    while (node.firstChild) node.removeChild(node.firstChild);
  }

  function showToast(msg) {
    const bar = document.getElementById('toast-bar');
    bar.textContent = String(msg);
    bar.classList.remove('hidden');
    if (toastTimer) clearTimeout(toastTimer);
    toastTimer = setTimeout(() => bar.classList.add('hidden'), 3200);
  }

  function csvCell(val) {
    let s = String(val ?? '');
    if (/^[=+\-@\t\r]/.test(s)) s = "'" + s;
    return '"' + s.replace(/"/g, '""') + '"';
  }

  async function apiFetch(url, options = {}) {
    const headers = Object.assign({}, options.headers || {});
    if (sessionToken) headers.Authorization = 'Bearer ' + sessionToken;
    const resp = await fetch(url, Object.assign({}, options, { headers }));
    let data = {};
    try {
      data = await resp.json();
    } catch {
      data = {};
    }
    if (resp.status === 401 && sessionToken) {
      sessionToken = null;
      showAuthView();
    }
    return { ok: resp.ok, status: resp.status, data };
  }

  function applyStaticI18n() {
    document.querySelectorAll('[data-i18n]').forEach((node) => {
      node.textContent = t(node.getAttribute('data-i18n'));
    });
    document.querySelectorAll('.lang-btn').forEach((btn) => {
      btn.classList.toggle('active', btn.getAttribute('data-lang') === lang);
    });
    updateHeader();
  }

  function updateHeader() {
    const titles = {
      analytics: t('tabAnalytics'),
      products: t('tabProducts'),
      orders: t('tabOrders'),
      customers: t('tabCustomers'),
      taxonomy: t('tabTaxonomy'),
      home: t('tabHome'),
    };
    document.getElementById('page-title').textContent = titles[activeTab] || '';
    document.getElementById('page-subtitle').textContent = (I18N[lang].subtitles && I18N[lang].subtitles[activeTab]) || '';
  }

  function showAuthView(authStatus) {
    document.getElementById('app-view').classList.add('hidden');
    document.getElementById('auth-view').classList.remove('hidden');
    const err = document.getElementById('auth-error');
    err.classList.add('hidden');
    err.textContent = '';

    const loginForm = document.getElementById('login-form');
    const setupForm = document.getElementById('setup-form');
    const requiresSetup = Boolean(authStatus && authStatus.requiresSetup);
    loginForm.classList.toggle('hidden', requiresSetup);
    setupForm.classList.toggle('hidden', !requiresSetup);
    document.getElementById('auth-title').textContent = requiresSetup ? t('setupTitle') : t('loginTitle');
    document.getElementById('auth-subtitle').textContent = requiresSetup ? t('setupSubtitle') : t('loginSubtitle');
  }

  function showAppView() {
    document.getElementById('auth-view').classList.add('hidden');
    document.getElementById('app-view').classList.remove('hidden');
    document.getElementById('session-user').textContent = sessionEmail || 'admin';
    applyStaticI18n();
    loadDashboard();
  }

  async function loadDashboard() {
    const banner = document.getElementById('config-banner');
    const { ok, status, data } = await apiFetch('/api/v1/admin/dashboard');
    if (!ok) {
      clearNode(banner);
      if (status === 503) {
        banner.appendChild(el('strong', { text: t('firestoreSetupTitle') }));
        banner.appendChild(el('div', { text: t('firestoreSetupBody') }));
        const diag = data && data.diagnostics;
        if (diag && typeof diag === 'object') {
          const issues = [];
          if (diag.serviceAccountStatus === 'missing') issues.push(t('diagMissingSa'));
          else if (diag.serviceAccountStatus === 'invalid_json') issues.push(t('diagInvalidSaJson'));
          else if (diag.serviceAccountStatus === 'missing_fields') issues.push(t('diagMissingSaFields'));
          else if (diag.serviceAccountStatus === 'looks_like_path') issues.push(t('diagSaLooksLikePath'));
          else if (diag.serviceAccountStatus === 'wrong_file_google_services') issues.push(t('diagWrongGoogleServices'));
          if (!diag.hasProjectId) issues.push(t('diagMissingProject'));
          if (!diag.hasDatabaseId) issues.push(t('diagMissingDb'));
          if (diag.hasWhitespaceEnvKey) issues.push(t('diagWhitespaceKey'));
          if (diag.hasCaseMismatchEnvKey) issues.push(t('diagCaseMismatchKey'));
          if (issues.length > 0) {
            const list = el('ul', { className: 'config-diag-list' });
            issues.forEach((msg) => list.appendChild(el('li', { text: msg })));
            banner.appendChild(list);
          }
        }
      } else {
        banner.appendChild(el('strong', { text: data.error || 'Error loading dashboard' }));
      }
      banner.classList.remove('hidden');
      renderActiveTab();
      return;
    }
    banner.classList.add('hidden');
    dashboard = data;
    renderActiveTab();
  }

  function renderActiveTab() {
    updateHeader();
    document.querySelectorAll('.nav-item').forEach((btn) => {
      btn.classList.toggle('active', btn.getAttribute('data-tab') === activeTab);
    });
    document.querySelectorAll('.tab-panel').forEach((panel) => {
      panel.classList.toggle('active', panel.id === 'tab-' + activeTab);
    });

    if (activeTab === 'analytics') renderAnalytics();
    else if (activeTab === 'products') renderProducts();
    else if (activeTab === 'orders') renderOrders();
    else if (activeTab === 'customers') renderCustomers();
    else if (activeTab === 'taxonomy') renderTaxonomy();
    else if (activeTab === 'home') renderHomeContent();
  }

  function buildThumb(item, fallbackText) {
    const url = safeImageUrl(item && item.imageUrl);
    const wrap = el('div', { className: 'thumb' });
    if (url) {
      const img = el('img', { src: url, alt: item.nameRu || item.titleRu || '' });
      img.addEventListener('error', () => {
        clearNode(wrap);
        wrap.textContent = fallbackText;
      });
      wrap.appendChild(img);
    } else {
      wrap.textContent = fallbackText;
    }
    return wrap;
  }

  function renderAnalytics() {
    const root = document.getElementById('tab-analytics');
    clearNode(root);
    const a = dashboard.analytics || {};

    const actionBar = el('div', { className: 'section-bar' }, [
      el('div'),
      el('div', { className: 'topbar-actions' }, [
        el('button', { type: 'button', className: 'btn btn-soft btn-sm', text: t('exportCsv'), onClick: exportOrdersCsv }),
        el('button', { type: 'button', className: 'btn btn-outline btn-sm', text: t('printPdf'), onClick: () => window.print() }),
      ]),
    ]);
    root.appendChild(actionBar);

    const kpis = el('div', { className: 'kpi-grid' }, [
      kpiCard(t('kpiRevenue'), formatUzs(a.totalRevenueUzs), 'kpi-accent-indigo'),
      kpiCard(t('kpiAvgOrder'), formatUzs(a.averageOrderValueUzs), ''),
      kpiCard(t('kpiActiveOrders'), String(a.activeOrdersCount || 0), 'kpi-accent-success'),
      kpiCard(t('kpiCustomers'), String(a.customersCount || 0), ''),
      kpiCard(t('kpiProducts'), String(a.productsCount || 0), ''),
      kpiCard(t('kpiLowStock'), String(a.lowStockCount || 0), (a.lowStockCount || 0) > 0 ? 'kpi-accent-coral' : ''),
    ]);
    root.appendChild(kpis);

    const statusCard = el('div', { className: 'card' }, [el('h3', { text: t('statusFunnel'), style: 'margin-top:0' })]);
    const totalOrders = Math.max(1, Number(a.totalOrdersCount) || 0);
    ORDER_STATUSES.forEach((st) => {
      const count = (a.statusBreakdown && a.statusBreakdown[st]) || 0;
      const pct = Math.round((count / totalOrders) * 100);
      statusCard.appendChild(
        el('div', { className: 'bar-row' }, [
          el('div', { className: 'bar-meta' }, [
            el('span', { text: I18N[lang].status[st] || st }),
            el('span', { text: `${count} (${pct}%)` }),
          ]),
          el('div', { className: 'bar-track' }, [
            el('div', { className: 'bar-fill', style: `width:${pct}%` }),
          ]),
        ])
      );
    });

    const catCard = el('div', { className: 'card' }, [el('h3', { text: t('revenueByCategory'), style: 'margin-top:0' })]);
    const topCats = Array.isArray(a.topCategories) ? a.topCategories : [];
    if (topCats.length === 0) {
      catCard.appendChild(el('div', { className: 'empty-state', text: t('noData') }));
    } else {
      const maxRev = Math.max(1, topCats[0].revenueUzs || 1);
      topCats.forEach((c) => {
        const pct = Math.round(((c.revenueUzs || 0) / maxRev) * 100);
        catCard.appendChild(
          el('div', { className: 'bar-row' }, [
            el('div', { className: 'bar-meta' }, [
              el('span', { text: lang === 'uz' ? c.nameUz : c.nameRu }),
              el('span', { text: formatUzs(c.revenueUzs) }),
            ]),
            el('div', { className: 'bar-track' }, [
              el('div', { className: 'bar-fill', style: `width:${pct}%` }),
            ]),
          ])
        );
      });
    }

    root.appendChild(el('div', { className: 'split-grid' }, [statusCard, catCard]));
  }

  function kpiCard(label, value, extraClass) {
    return el('div', { className: 'kpi-card' }, [
      el('div', { className: 'kpi-label', text: label }),
      el('div', { className: 'kpi-value ' + (extraClass || ''), text: value }),
    ]);
  }

  function exportOrdersCsv() {
    const header = ['OrderNumber', 'Customer', 'Phone', 'City', 'Address', 'DeliveryMethod', 'PaymentMethod', 'Status', 'TotalUZS', 'CreatedAt'];
    const rows = (dashboard.orders || []).map((o) => [
      o.orderNumber || o.id,
      o.customerName || '',
      getOrderPhone(o),
      o.city || '',
      o.address || o.pickupStore || '',
      o.deliveryMethod || '',
      o.paymentMethod || '',
      o.status || '',
      o.totalUzs || 0,
      o.createdAt || '',
    ]);
    const csv = [header, ...rows].map((r) => r.map(csvCell).join(',')).join('\n');
    const blob = new Blob(['\uFEFF' + csv], { type: 'text/csv;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const link = el('a', { href: url, download: 'taven_orders.csv' });
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
    URL.revokeObjectURL(url);
  }

  function renderProducts() {
    const root = document.getElementById('tab-products');
    clearNode(root);

    const search = el('input', {
      type: 'search',
      className: 'search-input',
      placeholder: t('searchPlaceholder'),
      value: searchQuery,
      onInput: (e) => {
        searchQuery = e.target.value;
        renderProductGrid(grid);
      },
    });

    root.appendChild(
      el('div', { className: 'section-bar' }, [
        search,
        el('button', {
          type: 'button',
          className: 'btn btn-primary',
          text: '+ ' + t('addProduct'),
          onClick: () => openProductModal(null),
        }),
      ])
    );

    const grid = el('div', { className: 'item-grid' });
    root.appendChild(grid);
    renderProductGrid(grid);
  }

  function renderProductGrid(grid) {
    clearNode(grid);
    const q = searchQuery.trim().toLowerCase();
    const list = (dashboard.products || []).filter((p) => {
      if (!q) return true;
      return (
        String(p.nameRu || '').toLowerCase().includes(q) ||
        String(p.nameUz || '').toLowerCase().includes(q) ||
        String(p.brand || '').toLowerCase().includes(q)
      );
    });
    if (list.length === 0) {
      grid.appendChild(el('div', { className: 'card empty-state', text: t('noData') }));
      return;
    }

    list.forEach((p) => {
      const lowStock = (Number(p.stock) || 0) <= 10;
      const card = el('div', { className: 'product-card' }, [
        buildThumb(p, String(p.brand || 'TV').slice(0, 2).toUpperCase()),
        el('div', { className: 'item-body' }, [
          el('div', { className: 'item-title', text: lang === 'uz' ? (p.nameUz || p.nameRu) : p.nameRu }),
          el('div', { className: 'item-meta', text: `${p.brand || ''} · ${t('stockLabel')}: ${p.stock ?? 0}` }),
          el('div', { className: 'price-row' }, [
            el('span', { className: 'price-now', text: formatUzs(p.priceUzs) }),
            Number(p.originalPriceUzs) > Number(p.priceUzs)
              ? el('span', { className: 'price-old', text: formatUzs(p.originalPriceUzs) })
              : null,
          ]),
          el('div', { className: 'badge-row' }, [
            el('span', {
              className: 'badge ' + (p.active !== false ? 'badge-success' : 'badge-muted'),
              text: p.active !== false ? t('activeLabel') : t('hiddenLabel'),
            }),
            lowStock ? el('span', { className: 'badge badge-error', text: t('lowStock') }) : null,
            p.featuredTag && p.featuredTag !== 'none'
              ? el('span', { className: 'badge badge-indigo', text: String(p.featuredTag).toUpperCase() })
              : null,
          ]),
          el('div', { className: 'topbar-actions' }, [
            el('button', { type: 'button', className: 'btn btn-soft btn-sm', text: t('edit'), onClick: () => openProductModal(p) }),
            el('button', {
              type: 'button',
              className: 'btn btn-danger btn-sm',
              text: t('delete'),
              onClick: async () => {
                if (!window.confirm(`${t('delete')} "${p.nameRu}"?`)) return;
                const res = await apiFetch('/api/v1/admin/products/' + encodeURIComponent(p.id), { method: 'DELETE' });
                if (res.ok) {
                  showToast(t('deletedToast'));
                  loadDashboard();
                } else showToast(res.data.error || 'Error');
              },
            }),
          ]),
        ]),
      ]);
      grid.appendChild(card);
    });
  }

  function openModal(title, bodyNode) {
    const backdrop = document.getElementById('modal-backdrop');
    const card = document.getElementById('modal-card');
    clearNode(card);
    card.appendChild(
      el('div', { className: 'modal-head' }, [
        el('h2', { text: title }),
        el('button', { type: 'button', className: 'btn btn-outline btn-sm', text: '✕', onClick: closeModal }),
      ])
    );
    card.appendChild(bodyNode);
    backdrop.classList.remove('hidden');
  }

  function closeModal() {
    document.getElementById('modal-backdrop').classList.add('hidden');
  }

  function createImageUploaderRow(state, previewContainer) {
    function refreshPreview() {
      clearNode(previewContainer);
      previewContainer.appendChild(buildThumb({ imageUrl: state.imageUrl }, 'IMG'));
    }
    refreshPreview();

    const urlInput = el('input', {
      type: 'url',
      placeholder: 'https://...',
      value: state.imageUrl || '',
      onInput: (e) => {
        state.imageUrl = e.target.value.trim();
        refreshPreview();
      },
    });

    const fileInput = el('input', { type: 'file', accept: 'image/jpeg,image/png,image/webp', className: 'hidden' });
    const uploadBtn = el('button', {
      type: 'button',
      className: 'btn btn-soft btn-sm',
      text: t('uploadImage'),
      onClick: () => fileInput.click(),
    });

    fileInput.addEventListener('change', async () => {
      const file = fileInput.files && fileInput.files[0];
      if (!file) return;
      if (file.size > 5 * 1024 * 1024) {
        showToast('Max 5 MB');
        return;
      }
      uploadBtn.disabled = true;
      uploadBtn.textContent = t('uploading');
      try {
        const res = await fetch('/api/v1/admin/upload-image', {
          method: 'POST',
          headers: {
            Authorization: 'Bearer ' + sessionToken,
            'Content-Type': file.type || 'image/jpeg',
          },
          body: await file.arrayBuffer(),
        });
        const data = await res.json().catch(() => ({}));
        if (res.ok && data.imageUrl) {
          state.imageUrl = data.imageUrl;
          urlInput.value = data.imageUrl;
          refreshPreview();
          showToast(t('uploadOk'));
        } else {
          showToast(data.error || 'Upload failed');
        }
      } catch {
        showToast('Upload error');
      } finally {
        uploadBtn.disabled = false;
        uploadBtn.textContent = t('uploadImage');
        fileInput.value = '';
      }
    });

    return { urlInput, uploadBtn, fileInput };
  }

  function openProductModal(existing) {
    const isNew = !existing;
    const state = {
      imageUrl: (existing && existing.imageUrl) || '',
      imageKey: (existing && existing.imageKey) || 'img_hero_botanical',
      featuredTag: (existing && existing.featuredTag) || 'none',
      specs: Array.isArray(existing && existing.specs) ? [...existing.specs] : [],
      active: existing ? existing.active !== false : true,
    };

    const previewWrap = el('div');
    const uploader = createImageUploaderRow(state, previewWrap);

    const nameRu = el('input', { value: (existing && existing.nameRu) || '', required: 'true' });
    const nameUz = el('input', { value: (existing && existing.nameUz) || '' });
    const catSelect = el('select', {}, (dashboard.categories || []).map((c) => {
      const opt = el('option', { value: c.id, text: lang === 'uz' ? c.nameUz : c.nameRu });
      if (existing && existing.categoryId === c.id) opt.selected = true;
      return opt;
    }));
    const brandSelect = el('select', {}, (dashboard.brands || []).map((b) => {
      const opt = el('option', { value: b.name, text: b.name });
      if (existing && existing.brand === b.name) opt.selected = true;
      return opt;
    }));
    const priceInput = el('input', { type: 'number', min: '1', value: (existing && existing.priceUzs) || '' });
    const origPriceInput = el('input', { type: 'number', min: '0', value: (existing && existing.originalPriceUzs) || '' });
    const stockInput = el('input', { type: 'number', min: '0', value: existing ? existing.stock : 20 });
    const descRu = el('textarea', { rows: '3', value: (existing && existing.descriptionRu) || '' });
    const descUz = el('textarea', { rows: '3', value: (existing && existing.descriptionUz) || '' });
    const activeChk = el('input', { type: 'checkbox', checked: state.active });

    const presetRow = el('div', { className: 'chip-row' });
    function renderPresets() {
      clearNode(presetRow);
      PRESET_KEYS.forEach((p) => {
        presetRow.appendChild(
          el('button', {
            type: 'button',
            className: 'chip-btn ' + (state.imageKey === p.key ? 'active' : ''),
            text: p.label,
            onClick: () => {
              state.imageKey = p.key;
              renderPresets();
            },
          })
        );
      });
    }
    renderPresets();

    const tagRow = el('div', { className: 'chip-row' });
    function renderTags() {
      clearNode(tagRow);
      FEATURED_TAGS.forEach((tag) => {
        tagRow.appendChild(
          el('button', {
            type: 'button',
            className: 'chip-btn ' + (state.featuredTag === tag ? 'active' : ''),
            text: tag.toUpperCase(),
            onClick: () => {
              state.featuredTag = tag;
              renderTags();
            },
          })
        );
      });
    }
    renderTags();

    const specsWrap = el('div', { className: 'form-stack' });
    function renderSpecs() {
      clearNode(specsWrap);
      state.specs.forEach((spec, idx) => {
        specsWrap.appendChild(
          el('div', { className: 'spec-row' }, [
            el('span', { text: spec }),
            el('button', {
              type: 'button',
              className: 'btn btn-danger btn-sm',
              text: '✕',
              onClick: () => {
                state.specs.splice(idx, 1);
                renderSpecs();
              },
            }),
          ])
        );
      });
    }
    renderSpecs();

    const specKeyIn = el('input', { placeholder: 'Параметр' });
    const specValIn = el('input', { placeholder: 'Значение' });

    const form = el('form', {
      className: 'form-stack',
      onSubmit: async (e) => {
        e.preventDefault();
        const payload = {
          nameRu: nameRu.value.trim(),
          nameUz: nameUz.value.trim() || nameRu.value.trim(),
          categoryId: catSelect.value || 'cat_skincare',
          brand: brandSelect.value || 'SEALUXE',
          priceUzs: Number(priceInput.value) || 0,
          originalPriceUzs: Number(origPriceInput.value) || 0,
          stock: Number(stockInput.value) || 0,
          descriptionRu: descRu.value.trim(),
          descriptionUz: descUz.value.trim() || descRu.value.trim(),
          imageKey: state.imageKey,
          imageUrl: state.imageUrl,
          featuredTag: state.featuredTag,
          specs: state.specs,
          active: activeChk.checked,
          popularity: existing ? existing.popularity || 80 : 80,
        };
        const path = isNew ? '/api/v1/admin/products' : '/api/v1/admin/products/' + encodeURIComponent(existing.id);
        const res = await apiFetch(path, {
          method: isNew ? 'POST' : 'PUT',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify(payload),
        });
        if (res.ok) {
          closeModal();
          showToast(t('savedToast'));
          loadDashboard();
        } else {
          showToast(res.data.error || 'Error');
        }
      },
    }, [
      el('div', { className: 'upload-box' }, [
        previewWrap,
        el('div', { className: 'form-stack', style: 'flex:1' }, [
          el('div', { className: 'topbar-actions' }, [uploader.uploadBtn, uploader.fileInput]),
          el('label', { className: 'field' }, [el('span', { text: t('imageUrlLabel') }), uploader.urlInput]),
        ]),
      ]),
      presetRow,
      el('div', { className: 'field-grid-2' }, [
        el('label', { className: 'field' }, [el('span', { text: 'Название (RU)' }), nameRu]),
        el('label', { className: 'field' }, [el('span', { text: 'Nomi (UZ)' }), nameUz]),
      ]),
      el('div', { className: 'field-grid-2' }, [
        el('label', { className: 'field' }, [el('span', { text: t('categoriesTitle') }), catSelect]),
        el('label', { className: 'field' }, [el('span', { text: t('brandsTitle') }), brandSelect]),
      ]),
      el('div', { className: 'field-grid-3' }, [
        el('label', { className: 'field' }, [el('span', { text: 'Цена (UZS)' }), priceInput]),
        el('label', { className: 'field' }, [el('span', { text: 'Старая цена' }), origPriceInput]),
        el('label', { className: 'field' }, [el('span', { text: t('stockLabel') }), stockInput]),
      ]),
      el('label', { className: 'field' }, [el('span', { text: 'Описание (RU)' }), descRu]),
      el('label', { className: 'field' }, [el('span', { text: 'Tavsif (UZ)' }), descUz]),
      tagRow,
      el('div', { className: 'field' }, [el('span', { text: 'Характеристики' }), specsWrap]),
      el('div', { className: 'field-grid-3' }, [
        specKeyIn,
        specValIn,
        el('button', {
          type: 'button',
          className: 'btn btn-soft btn-sm',
          text: '+ Spec',
          onClick: () => {
            if (specKeyIn.value.trim() && specValIn.value.trim() && state.specs.length < 20) {
              state.specs.push(`${specKeyIn.value.trim()}: ${specValIn.value.trim()}`);
              specKeyIn.value = '';
              specValIn.value = '';
              renderSpecs();
            }
          },
        }),
      ]),
      el('label', { className: 'toggle-line' }, [el('span', { text: t('activeLabel') }), activeChk]),
      el('div', { className: 'topbar-actions', style: 'justify-content:flex-end' }, [
        el('button', { type: 'button', className: 'btn btn-outline', text: t('cancel'), onClick: closeModal }),
        el('button', { type: 'submit', className: 'btn btn-primary', text: t('save') }),
      ]),
    ]);

    openModal(isNew ? t('addProduct') : t('editProduct'), form);
  }

  async function updateOrderStatus(orderId, newStatus, onUpdated) {
    const res = await apiFetch('/api/v1/admin/orders/' + encodeURIComponent(orderId) + '/status', {
      method: 'PATCH',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ status: newStatus }),
    });
    if (res.ok) {
      showToast(t('savedToast'));
      await loadDashboard();
      if (typeof onUpdated === 'function') {
        const refreshed = (dashboard.orders || []).find((x) => x.id === orderId);
        onUpdated(refreshed || null);
      }
    } else {
      showToast(res.data.error || 'Error');
    }
  }

  function buildOrderItemThumb(item, className) {
    const url = safeImageUrl(item && item.imageUrl);
    const fallback = String((item && (item.brand || item.nameRu)) || 'TV').slice(0, 2).toUpperCase();
    const wrap = el('div', { className });
    if (url) {
      const img = el('img', { src: url, alt: (item && (item.nameRu || item.nameUz)) || '' });
      img.addEventListener('error', () => {
        clearNode(wrap);
        wrap.textContent = fallback;
      });
      wrap.appendChild(img);
    } else {
      wrap.textContent = fallback;
    }
    return wrap;
  }

  function buildDetailRow(label, value, extraValueClass) {
    return el('div', { className: 'detail-row' }, [
      el('span', { className: 'detail-label', text: label }),
      el('span', { className: 'detail-value' + (extraValueClass ? ' ' + extraValueClass : ''), text: value || '—' }),
    ]);
  }

  function openOrderDetailsModal(order) {
    if (!order) return;
    const orderNum = order.orderNumber || order.id;
    const phone = getOrderPhone(order);
    const isPickup = String(order.deliveryMethod || '').toLowerCase() === 'pickup';
    const currentStatus = String(order.status || 'pending').toLowerCase();
    const items = Array.isArray(order.items) ? order.items : [];
    const totalUnits = items.reduce((sum, it) => sum + Math.max(1, Number(it.quantity) || 1), 0);

    const body = el('div');

    // Header meta + copy button
    body.appendChild(
      el('div', { className: 'order-copy-row' }, [
        el('div', {}, [
          el('span', {
            className: 'badge ' + orderStatusBadgeClass(currentStatus),
            text: (I18N[lang].status && I18N[lang].status[currentStatus]) || currentStatus,
          }),
          el('div', { className: 'item-meta', style: 'margin-top:6px', text: `ID: ${order.id || '—'} · ${formatOrderDate(order.createdAt)}` }),
        ]),
        el('button', {
          type: 'button',
          className: 'btn btn-soft btn-sm',
          text: t('copyBtn'),
          onClick: async () => {
            try {
              await navigator.clipboard.writeText(String(orderNum));
              showToast(t('copiedToast'));
            } catch {
              showToast(String(orderNum));
            }
          },
        }),
      ])
    );

    // Recipient block
    const recipientNodes = [
      el('h4', { className: 'detail-section-title', text: t('recipientLabel') }),
      buildDetailRow(t('fullNameLabel'), order.customerName || '—'),
      buildDetailRow(t('phoneLabel'), phone || '—'),
      buildDetailRow('User ID', order.userId || '—'),
    ];
    if (phone) {
      const dialDigits = phone.replace(/[^+0-9]/g, '');
      recipientNodes.push(
        el('a', {
          href: 'tel:' + dialDigits,
          className: 'btn btn-primary btn-sm phone-cta',
          text: `${t('callPhone')}: ${phone}`,
        })
      );
    }
    body.appendChild(el('div', { className: 'detail-section' }, recipientNodes));

    // Delivery & Payment block
    const deliveryNodes = [
      el('h4', { className: 'detail-section-title', text: t('deliveryLabel') }),
      buildDetailRow(t('deliveryLabel'), isPickup ? t('pickupLabel') : t('courierLabel')),
      buildDetailRow(t('cityLabel'), order.city || '—'),
      buildDetailRow(t('addressLabel'), order.address || order.pickupStore || '—'),
    ];
    if (order.pickupStore) {
      deliveryNodes.push(buildDetailRow(t('pickupStoreLabel'), order.pickupStore));
    }
    deliveryNodes.push(
      buildDetailRow(t('paymentLabel'), getPaymentLabel(order.paymentMethod)),
      buildDetailRow(t('paymentStatusLabel'), order.paymentStatus || 'pending')
    );
    if (order.comment) {
      deliveryNodes.push(buildDetailRow(t('commentLabel'), order.comment));
    }
    if (order.updatedAt) {
      deliveryNodes.push(buildDetailRow(t('updatedAtLabel'), formatOrderDate(order.updatedAt)));
    }
    body.appendChild(el('div', { className: 'detail-section' }, deliveryNodes));

    // Items list with product images
    body.appendChild(
      el('h4', {
        className: 'detail-section-title',
        style: 'margin:14px 0 8px',
        text: `${t('itemsTitle')} (${totalUnits} ${t('itemsCountSuffix')})`,
      })
    );
    if (items.length === 0) {
      body.appendChild(el('div', { className: 'item-meta', style: 'margin-bottom:12px', text: '—' }));
    } else {
      const itemsList = el('div', { className: 'order-item-list' });
      items.forEach((item) => {
        const name = lang === 'uz' ? (item.nameUz || item.nameRu || item.productId || '—') : (item.nameRu || item.nameUz || item.productId || '—');
        const unitPrice = getItemUnitPrice(item);
        const qty = Math.max(1, Number(item.quantity) || 1);
        const metaParts = [];
        if (item.brand) metaParts.push(item.brand);
        metaParts.push(`${formatUzs(unitPrice)} × ${qty}`);
        itemsList.appendChild(
          el('div', { className: 'order-item-row' }, [
            buildOrderItemThumb(item, 'order-item-thumb'),
            el('div', { className: 'order-item-info' }, [
              el('div', { className: 'order-item-name', text: name }),
              el('div', { className: 'order-item-meta', text: metaParts.join(' · ') }),
            ]),
            el('div', { className: 'order-item-sum', text: formatUzs(unitPrice * qty) }),
          ])
        );
      });
      body.appendChild(itemsList);
    }

    // Financial totals breakdown
    const deliveryFee = Number(order.deliveryFeeUzs) || 0;
    const subtotalVal = Number(order.subtotalUzs) || items.reduce((s, it) => s + getItemUnitPrice(it) * Math.max(1, Number(it.quantity) || 1), 0);
    body.appendChild(
      el('div', { className: 'detail-section detail-section-highlight' }, [
        buildDetailRow(t('subtotalLabel'), formatUzs(subtotalVal)),
        buildDetailRow(t('deliveryFeeLabel'), deliveryFee <= 0 ? t('freeLabel') : formatUzs(deliveryFee)),
        buildDetailRow(t('totalLabel'), formatUzs(order.totalUzs), 'detail-value-total'),
      ])
    );

    // Inline status selector inside modal
    body.appendChild(el('h4', { className: 'detail-section-title', style: 'margin:14px 0 8px', text: t('statusLabel') }));
    body.appendChild(
      el('div', { className: 'chip-row', style: 'margin-top:0' }, ORDER_STATUSES.map((st) =>
        el('button', {
          type: 'button',
          className: 'chip-btn ' + (currentStatus === st ? 'active' : ''),
          text: I18N[lang].status[st] || st,
          onClick: () => {
            if (currentStatus === st) return;
            updateOrderStatus(order.id, st, (updatedOrder) => {
              if (updatedOrder) openOrderDetailsModal(updatedOrder);
            });
          },
        })
      ))
    );

    openModal(`${t('orderWord')} ${orderNum}`, body);
  }

  function renderOrders() {
    const root = document.getElementById('tab-orders');
    clearNode(root);
    const list = dashboard.orders || [];
    if (list.length === 0) {
      root.appendChild(el('div', { className: 'card empty-state', text: t('noData') }));
      return;
    }

    list.forEach((o) => {
      const currentStatus = String(o.status || 'pending').toLowerCase();
      const phone = getOrderPhone(o);
      const items = Array.isArray(o.items) ? o.items : [];
      const totalUnits = items.reduce((sum, it) => sum + Math.max(1, Number(it.quantity) || 1), 0);

      const chips = el('div', { className: 'chip-row' }, ORDER_STATUSES.map((st) =>
        el('button', {
          type: 'button',
          className: 'chip-btn ' + (currentStatus === st ? 'active' : ''),
          text: I18N[lang].status[st] || st,
          onClick: (e) => {
            e.stopPropagation();
            if (currentStatus === st) return;
            updateOrderStatus(o.id, st);
          },
        })
      ));

      const thumbsStrip = items.length > 0
        ? el('div', { className: 'order-summary-strip' }, [
            ...items.slice(0, 5).map((item) => buildOrderItemThumb(item, 'order-mini-thumb')),
            items.length > 5 ? el('span', { className: 'item-meta', text: `+${items.length - 5}` }) : null,
          ])
        : null;

      root.appendChild(
        el('div', {
          className: 'card order-card-clickable',
          role: 'button',
          tabindex: '0',
          onClick: () => openOrderDetailsModal(o),
          onKeydown: (e) => {
            if (e.key === 'Enter' || e.key === ' ') {
              e.preventDefault();
              openOrderDetailsModal(o);
            }
          },
        }, [
          el('div', { className: 'row-between' }, [
            el('div', {}, [
              el('strong', { text: o.orderNumber || o.id }),
              el('div', { className: 'item-meta', text: `${o.customerName || '—'} · ${phone || '—'}` }),
              el('div', { className: 'item-meta', text: formatOrderDate(o.createdAt) }),
            ]),
            el('div', { style: 'text-align:right' }, [
              el('span', {
                className: 'badge ' + orderStatusBadgeClass(currentStatus),
                text: I18N[lang].status[currentStatus] || currentStatus,
              }),
              el('div', { className: 'price-now', style: 'margin-top:6px', text: formatUzs(o.totalUzs) }),
            ]),
          ]),
          el('div', { className: 'item-meta', style: 'margin-top:6px', text: [o.city, o.address || o.pickupStore].filter(Boolean).join(' · ') }),
          thumbsStrip,
          chips,
          el('div', { className: 'order-card-footer' }, [
            el('span', { className: 'item-meta', style: 'margin:0', text: `${t('itemsTitle')}: ${totalUnits} ${t('itemsCountSuffix')}` }),
            el('span', { className: 'order-details-link', text: t('openDetails') }),
          ]),
        ])
      );
    });
  }

  function renderCustomers() {
    const root = document.getElementById('tab-customers');
    clearNode(root);
    const list = dashboard.customers || [];
    if (list.length === 0) {
      root.appendChild(el('div', { className: 'card empty-state', text: t('noData') }));
      return;
    }

    list.forEach((c) => {
      const role = String(c.role || 'customer').toLowerCase();
      const isSuper = role === 'super_admin';
      const isAdm = role === 'admin' || Boolean(c.isAdminRegistry);
      const badgeClass = isSuper ? 'badge-amber' : isAdm ? 'badge-indigo' : 'badge-muted';
      const badgeText = isSuper ? t('superAdminBadge') : isAdm ? t('adminBadge') : t('customerBadge');

      root.appendChild(
        el('div', { className: 'card row-between' }, [
          el('div', {}, [
            el('div', { className: 'item-title', text: c.fullName || c.email || c.id }),
            el('div', { className: 'item-meta', text: `${c.email || '—'} · ${c.phone || '—'} · ${c.ordersCount || 0} заказов · ${formatUzs(c.totalSpentUzs)}` }),
            el('span', { className: 'badge ' + badgeClass, text: badgeText }),
          ]),
          isSuper
            ? el('span', { className: 'badge badge-amber', text: 'LOCKED' })
            : el('button', {
                type: 'button',
                className: isAdm ? 'btn btn-danger btn-sm' : 'btn btn-soft btn-sm',
                text: isAdm ? t('removeAdmin') : t('makeAdmin'),
                onClick: async () => {
                  const res = await apiFetch('/api/v1/admin/customers/' + encodeURIComponent(c.id) + '/role', {
                    method: 'PATCH',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({ makeAdmin: !isAdm }),
                  });
                  if (res.ok) {
                    showToast(t('savedToast'));
                    loadDashboard();
                  } else showToast(res.data.error || 'Error');
                },
              }),
        ])
      );
    });
  }

  function renderTaxonomy() {
    const root = document.getElementById('tab-taxonomy');
    clearNode(root);

    const catBox = el('div', { className: 'card' }, [
      el('div', { className: 'row-between', style: 'margin-bottom:12px' }, [
        el('h3', { text: t('categoriesTitle'), style: 'margin:0' }),
        el('button', { type: 'button', className: 'btn btn-primary btn-sm', text: '+ ' + t('addCategory'), onClick: () => openCategoryModal() }),
      ]),
    ]);
    (dashboard.categories || []).forEach((c) => {
      catBox.appendChild(
        el('div', { className: 'spec-row', style: 'margin-bottom:8px' }, [
          el('span', { text: `${lang === 'uz' ? c.nameUz : c.nameRu} (${c.active !== false ? t('activeLabel') : t('hiddenLabel')})` }),
          el('button', {
            type: 'button',
            className: 'btn btn-soft btn-sm',
            text: c.active !== false ? t('hiddenLabel') : t('activeLabel'),
            onClick: async () => {
              await apiFetch('/api/v1/admin/categories/' + encodeURIComponent(c.id), {
                method: 'PUT',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify(Object.assign({}, c, { active: c.active === false })),
              });
              loadDashboard();
            },
          }),
        ])
      );
    });

    const brandBox = el('div', { className: 'card' }, [
      el('div', { className: 'row-between', style: 'margin-bottom:12px' }, [
        el('h3', { text: t('brandsTitle'), style: 'margin:0' }),
        el('button', { type: 'button', className: 'btn btn-primary btn-sm', text: '+ ' + t('addBrand'), onClick: () => openBrandModal() }),
      ]),
    ]);
    (dashboard.brands || []).forEach((b) => {
      brandBox.appendChild(
        el('div', { className: 'spec-row', style: 'margin-bottom:8px' }, [
          el('span', { text: `${b.name} (${b.active !== false ? t('activeLabel') : t('hiddenLabel')})` }),
          el('button', {
            type: 'button',
            className: 'btn btn-soft btn-sm',
            text: b.active !== false ? t('hiddenLabel') : t('activeLabel'),
            onClick: async () => {
              await apiFetch('/api/v1/admin/brands/' + encodeURIComponent(b.id), {
                method: 'PUT',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify(Object.assign({}, b, { active: b.active === false })),
              });
              loadDashboard();
            },
          }),
        ])
      );
    });

    root.appendChild(el('div', { className: 'split-grid' }, [catBox, brandBox]));
  }

  function openCategoryModal() {
    const nameRu = el('input', { required: 'true' });
    const nameUz = el('input');
    const subRu = el('input');
    const form = el('form', {
      className: 'form-stack',
      onSubmit: async (e) => {
        e.preventDefault();
        const res = await apiFetch('/api/v1/admin/categories', {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ nameRu: nameRu.value, nameUz: nameUz.value, subtitleRu: subRu.value, sortOrder: (dashboard.categories || []).length + 1, active: true }),
        });
        if (res.ok) {
          closeModal();
          showToast(t('savedToast'));
          loadDashboard();
        }
      },
    }, [
      el('label', { className: 'field' }, [el('span', { text: 'Название (RU)' }), nameRu]),
      el('label', { className: 'field' }, [el('span', { text: 'Nomi (UZ)' }), nameUz]),
      el('label', { className: 'field' }, [el('span', { text: 'Подзаголовок' }), subRu]),
      el('button', { type: 'submit', className: 'btn btn-primary', text: t('save') }),
    ]);
    openModal(t('addCategory'), form);
  }

  function openBrandModal() {
    const nameIn = el('input', { required: 'true' });
    const tagRu = el('input');
    const form = el('form', {
      className: 'form-stack',
      onSubmit: async (e) => {
        e.preventDefault();
        const res = await apiFetch('/api/v1/admin/brands', {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ name: nameIn.value, taglineRu: tagRu.value, sortOrder: (dashboard.brands || []).length + 1, active: true }),
        });
        if (res.ok) {
          closeModal();
          showToast(t('savedToast'));
          loadDashboard();
        }
      },
    }, [
      el('label', { className: 'field' }, [el('span', { text: 'Бренд' }), nameIn]),
      el('label', { className: 'field' }, [el('span', { text: 'Слоган' }), tagRu]),
      el('button', { type: 'submit', className: 'btn btn-primary', text: t('save') }),
    ]);
    openModal(t('addBrand'), form);
  }

  function renderHomeContent() {
    const root = document.getElementById('tab-home');
    clearNode(root);
    const banners = dashboard.homeBanners || [];
    const heroes = banners.filter((b) => (b.kind || 'hero') === 'hero');
    const anns = banners.filter((b) => b.kind === 'announcement');

    const heroCard = el('div', { className: 'card' }, [
      el('div', { className: 'row-between', style: 'margin-bottom:12px' }, [
        el('h3', { text: t('heroBannersTitle'), style: 'margin:0' }),
        el('button', { type: 'button', className: 'btn btn-primary btn-sm', text: '+ ' + t('addBanner'), onClick: () => openBannerModal('hero', null) }),
      ]),
    ]);
    heroes.forEach((b) => heroCard.appendChild(bannerRow(b)));

    const annCard = el('div', { className: 'card' }, [
      el('div', { className: 'row-between', style: 'margin-bottom:12px' }, [
        el('h3', { text: t('announcementsTitle'), style: 'margin:0' }),
        el('button', { type: 'button', className: 'btn btn-soft btn-sm', text: '+ ' + t('addAnnouncement'), onClick: () => openBannerModal('announcement', null) }),
      ]),
    ]);
    anns.forEach((b) => annCard.appendChild(bannerRow(b)));

    const newCard = el('div', { className: 'card' }, [el('h3', { text: t('newArrivalsTitle'), style: 'margin-top:0' })]);
    (dashboard.products || []).slice(0, 30).forEach((p) => {
      const isNew = p.featuredTag === 'new';
      newCard.appendChild(
        el('div', { className: 'spec-row', style: 'margin-bottom:8px' }, [
          el('span', { text: lang === 'uz' ? (p.nameUz || p.nameRu) : p.nameRu }),
          el('button', {
            type: 'button',
            className: isNew ? 'btn btn-primary btn-sm' : 'btn btn-outline btn-sm',
            text: isNew ? 'NEW ✓' : 'NEW +',
            onClick: async () => {
              await apiFetch('/api/v1/admin/products/' + encodeURIComponent(p.id), {
                method: 'PUT',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify(Object.assign({}, p, { featuredTag: isNew ? 'none' : 'new' })),
              });
              loadDashboard();
            },
          }),
        ])
      );
    });

    root.appendChild(heroCard);
    root.appendChild(annCard);
    root.appendChild(newCard);
  }

  function bannerRow(b) {
    return el('div', { className: 'product-card', style: 'margin-bottom:10px' }, [
      buildThumb(b, 'BN'),
      el('div', { className: 'item-body' }, [
        el('div', { className: 'item-title', text: lang === 'uz' ? (b.titleUz || b.titleRu) : b.titleRu }),
        el('div', { className: 'item-meta', text: b.subtitleRu || '' }),
        el('div', { className: 'topbar-actions' }, [
          el('button', { type: 'button', className: 'btn btn-soft btn-sm', text: t('edit'), onClick: () => openBannerModal(b.kind || 'hero', b) }),
          el('button', {
            type: 'button',
            className: 'btn btn-danger btn-sm',
            text: t('delete'),
            onClick: async () => {
              await apiFetch('/api/v1/admin/banners/' + encodeURIComponent(b.id), { method: 'DELETE' });
              showToast(t('deletedToast'));
              loadDashboard();
            },
          }),
        ]),
      ]),
    ]);
  }

  function openBannerModal(kind, existing) {
    const isNew = !existing;
    const state = { imageUrl: (existing && existing.imageUrl) || '', imageKey: (existing && existing.imageKey) || 'img_hero_botanical' };
    const previewWrap = el('div');
    const uploader = createImageUploaderRow(state, previewWrap);

    const titleRu = el('input', { value: (existing && existing.titleRu) || '', required: 'true' });
    const titleUz = el('input', { value: (existing && existing.titleUz) || '' });
    const subRu = el('input', { value: (existing && existing.subtitleRu) || '' });
    const ctaRu = el('input', { value: (existing && existing.ctaLabelRu) || '' });
    const activeChk = el('input', { type: 'checkbox', checked: existing ? existing.active !== false : true });

    const form = el('form', {
      className: 'form-stack',
      onSubmit: async (e) => {
        e.preventDefault();
        const path = isNew ? '/api/v1/admin/banners' : '/api/v1/admin/banners/' + encodeURIComponent(existing.id);
        const res = await apiFetch(path, {
          method: isNew ? 'POST' : 'PUT',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({
            kind,
            titleRu: titleRu.value.trim(),
            titleUz: titleUz.value.trim() || titleRu.value.trim(),
            subtitleRu: subRu.value.trim(),
            ctaLabelRu: ctaRu.value.trim(),
            imageKey: state.imageKey,
            imageUrl: state.imageUrl,
            targetType: (existing && existing.targetType) || 'catalog',
            targetValue: (existing && existing.targetValue) || '',
            sortOrder: (existing && existing.sortOrder) || 1,
            active: activeChk.checked,
          }),
        });
        if (res.ok) {
          closeModal();
          showToast(t('savedToast'));
          loadDashboard();
        }
      },
    }, [
      el('div', { className: 'upload-box' }, [
        previewWrap,
        el('div', { className: 'form-stack', style: 'flex:1' }, [
          el('div', { className: 'topbar-actions' }, [uploader.uploadBtn, uploader.fileInput]),
          el('label', { className: 'field' }, [el('span', { text: t('imageUrlLabel') }), uploader.urlInput]),
        ]),
      ]),
      el('label', { className: 'field' }, [el('span', { text: 'Заголовок (RU)' }), titleRu]),
      el('label', { className: 'field' }, [el('span', { text: 'Sarlavha (UZ)' }), titleUz]),
      el('label', { className: 'field' }, [el('span', { text: 'Описание' }), subRu]),
      el('label', { className: 'field' }, [el('span', { text: 'Кнопка (CTA)' }), ctaRu]),
      el('label', { className: 'toggle-line' }, [el('span', { text: t('activeLabel') }), activeChk]),
      el('button', { type: 'submit', className: 'btn btn-primary', text: t('save') }),
    ]);

    openModal(isNew ? t('addBanner') : t('edit'), form);
  }

  async function init() {
    document.querySelectorAll('.lang-btn').forEach((btn) => {
      btn.addEventListener('click', () => {
        lang = btn.getAttribute('data-lang') === 'uz' ? 'uz' : 'ru';
        applyStaticI18n();
        if (sessionToken) renderActiveTab();
      });
    });

    document.querySelectorAll('.nav-item').forEach((btn) => {
      btn.addEventListener('click', () => {
        activeTab = btn.getAttribute('data-tab') || 'analytics';
        renderActiveTab();
      });
    });

    document.getElementById('refresh-btn').addEventListener('click', loadDashboard);
    document.getElementById('logout-btn').addEventListener('click', () => {
      sessionToken = null;
      sessionEmail = '';
      checkAuthStatus();
    });
    document.getElementById('modal-backdrop').addEventListener('click', (e) => {
      if (e.target === e.currentTarget) closeModal();
    });

    document.getElementById('login-form').addEventListener('submit', async (e) => {
      e.preventDefault();
      const err = document.getElementById('auth-error');
      err.classList.add('hidden');
      const email = document.getElementById('login-email').value.trim();
      const password = document.getElementById('login-password').value;
      const res = await fetch('/api/v1/admin/auth/login', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ email, password }),
      });
      const data = await res.json().catch(() => ({}));
      if (res.ok && data.token) {
        sessionToken = data.token;
        sessionEmail = data.email || email || 'admin';
        document.getElementById('login-password').value = '';
        showAppView();
      } else {
        err.textContent = data.error || 'Invalid login or password.';
        err.classList.remove('hidden');
      }
    });

    document.getElementById('setup-form').addEventListener('submit', async (e) => {
      e.preventDefault();
      const err = document.getElementById('auth-error');
      err.classList.add('hidden');
      const email = document.getElementById('setup-email').value.trim();
      const password = document.getElementById('setup-password').value;
      const confirm = document.getElementById('setup-password-confirm').value;
      if (password !== confirm) {
        err.textContent = t('passwordMismatch');
        err.classList.remove('hidden');
        return;
      }
      const res = await fetch('/api/v1/admin/auth/setup', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ email, password }),
      });
      const data = await res.json().catch(() => ({}));
      if (res.ok && data.token) {
        sessionToken = data.token;
        sessionEmail = data.email || email;
        showAppView();
      } else {
        err.textContent = data.error || 'Setup failed.';
        err.classList.remove('hidden');
      }
    });

    applyStaticI18n();
    startKeepAlivePing();
    await checkAuthStatus();
  }

  function startKeepAlivePing() {
    const INTERVAL_MS = 14 * 60 * 1000;
    const ping = () => {
      fetch('/health', { method: 'GET', cache: 'no-store' }).catch(() => {});
    };
    setInterval(ping, INTERVAL_MS);
  }

  async function checkAuthStatus() {
    try {
      const res = await fetch('/api/v1/admin/auth/status');
      const status = await res.json().catch(() => ({}));
      showAuthView(status);
    } catch {
      showAuthView({});
    }
  }

  init();
})();
