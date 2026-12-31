import { createSign, randomBytes } from 'node:crypto';

const OAUTH_TOKEN_URL = 'https://oauth2.googleapis.com/token';
const FIRESTORE_SCOPE = 'https://www.googleapis.com/auth/datastore';
const UPSTREAM_TIMEOUT_MS = 10_000;
const ALLOWED_ORDER_STATUSES = new Set([
  'pending',
  'confirmed',
  'processing',
  'shipped',
  'delivered',
  'cancelled',
]);
const ALLOWED_FEATURED_TAGS = new Set(['none', 'bestseller', 'new', 'special', 'recommended']);
const ALLOWED_BANNER_KINDS = new Set(['hero', 'announcement']);
const ALLOWED_BANNER_TARGETS = new Set(['catalog', 'category', 'brand', 'product']);

export function sanitizeDocId(raw, fallbackPrefix = 'doc') {
  const cleaned = String(raw || '')
    .trim()
    .replace(/[^A-Za-z0-9_-]/g, '_')
    .slice(0, 120);
  if (cleaned) return cleaned;
  return `${fallbackPrefix}_${randomBytes(6).toString('hex')}`;
}

export function sanitizePublicImageUrl(raw) {
  if (typeof raw !== 'string') return '';
  const trimmed = raw.trim();
  if (!trimmed || trimmed.length > 600) return '';
  if (trimmed.startsWith('/uploads/')) {
    const filePart = trimmed.slice('/uploads/'.length);
    return /^[A-Za-z0-9_-]+\.(jpg|jpeg|png|webp)$/.test(filePart) ? trimmed : '';
  }
  try {
    const parsed = new URL(trimmed);
    if (parsed.protocol === 'https:' || parsed.protocol === 'http:') {
      return parsed.toString().slice(0, 600);
    }
    return '';
  } catch {
    return '';
  }
}

export function toFirestoreValue(value) {
  if (value === null || value === undefined) return { nullValue: null };
  if (typeof value === 'boolean') return { booleanValue: value };
  if (typeof value === 'number') {
    if (!Number.isFinite(value)) return { integerValue: '0' };
    if (Number.isInteger(value)) return { integerValue: String(value) };
    return { doubleValue: value };
  }
  if (typeof value === 'string') return { stringValue: value };
  if (value instanceof Date) return { timestampValue: value.toISOString() };
  if (Array.isArray(value)) {
    return { arrayValue: { values: value.map((item) => toFirestoreValue(item)) } };
  }
  if (typeof value === 'object') {
    const fields = {};
    for (const [k, v] of Object.entries(value)) {
      if (v !== undefined) fields[k] = toFirestoreValue(v);
    }
    return { mapValue: { fields } };
  }
  return { stringValue: String(value) };
}

export function fromFirestoreValue(val) {
  if (!val || typeof val !== 'object') return null;
  if ('nullValue' in val) return null;
  if ('booleanValue' in val) return Boolean(val.booleanValue);
  if ('integerValue' in val) return Number(val.integerValue);
  if ('doubleValue' in val) return Number(val.doubleValue);
  if ('stringValue' in val) return String(val.stringValue);
  if ('timestampValue' in val) return String(val.timestampValue);
  if ('arrayValue' in val) {
    const items = val.arrayValue?.values;
    return Array.isArray(items) ? items.map(fromFirestoreValue) : [];
  }
  if ('mapValue' in val) {
    const out = {};
    const fields = val.mapValue?.fields || {};
    for (const [k, v] of Object.entries(fields)) {
      out[k] = fromFirestoreValue(v);
    }
    return out;
  }
  return null;
}

export function fromFirestoreDoc(doc) {
  if (!doc || typeof doc !== 'object') return null;
  const name = String(doc.name || '');
  const id = name.split('/').pop() || '';
  const data = { id };
  const fields = doc.fields || {};
  for (const [k, v] of Object.entries(fields)) {
    data[k] = fromFirestoreValue(v);
  }
  return data;
}

export function toFirestoreFields(obj) {
  const fields = {};
  for (const [k, v] of Object.entries(obj)) {
    if (v !== undefined) fields[k] = toFirestoreValue(v);
  }
  return fields;
}

