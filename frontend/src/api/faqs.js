import { apiRequest } from './client';
import {
  previewCreateFaq,
  previewDeleteFaq,
  previewListFaqs,
  previewUpdateFaq,
} from './faqsPreview';

export const IS_UI_PREVIEW = import.meta.env.DEV && import.meta.env.VITE_UI_PREVIEW === 'true';

export async function listFaqs({ query = '', page = 0, size = 10 } = {}) {
  if (IS_UI_PREVIEW) {
    return previewListFaqs(query, page, size);
  }

  const searchParams = new URLSearchParams();
  if (query.trim()) searchParams.set('q', query.trim());
  searchParams.set('page', String(page));
  searchParams.set('size', String(size));

  return apiRequest(`/api/faqs?${searchParams.toString()}`);
}

export async function createFaq(input) {
  if (IS_UI_PREVIEW) {
    return previewCreateFaq(input);
  }
  return apiRequest('/api/faqs', { method: 'POST', body: input });
}

export async function updateFaq(id, input) {
  if (IS_UI_PREVIEW) {
    return previewUpdateFaq(id, input);
  }
  return apiRequest(`/api/faqs/${id}`, { method: 'PUT', body: input });
}

export async function deleteFaq(id) {
  if (IS_UI_PREVIEW) {
    return previewDeleteFaq(id);
  }
  return apiRequest(`/api/faqs/${id}`, { method: 'DELETE' });
}
