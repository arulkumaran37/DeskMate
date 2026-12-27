import { useCallback, useEffect, useId, useRef, useState } from 'react';
import {
  ChevronDown,
  ChevronLeft,
  ChevronRight,
  ChevronUp,
  Pencil,
  Plus,
  Search,
  Trash2,
  X,
} from 'lucide-react';
import { createFaq, deleteFaq, listFaqs, updateFaq } from '../api/faqs';
import { FaqFormModal } from '../components/FaqFormModal';
import { Button } from '../components/ui/Button';
import { ConfirmDialog } from '../components/ui/ConfirmDialog';

const PAGE_SIZE = 10;

function formatDate(iso) {
  const date = new Date(iso);
  if (Number.isNaN(date.getTime())) return '—';
  return new Intl.DateTimeFormat('en-US', {
    month: 'short',
    day: 'numeric',
    year: 'numeric',
  }).format(date);
}

function useIsTruncated(ref, text, isExpanded) {
  const [isTruncated, setIsTruncated] = useState(false);

  useEffect(() => {
    const el = ref.current;
    if (!el || isExpanded) return;

    const measure = () => {
      setIsTruncated(el.scrollHeight > el.clientHeight + 1);
    };

    measure();

    if (typeof ResizeObserver === 'undefined') {
      window.addEventListener('resize', measure);
      return () => window.removeEventListener('resize', measure);
    }

    const observer = new ResizeObserver(measure);
    observer.observe(el);
    return () => observer.disconnect();
  }, [ref, text, isExpanded]);

  return isTruncated;
}

function DesktopFaqRow({ faq, isAdmin, isExpanded, onToggle, onEdit, onDelete }) {
  const answerRef = useRef(null);
  const isTruncated = useIsTruncated(answerRef, faq.answer, isExpanded);
  const canToggle = isTruncated || isExpanded;

  return (
    <tr className="align-top transition-colors hover:bg-surface-subtle/60">
      <td className="px-3 py-2.5 text-[13px] font-medium text-ink">
        {canToggle ? (
          <button
            type="button"
            onClick={onToggle}
            aria-expanded={isExpanded}
            className="flex w-full items-start gap-1.5 rounded-[3px] text-left text-ink hover:text-accent"
          >
            {isExpanded ? (
              <ChevronUp
                className="mt-0.5 h-3.5 w-3.5 shrink-0 text-ink-muted"
                aria-hidden="true"
              />
            ) : (
              <ChevronDown
                className="mt-0.5 h-3.5 w-3.5 shrink-0 text-ink-muted"
                aria-hidden="true"
              />
            )}
            <span className={isExpanded ? '' : 'line-clamp-2'}>{faq.question}</span>
          </button>
        ) : (
          <span className="block line-clamp-2">{faq.question}</span>
        )}
      </td>
      <td className="px-3 py-2.5 text-[13px] leading-snug text-ink-secondary">
        <p ref={answerRef} className={isExpanded ? 'whitespace-pre-wrap' : 'line-clamp-2'}>
          {faq.answer}
        </p>
      </td>
      <td className="whitespace-nowrap px-3 py-2.5 tabular-nums text-[12px] text-ink-muted">
        {formatDate(faq.updatedAt)}
      </td>
      {isAdmin && (
        <td className="px-3 py-2 text-right">
          <div className="inline-flex items-center justify-end gap-1">
            <button
              type="button"
              onClick={onEdit}
              aria-label={`Edit FAQ: ${faq.question}`}
              className="inline-flex h-7 items-center gap-1 rounded-[4px] border border-transparent px-2 text-[12px] font-medium text-ink-secondary hover:border-border-strong hover:bg-surface hover:text-ink"
            >
              <Pencil className="h-3.5 w-3.5" aria-hidden="true" />
              <span>Edit</span>
            </button>
            <button
              type="button"
              onClick={onDelete}
              aria-label={`Delete FAQ: ${faq.question}`}
              className="inline-flex h-7 items-center gap-1 rounded-[4px] border border-transparent px-2 text-[12px] font-medium text-ink-secondary transition-colors hover:border-danger-border hover:bg-danger-subtle hover:text-danger focus:border-danger-border focus:bg-danger-subtle focus:text-danger"
            >
              <Trash2 className="h-3.5 w-3.5" aria-hidden="true" />
              <span>Delete</span>
            </button>
          </div>
        </td>
      )}
    </tr>
  );
}