function parseServiceAccount(rawJson) {
  if (!rawJson) return null;
  try {
    const parsed = typeof rawJson === 'string' ? JSON.parse(rawJson) : rawJson;
    if (
      parsed &&
      typeof parsed.client_email === 'string' &&
      typeof parsed.private_key === 'string' &&
      parsed.private_key.includes('PRIVATE KEY')
    ) {
      return {
        clientEmail: parsed.client_email.trim(),
        privateKey: parsed.private_key.replace(/\\n/g, '\n'),
        projectId: String(parsed.project_id || '').trim(),
      };
    }
    return null;
  } catch {
    return null;
  }
}

export function computeAdminAnalytics(products = [], categories = [], orders = [], users = []) {
  const nonCancelled = orders.filter((o) => String(o.status || '').toLowerCase() !== 'cancelled');
  const totalRevenueUzs = nonCancelled.reduce((sum, o) => sum + (Number(o.totalUzs) || 0), 0);
  const averageOrderValueUzs = nonCancelled.length > 0 ? Math.round(totalRevenueUzs / nonCancelled.length) : 0;
  const activeOrdersCount = orders.filter((o) => {
    const st = String(o.status || '').toLowerCase();
    return st !== 'delivered' && st !== 'cancelled';
  }).length;
  const lowStockCount = products.filter((p) => (Number(p.stock) || 0) <= 10).length;

  const statusBreakdown = {};
  for (const st of ALLOWED_ORDER_STATUSES) {
    statusBreakdown[st] = 0;
  }
  for (const o of orders) {
    const st = String(o.status || 'pending').toLowerCase();
    statusBreakdown[st] = (statusBreakdown[st] || 0) + 1;
  }

  const productCategoryMap = new Map();
  for (const p of products) {
    productCategoryMap.set(p.id, p.categoryId || '');
  }
  const categoryNameMap = new Map();
  for (const c of categories) {
    categoryNameMap.set(c.id, { nameRu: c.nameRu || c.id, nameUz: c.nameUz || c.nameRu || c.id });
  }

  const revenueByCategory = new Map();
  for (const o of nonCancelled) {
    const items = Array.isArray(o.items) ? o.items : [];
    for (const item of items) {
      const catId = productCategoryMap.get(item.productId) || 'other';
      const lineTotal = (Number(item.unitPriceUzs) || 0) * (Number(item.quantity) || 0);
      revenueByCategory.set(catId, (revenueByCategory.get(catId) || 0) + lineTotal);
    }
  }
  const topCategories = Array.from(revenueByCategory.entries())
    .map(([categoryId, revenueUzs]) => ({
      categoryId,
      nameRu: categoryNameMap.get(categoryId)?.nameRu || categoryId,
      nameUz: categoryNameMap.get(categoryId)?.nameUz || categoryId,
      revenueUzs,
    }))
    .sort((a, b) => b.revenueUzs - a.revenueUzs)
    .slice(0, 6);

  return {
    totalRevenueUzs,
    averageOrderValueUzs,
    activeOrdersCount,
    totalOrdersCount: orders.length,
    customersCount: users.length,
    productsCount: products.length,
    lowStockCount,
    statusBreakdown,
    topCategories,
  };
}

