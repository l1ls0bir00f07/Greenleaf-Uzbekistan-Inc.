import { randomBytes, timingSafeEqual } from 'node:crypto';

const SESSION_TTL_MS = 5 * 60 * 1000;
const MAX_SESSIONS = 10_000;
const USED_SESSION_GRACE_MS = 10_000;

const messages = {
  ru: {
    contactButton: 'Поделиться моим номером',
    requestContact: 'Для подтверждения нажмите кнопку и отправьте свой номер телефона.',
    invalidContact: 'Нужно отправить свой номер телефона кнопкой ниже. Чужой контакт не принимается.',
    invalidPhone: 'Нужен номер телефона Узбекистана в формате +998XXXXXXXXX.',
    verified: 'Номер подтверждён. Теперь можно вернуться в GREENLEAF UZ.',
    expired: 'Сессия истекла или не найдена. Вернитесь в приложение и нажмите кнопку подтверждения ещё раз.',
  },
  uz: {
    contactButton: 'Telefon raqamimni ulashish',
    requestContact: 'Tasdiqlash uchun quyidagi tugmani bosing va telefon raqamingizni yuboring.',
    invalidContact: 'Quyidagi tugma orqali o‘z raqamingizni yuboring. Boshqa odamning raqami qabul qilinmaydi.',
    invalidPhone: '+998XXXXXXXXX formatidagi O‘zbekiston telefon raqami kerak.',
    verified: 'Raqam tasdiqlandi. Endi GREENLEAF UZ ilovasiga qaytishingiz mumkin.',
    expired: 'Sessiya tugadi yoki topilmadi. Ilovaga qaytib, tasdiqlash tugmasini yana bosing.',
  },
};

function normalizeUzPhone(value) {
  if (typeof value !== 'string') return null;
  const compact = value.trim().replace(/[\s()-]/g, '');
  const normalized = /^\+?998\d{9}$/.test(compact)
    ? `+${compact.replace(/^\+/, '')}`
    : /^\d{9}$/.test(compact)
      ? `+998${compact}`
      : '';
  return /^\+998\d{9}$/.test(normalized) ? normalized : null;
}

function isSafeEqual(left, right) {
  if (typeof left !== 'string' || typeof right !== 'string') return false;
  const leftBytes = Buffer.from(left);
  const rightBytes = Buffer.from(right);
  return leftBytes.length === rightBytes.length && timingSafeEqual(leftBytes, rightBytes);
}