function MobileFaqItem({ faq, isAdmin, isExpanded, onToggle, onEdit, onDelete }) {
  const answerRef = useRef(null);
  const isTruncated = useIsTruncated(answerRef, faq.answer, isExpanded);
  const canToggle = isTruncated || isExpanded;

  return (
    <li className="px-3.5 py-3">
      {canToggle ? (
        <button
          type="button"
          onClick={onToggle}
          aria-expanded={isExpanded}
          className="flex w-full items-start justify-between gap-2 text-left"
        >
          <span className="text-[13px] font-medium leading-snug text-ink">{faq.question}</span>
          {isExpanded ? (
            <ChevronUp className="mt-0.5 h-4 w-4 shrink-0 text-ink-muted" aria-hidden="true" />
          ) : (
            <ChevronDown className="mt-0.5 h-4 w-4 shrink-0 text-ink-muted" aria-hidden="true" />
          )}
        </button>
      ) : (
        <div className="text-[13px] font-medium leading-snug text-ink">{faq.question}</div>
      )}
      <p
        ref={answerRef}
        className={`mt-1 text-[13px] leading-snug text-ink-secondary ${
          isExpanded ? 'whitespace-pre-wrap' : 'line-clamp-2'
        }`}
      >
        {faq.answer}
      </p>
      <div className="mt-2 flex items-center justify-between gap-2">
        <span className="tabular-nums text-[12px] text-ink-muted">
          Updated {formatDate(faq.updatedAt)}
        </span>
        {isAdmin && (
          <div className="flex items-center gap-1">
            <button
              type="button"
              onClick={onEdit}
              aria-label={`Edit FAQ: ${faq.question}`}
              className="inline-flex h-7 items-center gap-1 rounded-[4px] border border-border-strong bg-surface px-2 text-[12px] font-medium text-ink"
            >
              <Pencil className="h-3 w-3" aria-hidden="true" />
              <span>Edit</span>
            </button>
            <button
              type="button"
              onClick={onDelete}
              aria-label={`Delete FAQ: ${faq.question}`}
              className="inline-flex h-7 items-center gap-1 rounded-[4px] border border-border-strong bg-surface px-2 text-[12px] font-medium text-ink-secondary transition-colors hover:border-danger-border hover:bg-danger-subtle hover:text-danger focus:border-danger-border focus:bg-danger-subtle focus:text-danger"
            >
              <Trash2 className="h-3 w-3" aria-hidden="true" />
              <span>Delete</span>
            </button>
          </div>
        )}
      </div>
    </li>
  );
}