export function createFirestoreAdminClient(options = {}) {
  const fetchImpl = options.fetchImpl || fetch;
  const nowFn = options.now || (() => Date.now());
  let cachedToken = null;
  let cachedTokenExpiresAt = 0;

  function resolveSettings() {
    const sa = parseServiceAccount(options.serviceAccountJson ?? process.env.FIREBASE_SERVICE_ACCOUNT_JSON);
    const projectId = String(
      options.firebaseProjectId ?? process.env.FIREBASE_PROJECT_ID ?? sa?.projectId ?? ''
    ).trim();
    const databaseId = String(
      options.firestoreDatabaseId ?? process.env.FIRESTORE_DATABASE_ID ?? '(default)'
    ).trim() || '(default)';
    return { sa, projectId, databaseId };
  }

  function isConfigured() {
    const { sa, projectId } = resolveSettings();
    return Boolean(sa && projectId);
  }

  async function getAccessToken() {
    const { sa } = resolveSettings();
    if (!sa) throw new Error('FIRESTORE_NOT_CONFIGURED');
    const now = nowFn();
    if (cachedToken && cachedTokenExpiresAt > now + 60_000) {
      return cachedToken;
    }

    const nowSec = Math.floor(now / 1000);
    const header = Buffer.from(JSON.stringify({ alg: 'RS256', typ: 'JWT' })).toString('base64url');
    const claims = Buffer.from(
      JSON.stringify({
        iss: sa.clientEmail,
        scope: FIRESTORE_SCOPE,
        aud: OAUTH_TOKEN_URL,
        iat: nowSec,
        exp: nowSec + 3600,
      })
    ).toString('base64url');

    const signer = createSign('RSA-SHA256');
    signer.update(`${header}.${claims}`);
    signer.end();
    const signature = signer.sign(sa.privateKey).toString('base64url');
    const assertion = `${header}.${claims}.${signature}`;

    const resp = await fetchImpl(OAUTH_TOKEN_URL, {
      method: 'POST',
      headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
      body: new URLSearchParams({
        grant_type: 'urn:ietf:params:oauth:grant-type:jwt-bearer',
        assertion,
      }).toString(),
      signal: AbortSignal.timeout(UPSTREAM_TIMEOUT_MS),
    });
    if (!resp.ok) {
      throw new Error('FIRESTORE_AUTH_FAILED');
    }
    const payload = await resp.json();
    if (!payload?.access_token) throw new Error('FIRESTORE_AUTH_FAILED');
    cachedToken = payload.access_token;
    cachedTokenExpiresAt = now + (Number(payload.expires_in) || 3600) * 1000;
    return cachedToken;
  }

  function docsBaseUrl() {
    const { projectId, databaseId } = resolveSettings();
    if (!projectId) throw new Error('FIRESTORE_NOT_CONFIGURED');
    return `https://firestore.googleapis.com/v1/projects/${encodeURIComponent(projectId)}/databases/${encodeURIComponent(databaseId)}/documents`;
  }

  async function firestoreRequest(method, relativePath, body = undefined, queryParams = null) {
    const token = await getAccessToken();
    const url = new URL(`${docsBaseUrl()}${relativePath}`);
    if (queryParams) {
      for (const [k, v] of Object.entries(queryParams)) {
        if (Array.isArray(v)) {
          v.forEach((item) => url.searchParams.append(k, String(item)));
        } else if (v !== undefined && v !== null) {
          url.searchParams.set(k, String(v));
        }
      }
    }
    const resp = await fetchImpl(url.toString(), {
      method,
      headers: {
        Authorization: `Bearer ${token}`,
        ...(body !== undefined ? { 'Content-Type': 'application/json' } : {}),
      },
      body: body !== undefined ? JSON.stringify(body) : undefined,
      signal: AbortSignal.timeout(UPSTREAM_TIMEOUT_MS),
    });
    if (resp.status === 404 && method === 'GET') return null;
    if (!resp.ok) {
      const errText = await resp.text().catch(() => '');
      const err = new Error(`FIRESTORE_HTTP_${resp.status}`);
      err.status = resp.status;
      err.detail = errText.slice(0, 300);
      throw err;
    }
    if (method === 'DELETE') return { ok: true };
    return resp.json();
  }

  async function listCollection(collectionPath, pageSize = 200) {
    const out = [];
    let pageToken = null;
    let guard = 0;
    while (guard < 5) {
      guard += 1;
      const params = { pageSize: String(Math.min(pageSize, 300)) };
      if (pageToken) params.pageToken = pageToken;
      const data = await firestoreRequest('GET', `/${collectionPath}`, undefined, params);
      const docs = Array.isArray(data?.documents) ? data.documents : [];
      for (const d of docs) {
        const parsed = fromFirestoreDoc(d);
        if (parsed) out.push(parsed);
      }
      pageToken = data?.nextPageToken || null;
      if (!pageToken) break;
    }
    return out;
  }

  async function patchDocument(relativePath, data) {
    const fieldPaths = Object.keys(data);
    return firestoreRequest(
      'PATCH',
      relativePath,
      { fields: toFirestoreFields(data) },
      { 'updateMask.fieldPaths': fieldPaths }
    );
  }

  async function getPublicCatalog() {
    const [categories, brands, products, homeBanners] = await Promise.all([
      listCollection('categories', 100),
      listCollection('brands', 100),
      listCollection('products', 200),
      listCollection('home_banners', 50),
    ]);
    return {
      categories: categories
        .filter((c) => c.active !== false)
        .sort((a, b) => (Number(a.sortOrder) || 0) - (Number(b.sortOrder) || 0)),
      brands: brands
        .filter((b) => b.active !== false)
        .sort((a, b) => (Number(a.sortOrder) || 0) - (Number(b.sortOrder) || 0)),
      products: products
        .filter((p) => p.active !== false)
        .sort((a, b) => (Number(b.popularity) || 0) - (Number(a.popularity) || 0)),
      homeBanners: homeBanners
        .filter((b) => b.active !== false)
        .sort((a, b) => (Number(a.sortOrder) || 0) - (Number(b.sortOrder) || 0)),
    };
  }

  async function getDashboardSnapshot() {
    const [products, categories, brands, homeBanners, orders, users, admins] = await Promise.all([
      listCollection('products', 300),
      listCollection('categories', 100),
      listCollection('brands', 100),
      listCollection('home_banners', 50),
      listCollection('orders', 200),
      listCollection('users', 200),
      listCollection('admins', 100),
    ]);
    const adminIds = new Set(admins.map((a) => a.id));
    const enrichedUsers = users.map((u) => ({
      ...u,
      isAdminRegistry: adminIds.has(u.id),
    }));
    const sortedProducts = products.sort((a, b) => (Number(b.popularity) || 0) - (Number(a.popularity) || 0));
    const sortedCategories = categories.sort((a, b) => (Number(a.sortOrder) || 0) - (Number(b.sortOrder) || 0));
    const sortedBrands = brands.sort((a, b) => (Number(a.sortOrder) || 0) - (Number(b.sortOrder) || 0));
    const sortedBanners = homeBanners.sort((a, b) => (Number(a.sortOrder) || 0) - (Number(b.sortOrder) || 0));
    const sortedOrders = orders.sort((a, b) => String(b.createdAt || '').localeCompare(String(a.createdAt || '')));

    return {
      products: sortedProducts,
      categories: sortedCategories,
      brands: sortedBrands,
      homeBanners: sortedBanners,
      orders: sortedOrders,
      customers: enrichedUsers,
      analytics: computeAdminAnalytics(sortedProducts, sortedCategories, sortedOrders, enrichedUsers),
    };
  }

  async function upsertProduct(input, existingId = '') {
    const isNew = !existingId;
    const safeId = isNew
      ? `prod_${randomBytes(7).toString('hex')}`
      : sanitizeDocId(existingId, 'prod');
    const nameRu = String(input.nameRu || '').trim().slice(0, 160);
    const priceUzs = Math.max(1, Math.round(Number(input.priceUzs) || 0));
    if (!nameRu || priceUzs <= 0) {
      throw Object.assign(new Error('INVALID_PRODUCT'), { status: 400 });
    }
    const origPrice = Math.max(0, Math.round(Number(input.originalPriceUzs) || 0));
    const featuredTag = ALLOWED_FEATURED_TAGS.has(String(input.featuredTag || 'none'))
      ? String(input.featuredTag)
      : 'none';
    const specs = Array.isArray(input.specs)
      ? input.specs.map((s) => String(s || '').trim()).filter(Boolean).slice(0, 20)
      : [];
    const safeImageUrl = sanitizePublicImageUrl(input.imageUrl || '');
    const now = new Date(nowFn());

    const payload = {
      nameRu,
      nameUz: String(input.nameUz || '').trim().slice(0, 160) || nameRu,
      brand: String(input.brand || '').trim().slice(0, 80) || 'SEALUXE',
      categoryId: sanitizeDocId(input.categoryId || 'cat_skincare', 'cat'),
      descriptionRu: String(input.descriptionRu || '').trim().slice(0, 2000),
      descriptionUz: String(input.descriptionUz || '').trim().slice(0, 2000),
      priceUzs,
      originalPriceUzs: origPrice > priceUzs ? origPrice : 0,
      stock: Math.max(0, Math.round(Number(input.stock) || 0)),
      popularity: Math.min(100_000, Math.max(0, Math.round(Number(input.popularity) || 80))),
      imageKey: String(input.imageKey || 'img_hero_botanical').trim().slice(0, 120) || 'img_hero_botanical',
      imageUrl: safeImageUrl || null,
      specs,
      featuredTag,
      active: input.active !== false,
      updatedAt: now,
    };
    if (isNew) payload.createdAt = now;
    await patchDocument(`/products/${encodeURIComponent(safeId)}`, payload);
    return { id: safeId, ...payload };
  }

  async function deleteProduct(productId) {
    const safeId = sanitizeDocId(productId, 'prod');
    await firestoreRequest('DELETE', `/products/${encodeURIComponent(safeId)}`);
    return { ok: true, id: safeId };
  }

  async function upsertCategory(input, existingId = '') {
    const isNew = !existingId;
    const safeId = isNew
      ? `cat_${randomBytes(6).toString('hex')}`
      : sanitizeDocId(existingId, 'cat');
    const nameRu = String(input.nameRu || '').trim().slice(0, 100);
    if (!nameRu) throw Object.assign(new Error('INVALID_CATEGORY'), { status: 400 });
    const now = new Date(nowFn());
    const payload = {
      nameRu,
      nameUz: String(input.nameUz || '').trim().slice(0, 100) || nameRu,
      subtitleRu: String(input.subtitleRu || '').trim().slice(0, 160),
      subtitleUz: String(input.subtitleUz || '').trim().slice(0, 160),
      imageKey: String(input.imageKey || 'img_cat_cosmetics').trim().slice(0, 120) || 'img_cat_cosmetics',
      sortOrder: Math.min(1000, Math.max(0, Math.round(Number(input.sortOrder) || 0))),
      active: input.active !== false,
      updatedAt: now,
    };
    if (isNew) payload.createdAt = now;
    await patchDocument(`/categories/${encodeURIComponent(safeId)}`, payload);
    return { id: safeId, ...payload };
  }

  async function upsertBrand(input, existingId = '') {
    const isNew = !existingId;
    const safeId = isNew
      ? `brand_${randomBytes(6).toString('hex')}`
      : sanitizeDocId(existingId, 'brand');
    const name = String(input.name || '').trim().slice(0, 80);
    if (!name) throw Object.assign(new Error('INVALID_BRAND'), { status: 400 });
    const now = new Date(nowFn());
    const payload = {
      name,
      taglineRu: String(input.taglineRu || '').trim().slice(0, 160),
      taglineUz: String(input.taglineUz || '').trim().slice(0, 160),
      sortOrder: Math.min(1000, Math.max(0, Math.round(Number(input.sortOrder) || 0))),
      active: input.active !== false,
      updatedAt: now,
    };
    if (isNew) payload.createdAt = now;
    await patchDocument(`/brands/${encodeURIComponent(safeId)}`, payload);
    return { id: safeId, ...payload };
  }

  async function upsertHomeBanner(input, existingId = '') {
    const isNew = !existingId;
    const safeId = isNew
      ? `banner_${randomBytes(6).toString('hex')}`
      : sanitizeDocId(existingId, 'banner');
    const titleRu = String(input.titleRu || '').trim().slice(0, 120) || 'Баннер';
    const kind = ALLOWED_BANNER_KINDS.has(String(input.kind || 'hero')) ? String(input.kind) : 'hero';
    const targetType = ALLOWED_BANNER_TARGETS.has(String(input.targetType || 'catalog'))
      ? String(input.targetType)
      : 'catalog';
    const safeImageUrl = sanitizePublicImageUrl(input.imageUrl || '');
    const now = new Date(nowFn());
    const payload = {
      kind,
      titleRu,
      titleUz: String(input.titleUz || '').trim().slice(0, 120) || titleRu,
      subtitleRu: String(input.subtitleRu || '').trim().slice(0, 300),
      subtitleUz: String(input.subtitleUz || '').trim().slice(0, 300),
      ctaLabelRu: String(input.ctaLabelRu || '').trim().slice(0, 60),
      ctaLabelUz: String(input.ctaLabelUz || '').trim().slice(0, 60),
      imageKey: String(input.imageKey || 'img_hero_botanical').trim().slice(0, 120) || 'img_hero_botanical',
      imageUrl: safeImageUrl || null,
      targetType,
      targetValue: String(input.targetValue || '').trim().slice(0, 128),
      sortOrder: Math.min(1000, Math.max(0, Math.round(Number(input.sortOrder) || 0))),
      active: input.active !== false,
      updatedAt: now,
    };
    if (isNew) payload.createdAt = now;
    await patchDocument(`/home_banners/${encodeURIComponent(safeId)}`, payload);
    return { id: safeId, ...payload };
  }

  async function deleteHomeBanner(bannerId) {
    const safeId = sanitizeDocId(bannerId, 'banner');
    await firestoreRequest('DELETE', `/home_banners/${encodeURIComponent(safeId)}`);
    return { ok: true, id: safeId };
  }

  async function updateOrderStatus(orderId, status) {
    const safeId = sanitizeDocId(orderId, 'order');
    const cleanStatus = String(status || '').trim().toLowerCase();
    if (!ALLOWED_ORDER_STATUSES.has(cleanStatus)) {
      throw Object.assign(new Error('INVALID_STATUS'), { status: 400 });
    }
    const existing = await firestoreRequest('GET', `/orders/${encodeURIComponent(safeId)}`);
    if (!existing) throw Object.assign(new Error('ORDER_NOT_FOUND'), { status: 404 });
    const order = fromFirestoreDoc(existing);
    const now = new Date(nowFn());

    await patchDocument(`/orders/${encodeURIComponent(safeId)}`, {
      status: cleanStatus,
      updatedAt: now,
    });

    if (order?.userId) {
      const notifId = `notif_${randomBytes(6).toString('hex')}`;
      const statusRuMap = {
        pending: 'Ожидает',
        confirmed: 'Подтверждён',
        processing: 'В сборке',
        shipped: 'В пути',
        delivered: 'Доставлен',
        cancelled: 'Отменён',
      };
      const statusUzMap = {
        pending: 'Kutilmoqda',
        confirmed: 'Tasdiqlangan',
        processing: "Yig'ilmoqda",
        shipped: "Yo'lda",
        delivered: 'Yetkazildi',
        cancelled: 'Bekor qilindi',
      };
      await patchDocument(
        `/users/${encodeURIComponent(sanitizeDocId(order.userId, 'u'))}/notifications/${encodeURIComponent(notifId)}`,
        {
          titleRu: `Заказ ${order.orderNumber || safeId}: ${statusRuMap[cleanStatus]}`,
          titleUz: `Buyurtma ${order.orderNumber || safeId}: ${statusUzMap[cleanStatus]}`,
          bodyRu: `Статус вашего заказа обновлён администратором TAVEN.`,
          bodyUz: `Buyurtmangiz holati TAVEN administratori tomonidan yangilandi.`,
          type: 'order_status',
          orderId: safeId,
          read: false,
          createdAt: now,
        }
      ).catch(() => {});
    }

    return { ok: true, id: safeId, status: cleanStatus };
  }

  async function setAdminRole(targetUid, makeAdmin) {
    const safeUid = sanitizeDocId(targetUid, 'user');
    const existing = await firestoreRequest('GET', `/users/${encodeURIComponent(safeUid)}`);
    if (!existing) throw Object.assign(new Error('USER_NOT_FOUND'), { status: 404 });
    const userDoc = fromFirestoreDoc(existing);
    if (String(userDoc?.role || '').toLowerCase() === 'super_admin') {
      throw Object.assign(new Error('SUPER_ADMIN_PROTECTED'), { status: 403 });
    }
    const now = new Date(nowFn());
    await patchDocument(`/users/${encodeURIComponent(safeUid)}`, {
      role: makeAdmin ? 'admin' : 'customer',
      updatedAt: now,
    });
    if (makeAdmin) {
      await patchDocument(`/admins/${encodeURIComponent(safeUid)}`, {
        userId: safeUid,
        email: String(userDoc?.email || ''),
        grantedAt: now,
      });
    } else {
      await firestoreRequest('DELETE', `/admins/${encodeURIComponent(safeUid)}`).catch(() => {});
    }
    return { ok: true, userId: safeUid, role: makeAdmin ? 'admin' : 'customer' };
  }

  return {
    isConfigured,
    getPublicCatalog,
    getDashboardSnapshot,
    upsertProduct,
    deleteProduct,
    upsertCategory,
    upsertBrand,
    upsertHomeBanner,
    deleteHomeBanner,
    updateOrderStatus,
    setAdminRole,
  };
}