export function createTelegramVerifyService({
  botToken = '',
  botUsername = '',
  webhookSecret = '',
  fetchImpl = fetch,
  sessions = new Map(),
  now = Date.now,
} = {}) {
  function pruneSessions() {
    const time = now();
    for (const [token, session] of sessions) {
      if (session.expiresAt <= time ||
        (session.consumedAt !== null && session.consumedAt + USED_SESSION_GRACE_MS <= time)) {
        sessions.delete(token);
      }
    }
    while (sessions.size >= MAX_SESSIONS) {
      const oldest = sessions.keys().next().value;
      if (oldest === undefined) break;
      sessions.delete(oldest);
    }
  }

  async function sendMessage(chatId, text, replyMarkup) {
    if (!botToken) throw new Error('Telegram bot is not configured');
    const response = await fetchImpl(`https://api.telegram.org/bot${botToken}/sendMessage`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        chat_id: chatId,
        text,
        ...(replyMarkup ? { reply_markup: replyMarkup } : {}),
      }),
      signal: AbortSignal.timeout(5_000),
    });
    if (!response?.ok) throw new Error('Telegram message could not be delivered');
  }

  return {
    isWebhookSecretValid(candidate) {
      return Boolean(webhookSecret) && isSafeEqual(candidate, webhookSecret);
    },

    start(uid, lang) {
      if (!botToken || !botUsername) return { error: 'unavailable' };
      if (lang !== 'ru' && lang !== 'uz') return { error: 'invalid_language' };
      pruneSessions();
      const sessionToken = randomBytes(24).toString('base64url');
      const session = {
        uid,
        lang,
        expiresAt: now() + SESSION_TTL_MS,
        telegramUserId: null,
        chatId: null,
        verified: false,
        phoneE164: null,
        verifiedAt: null,
        consumedAt: null,
      };
      sessions.set(sessionToken, session);
      return {
        sessionId: sessionToken,
        botUrl: `https://t.me/${botUsername}?start=${sessionToken}`,
        expiresInSec: 300,
      };
    },

    async handleUpdate(update) {
      const message = update?.message;
      if (!message || typeof message !== 'object' || message.chat?.id === undefined) {
        return { status: 'ignored' };
      }

      const chatId = message.chat.id;
      const senderId = message.from?.id;
      const language = message.from?.language_code?.toLowerCase().startsWith('uz') ? 'uz' : 'ru';
      const text = typeof message.text === 'string' ? message.text : '';
      const startMatch = text.match(/^\/start(?:@\w+)?(?:\s+(\S+))?\s*$/);

      if (startMatch) {
        pruneSessions();
        const token = startMatch[1];
        const session = token && /^[A-Za-z0-9_-]{32}$/.test(token) ? sessions.get(token) : null;
        if (!session || session.expiresAt <= now()) {
          const lang = session?.lang || language;
          await sendMessage(chatId, messages[lang].expired);
          return { status: 'expired' };
        }
        if (session.telegramUserId !== null &&
          (String(session.telegramUserId) !== String(senderId) ||
            String(session.chatId) !== String(chatId))) {
          await sendMessage(chatId, messages[session.lang].expired);
          return { status: 'rejected' };
        }
        session.telegramUserId = senderId;
        session.chatId = chatId;
        const lang = session.lang;
        await sendMessage(chatId, messages[lang].requestContact, {
          keyboard: [[{ text: messages[lang].contactButton, request_contact: true }]],
          one_time_keyboard: true,
          resize_keyboard: true,
        });
        return { status: 'contact_requested' };
      }

      const contact = message.contact;
      if (!contact) return { status: 'ignored' };
      pruneSessions();
      let session = null;
      for (const candidate of [...sessions.values()].reverse()) {
        if (candidate.telegramUserId !== null &&
          String(candidate.telegramUserId) === String(senderId) &&
          String(candidate.chatId) === String(chatId) &&
          candidate.consumedAt === null) {
          session = candidate;
          break;
        }
      }

      if (!session) {
        await sendMessage(chatId, messages[language].expired);
        return { status: 'expired' };
      }

      if (contact.user_id !== senderId) {
        await sendMessage(chatId, messages[session.lang].invalidContact, {
          keyboard: [[{ text: messages[session.lang].contactButton, request_contact: true }]],
          one_time_keyboard: true,
          resize_keyboard: true,
        });
        return { status: 'rejected' };
      }

      const phoneE164 = normalizeUzPhone(contact.phone_number);
      if (!phoneE164) {
        await sendMessage(chatId, messages[session.lang].invalidPhone, {
          keyboard: [[{ text: messages[session.lang].contactButton, request_contact: true }]],
          one_time_keyboard: true,
          resize_keyboard: true,
        });
        return { status: 'rejected' };
      }

      if (!session.verified) {
        session.verified = true;
        session.phoneE164 = phoneE164;
        session.verifiedAt = now();
      }
      await sendMessage(chatId, messages[session.lang].verified, { remove_keyboard: true });
      return { status: 'verified' };
    },

    getStatus(uid, token) {
      pruneSessions();
      const session = sessions.get(token);
      if (!session) return { status: 'expired', phoneE164: null };
      if (session.uid !== uid) return { error: 'forbidden' };
      if (session.expiresAt <= now() || session.consumedAt !== null) {
        return { status: 'expired', phoneE164: null };
      }
      if (!session.verified) return { status: 'pending', phoneE164: null };
      session.consumedAt = now();
      return { status: 'verified', phoneE164: session.phoneE164 };
    },

    get webhookConfigured() {
      return Boolean(botToken && webhookSecret);
    },
  };
}