export function FaqsPage({ role, refreshToken = 0 }) {
  const isAdmin = role === 'ADMIN';
  const searchInputId = useId();

  const [searchInput, setSearchInput] = useState('');
  const [activeQuery, setActiveQuery] = useState('');
  const [page, setPage] = useState(0);

  const [items, setItems] = useState([]);
  const [totalElements, setTotalElements] = useState(0);
  const [totalPages, setTotalPages] = useState(0);

  const [status, setStatus] = useState('loading');
  const [loadError, setLoadError] = useState(null);
  const [expandedId, setExpandedId] = useState(null);

  const [feedback, setFeedback] = useState(null);
  const [formState, setFormState] = useState({
    open: false,
    mode: 'create',
    faq: null,
  });

  const [deleteTarget, setDeleteTarget] = useState(null);
  const [isDeleting, setIsDeleting] = useState(false);
  const [deleteError, setDeleteError] = useState(null);

  // Debounce search input
  useEffect(() => {
    const timer = window.setTimeout(() => {
      const normalized = searchInput.trim();
      setActiveQuery((prev) => {
        if (prev !== normalized) {
          setPage(0);
        }
        return normalized;
      });
    }, 250);
    return () => window.clearTimeout(timer);
  }, [searchInput]);

  const fetchFaqs = useCallback(async () => {
    setStatus('loading');
    setLoadError(null);

    try {
      const result = await listFaqs({
        query: activeQuery,
        page,
        size: PAGE_SIZE,
      });
      setItems(result.content);
      setTotalElements(result.totalElements);
      setTotalPages(result.totalPages);
      if (result.page !== page) {
        setPage(result.page);
      }
      setStatus('loaded');
    } catch (error) {
      setItems([]);
      setTotalElements(0);
      setTotalPages(0);
      setLoadError(error instanceof Error ? error.message : 'Unable to load FAQs.');
      setStatus('error');
    }
  }, [activeQuery, page, refreshToken]);

  useEffect(() => {
    let active = true;
    setStatus('loading');
    setLoadError(null);

    listFaqs({ query: activeQuery, page, size: PAGE_SIZE })
      .then((result) => {
        if (!active) return;
        setItems(result.content);
        setTotalElements(result.totalElements);
        setTotalPages(result.totalPages);
        if (result.page !== page) {
          setPage(result.page);
        }
        setStatus('loaded');
      })
      .catch((error) => {
        if (!active) return;
        setItems([]);
        setTotalElements(0);
        setTotalPages(0);
        setLoadError(error instanceof Error ? error.message : 'Unable to load FAQs.');
        setStatus('error');
      });

    return () => {
      active = false;
    };
  }, [activeQuery, page, refreshToken]);

  // Auto-dismiss transient feedback notice
  useEffect(() => {
    if (!feedback) return;
    const timer = window.setTimeout(() => setFeedback(null), 4000);
    return () => window.clearTimeout(timer);
  }, [feedback]);

  const handleSave = async (input) => {
    const shouldReloadDirectly = formState.mode === 'edit' || page === 0;
    if (formState.mode === 'create') {
      await createFaq(input);
      setFeedback('FAQ added.');
      setPage(0);
    } else if (formState.faq) {
      await updateFaq(formState.faq.id, input);
      setFeedback('FAQ updated.');
    }
    setFormState({ open: false, mode: 'create', faq: null });
    if (shouldReloadDirectly) {
      await fetchFaqs();
    }
  };

  const handleConfirmDelete = async () => {
    if (!deleteTarget) return;
    setIsDeleting(true);
    setDeleteError(null);

    try {
      await deleteFaq(deleteTarget.id);
      if (expandedId === deleteTarget.id) {
        setExpandedId(null);
      }
      setDeleteTarget(null);
      setFeedback('FAQ deleted.');
      await fetchFaqs();
    } catch (error) {
      setDeleteError(
        error instanceof Error ? error.message : 'Could not delete FAQ. Please try again.',
      );
    } finally {
      setIsDeleting(false);
    }
  };

  const rangeStart = totalElements === 0 ? 0 : page * PAGE_SIZE + 1;
  const rangeEnd = Math.min((page + 1) * PAGE_SIZE, totalElements);

  return (
    <div className="mx-auto w-full max-w-[1160px] px-4 py-5 sm:px-6">
      {/* Page header */}
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div className="min-w-0">
          <h1 className="text-[18px] font-semibold tracking-tight text-ink">FAQs</h1>
        </div>

        {isAdmin && (
          <Button
            variant="primary"
            onClick={() => setFormState({ open: true, mode: 'create', faq: null })}
            className="self-start sm:self-auto"
          >
            <Plus className="h-4 w-4" aria-hidden="true" />
            <span>Add FAQ</span>
          </Button>
        )}
      </div>

      {/* Search toolbar */}
      <div className="mt-4 flex flex-col gap-2 sm:flex-row sm:items-end sm:justify-between">
        <div className="w-full sm:max-w-sm">
          <label
            htmlFor={searchInputId}
            className="mb-1 block text-[12px] font-medium text-ink-secondary"
          >
            Search FAQs
          </label>
          <div className="relative">
            <Search
              className="pointer-events-none absolute left-2.5 top-1/2 h-4 w-4 -translate-y-1/2 text-ink-muted"
              aria-hidden="true"
            />
            <input
              id={searchInputId}
              type="search"
              value={searchInput}
              onChange={(event) => setSearchInput(event.target.value)}
              placeholder="Filter by question or answer"
              className="h-9 w-full rounded-[5px] border border-border-strong bg-surface pl-8 pr-8 text-[13px] text-ink placeholder:text-ink-muted"
            />
            {searchInput && (
              <button
                type="button"
                onClick={() => {
                  setSearchInput('');
                  setActiveQuery('');
                  setPage(0);
                }}
                aria-label="Clear search"
                className="absolute right-1.5 top-1/2 inline-flex h-6 w-6 -translate-y-1/2 items-center justify-center rounded-[4px] text-ink-muted hover:bg-surface-subtle hover:text-ink"
              >
                <X className="h-3.5 w-3.5" aria-hidden="true" />
              </button>
            )}
          </div>
        </div>

        <div className="flex items-center justify-between gap-3 sm:justify-end">
          {status === 'loaded' && (
            <span aria-live="polite" className="tabular-nums text-[12px] text-ink-muted">
              {totalElements === 0
                ? '0 results'
                : `${rangeStart}–${rangeEnd} of ${totalElements}`}
            </span>
          )}
        </div>
      </div>

      {/* Transient confirmation message */}
      {feedback && (
        <div
          role="status"
          aria-live="polite"
          className="mt-3 flex items-center justify-between gap-3 rounded-[5px] border border-border bg-surface px-3 py-2 text-[13px] text-ink"
        >
          <span>{feedback}</span>
          <button
            type="button"
            onClick={() => setFeedback(null)}
            aria-label="Dismiss notification"
            className="inline-flex h-6 w-6 items-center justify-center rounded-[4px] text-ink-muted hover:bg-surface-subtle hover:text-ink"
          >
            <X className="h-3.5 w-3.5" aria-hidden="true" />
          </button>
        </div>
      )}

      {/* Main data container */}
      <div className="mt-3 overflow-hidden rounded-[6px] border border-border bg-surface">
        {status === 'loading' && (
          <div role="status" aria-label="Loading FAQs">
            <div
              className={`hidden border-b border-border bg-surface-subtle px-3 py-2 text-[11px] font-medium uppercase tracking-wide text-ink-muted sm:grid sm:gap-3 ${
                isAdmin ? 'sm:grid-cols-[2fr_2.4fr_110px_148px]' : 'sm:grid-cols-[2fr_2.4fr_110px]'
              }`}
            >
              <span>Question</span>
              <span>Answer</span>
              <span>Updated</span>
              {isAdmin && <span className="text-right">Actions</span>}
            </div>
            <ul className="divide-y divide-border">
              {Array.from({ length: 6 }).map((_, index) => (
                <li key={index} className="px-3 py-3">
                  <div
                    className={`grid gap-2 sm:items-center sm:gap-3 ${
                      isAdmin
                        ? 'sm:grid-cols-[2fr_2.4fr_110px_148px]'
                        : 'sm:grid-cols-[2fr_2.4fr_110px]'
                    }`}
                  >
                    <div className="h-4 w-4/5 animate-pulse rounded-[3px] bg-surface-subtle" />
                    <div className="h-4 w-11/12 animate-pulse rounded-[3px] bg-surface-subtle" />
                    <div className="h-4 w-20 animate-pulse rounded-[3px] bg-surface-subtle" />
                    {isAdmin && (
                      <div className="hidden h-4 w-[124px] justify-self-end animate-pulse rounded-[3px] bg-surface-subtle sm:block" />
                    )}
                  </div>
                </li>
              ))}
            </ul>
            <span className="sr-only">Loading FAQs...</span>
          </div>
        )}

        {status === 'error' && (
          <div role="alert" className="px-4 py-10 text-center">
            <p className="text-[14px] font-medium text-ink">Unable to load FAQs</p>
            <p className="mx-auto mt-1 max-w-md text-[13px] text-danger">
              {loadError ?? 'Something went wrong while fetching FAQs.'}
            </p>
            <div className="mt-4">
              <Button variant="secondary" onClick={fetchFaqs}>
                Retry
              </Button>
            </div>
          </div>
        )}

        {status === 'loaded' && items.length === 0 && (
          <div className="px-4 py-12 text-center">
            {activeQuery ? (
              <>
                <p className="text-[14px] font-medium text-ink">No matching FAQs</p>
                <p className="mt-1 text-[13px] text-ink-muted">
                  No FAQs matched &ldquo;{activeQuery}&rdquo;. Try a different keyword.
                </p>
                <div className="mt-4">
                  <Button
                    variant="secondary"
                    onClick={() => {
                      setSearchInput('');
                      setActiveQuery('');
                      setPage(0);
                    }}
                  >
                    Clear search
                  </Button>
                </div>
              </>
            ) : (
              <>
                <p className="text-[14px] font-medium text-ink">No FAQs yet</p>
                <p className="mt-1 text-[13px] text-ink-muted">
                  {isAdmin
                    ? 'Add your first FAQ so agents can quickly find approved answers.'
                    : 'Your company has not added any FAQs yet.'}
                </p>
                {isAdmin && (
                  <div className="mt-4">
                    <Button
                      variant="primary"
                      onClick={() => setFormState({ open: true, mode: 'create', faq: null })}
                    >
                      <Plus className="h-4 w-4" aria-hidden="true" />
                      <span>Add FAQ</span>
                    </Button>
                  </div>
                )}
              </>
            )}
          </div>
        )}

        {status === 'loaded' && items.length > 0 && (
          <>
            {/* Desktop compact table */}
            <div className="hidden sm:block">
              <table className="w-full table-fixed border-collapse text-left">
                <thead>
                  <tr className="border-b border-border bg-surface-subtle">
                    <th
                      scope="col"
                      className="w-[30%] px-3 py-2 text-[11px] font-medium uppercase tracking-wide text-ink-muted"
                    >
                      Question
                    </th>
                    <th
                      scope="col"
                      className="px-3 py-2 text-[11px] font-medium uppercase tracking-wide text-ink-muted"
                    >
                      Answer
                    </th>
                    <th
                      scope="col"
                      className="w-[116px] px-3 py-2 text-[11px] font-medium uppercase tracking-wide text-ink-muted"
                    >
                      Updated
                    </th>
                    {isAdmin && (
                      <th
                        scope="col"
                        className="w-[152px] px-3 py-2 text-right text-[11px] font-medium uppercase tracking-wide text-ink-muted"
                      >
                        Actions
                      </th>
                    )}
                  </tr>
                </thead>
                <tbody className="divide-y divide-border">
                  {items.map((faq) => (
                    <DesktopFaqRow
                      key={faq.id}
                      faq={faq}
                      isAdmin={isAdmin}
                      isExpanded={expandedId === faq.id}
                      onToggle={() => setExpandedId(expandedId === faq.id ? null : faq.id)}
                      onEdit={() => setFormState({ open: true, mode: 'edit', faq })}
                      onDelete={() => {
                        setDeleteError(null);
                        setDeleteTarget(faq);
                      }}
                    />
                  ))}
                </tbody>
              </table>
            </div>

            {/* Mobile compact stacked list */}
            <ul className="divide-y divide-border sm:hidden">
              {items.map((faq) => (
                <MobileFaqItem
                  key={faq.id}
                  faq={faq}
                  isAdmin={isAdmin}
                  isExpanded={expandedId === faq.id}
                  onToggle={() => setExpandedId(expandedId === faq.id ? null : faq.id)}
                  onEdit={() => setFormState({ open: true, mode: 'edit', faq })}
                  onDelete={() => {
                    setDeleteError(null);
                    setDeleteTarget(faq);
                  }}
                />
              ))}
            </ul>
          </>
        )}
      </div>

      {/* Pagination */}
      {status === 'loaded' && totalPages > 1 && (
        <nav
          aria-label="FAQ pagination"
          className="mt-3 flex items-center justify-between gap-2"
        >
          <span className="tabular-nums text-[12px] text-ink-muted">
            Page {page + 1} of {totalPages}
          </span>
          <div className="flex items-center gap-1.5">
            <Button
              variant="secondary"
              size="sm"
              onClick={() => setPage((p) => Math.max(0, p - 1))}
              disabled={page === 0}
            >
              <ChevronLeft className="h-3.5 w-3.5" aria-hidden="true" />
              <span>Previous</span>
            </Button>
            <Button
              variant="secondary"
              size="sm"
              onClick={() => setPage((p) => Math.min(totalPages - 1, p + 1))}
              disabled={page >= totalPages - 1}
            >
              <span>Next</span>
              <ChevronRight className="h-3.5 w-3.5" aria-hidden="true" />
            </Button>
          </div>
        </nav>
      )}

      {/* Create / Edit dialog */}
      <FaqFormModal
        open={formState.open}
        mode={formState.mode}
        faq={formState.faq}
        onClose={() => setFormState({ open: false, mode: 'create', faq: null })}
        onSubmit={handleSave}
      />

      {/* Delete confirmation dialog */}
      <ConfirmDialog
        open={Boolean(deleteTarget)}
        title="Delete FAQ"
        message={
          deleteTarget
            ? `Are you sure you want to delete "${deleteTarget.question}"? This action cannot be undone.`
            : ''
        }
        confirmLabel="Delete FAQ"
        isConfirming={isDeleting}
        error={deleteError}
        onCancel={() => {
          if (!isDeleting) {
            setDeleteTarget(null);
            setDeleteError(null);
          }
        }}
        onConfirm={handleConfirmDelete}
      />
    </div>
  );
}
