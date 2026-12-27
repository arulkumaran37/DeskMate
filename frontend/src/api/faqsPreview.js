const INITIAL_FAQS = [
  {
    id: 1,
    question: 'Do you offer a free trial?',
    answer: 'Yes. Every new account starts with a 14-day free trial and no credit card is required.',
    createdAt: '2026-11-12T09:15:00Z',
    updatedAt: '2026-12-26T14:22:00Z',
  },
  {
    id: 2,
    question: 'How long does shipping take?',
    answer:
      'Standard shipping takes 3 to 5 business days within the continental US. Express 2-day delivery and overnight shipping are available at checkout for orders placed before 2:00 PM EST. International orders typically arrive within 7 to 14 business days depending on customs clearance in your destination country.',
    createdAt: '2026-11-15T11:00:00Z',
    updatedAt: '2026-12-24T10:05:00Z',
  },
  {
    id: 3,
    question: 'What is your return and refund policy?',
    answer:
      'Unused items in their original packaging can be returned within 30 days of delivery for a full refund. To start a return, visit your order history page and select Request Return to generate a prepaid shipping label. Refunds are processed back to your original payment method within 5 to 7 business days after we receive the package.',
    createdAt: '2026-11-18T16:40:00Z',
    updatedAt: '2026-12-20T08:30:00Z',
  },
  {
    id: 4,
    question: 'Which payment methods do you accept?',
    answer: 'We accept Visa, Mastercard, American Express, PayPal, and Apple Pay.',
    createdAt: '2026-11-22T13:10:00Z',
    updatedAt: '2026-12-18T15:48:00Z',
  },
  {
    id: 5,
    question: 'Can I change or cancel my order after placing it?',
    answer:
      'Orders can be changed or cancelled within 1 hour of purchase before they enter fulfillment. Open the confirmation email or sign in to your account to update the shipping address or cancel the order. Once a tracking number has been assigned, the order can no longer be modified, though you may return it after delivery.',
    createdAt: '2026-12-01T07:55:00Z',
    updatedAt: '2026-12-15T12:12:00Z',
  },
  {
    id: 6,
    question: 'How do I reset my password?',
    answer:
      'Select Forgot password on the sign-in page and enter your email address. We will send a reset link within a few minutes.',
    createdAt: '2026-12-05T10:20:00Z',
    updatedAt: '2026-12-11T17:03:00Z',
  },
  {
    id: 7,
    question: 'How can I contact customer support?',
    answer:
      'You can reach our support team by email at support@example.com or by phone Monday through Friday, 9:00 AM to 6:00 PM EST. For faster help with an existing purchase, please include your order number in the subject line. Most messages receive a reply within one business day.',
    createdAt: '2026-12-08T14:00:00Z',
    updatedAt: '2026-12-09T09:40:00Z',
  },
];

let store = INITIAL_FAQS.map((item) => ({ ...item }));
let nextId = INITIAL_FAQS.length + 1;
let simulation = 'normal';

export function setPreviewSimulation(mode) {
  simulation = mode;
}

export function getPreviewSimulation() {
  return simulation;
}

function delay(ms) {
  return new Promise((resolve) => window.setTimeout(resolve, ms));
}

export async function previewListFaqs(query, page, size) {
  if (simulation === 'loading') {
    await delay(60_000);
  }
  await delay(140);

  if (simulation === 'error') {
    throw new Error('Could not load FAQs from the server. Check your connection and retry.');
  }

  if (simulation === 'empty') {
    return {
      content: [],
      page: 0,
      size,
      totalElements: 0,
      totalPages: 0,
    };
  }

  const trimmed = query.trim().toLowerCase();
  const filtered = store
    .filter((faq) => {
      if (!trimmed) return true;
      return (
        faq.question.toLowerCase().includes(trimmed) ||
        faq.answer.toLowerCase().includes(trimmed)
      );
    })
    .sort((a, b) => b.updatedAt.localeCompare(a.updatedAt));

  const totalElements = filtered.length;
  const totalPages = totalElements === 0 ? 0 : Math.ceil(totalElements / size);
  const safePage = totalPages === 0 ? 0 : Math.min(page, totalPages - 1);
  const start = safePage * size;

  return {
    content: filtered.slice(start, start + size),
    page: safePage,
    size,
    totalElements,
    totalPages,
  };
}

export async function previewCreateFaq(input) {
  await delay(180);
  const now = new Date().toISOString();
  const created = {
    id: nextId++,
    question: input.question.trim(),
    answer: input.answer.trim(),
    createdAt: now,
    updatedAt: now,
  };
  store = [created, ...store];
  return created;
}

export async function previewUpdateFaq(id, input) {
  await delay(180);
  const index = store.findIndex((item) => item.id === id);
  if (index === -1) {
    throw new Error('FAQ not found.');
  }
  const updated = {
    ...store[index],
    question: input.question.trim(),
    answer: input.answer.trim(),
    updatedAt: new Date().toISOString(),
  };
  store = store.map((item) => (item.id === id ? updated : item));
  return updated;
}

export async function previewDeleteFaq(id) {
  await delay(180);
  store = store.filter((item) => item.id !== id);
}
