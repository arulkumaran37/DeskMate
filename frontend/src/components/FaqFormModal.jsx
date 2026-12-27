import { useEffect, useId, useRef, useState } from 'react';
import { Button } from './ui/Button';
import { Modal } from './ui/Modal';

const QUESTION_MAX_LENGTH = 500;
const ANSWER_MAX_LENGTH = 5000;

export function FaqFormModal({ open, mode, faq, onClose, onSubmit }) {
  const questionId = useId();
  const questionErrorId = useId();
  const answerId = useId();
  const answerErrorId = useId();
  const questionInputRef = useRef(null);

  const [question, setQuestion] = useState('');
  const [answer, setAnswer] = useState('');
  const [fieldErrors, setFieldErrors] = useState({});
  const [submitError, setSubmitError] = useState(null);
  const [isSaving, setIsSaving] = useState(false);

  useEffect(() => {
    if (!open) return;
    setQuestion(mode === 'edit' && faq ? faq.question : '');
    setAnswer(mode === 'edit' && faq ? faq.answer : '');
    setFieldErrors({});
    setSubmitError(null);
    setIsSaving(false);
  }, [open, mode, faq]);

  const validate = () => {
    const errors = {};
    const q = question.trim();
    const a = answer.trim();

    if (!q) {
      errors.question = 'Enter a question.';
    } else if (q.length > QUESTION_MAX_LENGTH) {
      errors.question = `Question must be ${QUESTION_MAX_LENGTH} characters or fewer.`;
    }

    if (!a) {
      errors.answer = 'Enter an answer.';
    } else if (a.length > ANSWER_MAX_LENGTH) {
      errors.answer = `Answer must be ${ANSWER_MAX_LENGTH} characters or fewer.`;
    }

    return errors;
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    const errors = validate();
    if (errors.question || errors.answer) {
      setFieldErrors(errors);
      return;
    }

    setFieldErrors({});
    setSubmitError(null);
    setIsSaving(true);

    try {
      await onSubmit({ question: question.trim(), answer: answer.trim() });
    } catch (error) {
      setSubmitError(
        error instanceof Error ? error.message : 'Could not save FAQ. Please try again.',
      );
      setIsSaving(false);
    }
  };

  return (
    <Modal
      open={open}
      title={mode === 'create' ? 'Add FAQ' : 'Edit FAQ'}
      description={
        mode === 'create'
          ? 'Create a question and answer visible to your company team.'
          : 'Update this FAQ entry.'
      }
      onClose={() => {
        if (!isSaving) onClose();
      }}
      initialFocusRef={questionInputRef}
      maxWidthClass="max-w-xl"
    >
      <form onSubmit={handleSubmit} noValidate className="space-y-4">
        {submitError && (
          <div
            role="alert"
            className="rounded-[4px] border border-danger-border bg-danger-subtle px-3 py-2 text-[13px] text-danger"
          >
            {submitError}
          </div>
        )}

        <div>
          <div className="mb-1 flex items-center justify-between gap-2">
            <label htmlFor={questionId} className="text-[13px] font-medium text-ink">
              Question
            </label>
            <span className="tabular-nums text-[12px] text-ink-muted">
              {question.length}/{QUESTION_MAX_LENGTH}
            </span>
          </div>
          <input
            ref={questionInputRef}
            id={questionId}
            name="question"
            type="text"
            value={question}
            maxLength={QUESTION_MAX_LENGTH}
            aria-invalid={Boolean(fieldErrors.question)}
            aria-describedby={fieldErrors.question ? questionErrorId : undefined}
            onChange={(event) => {
              setQuestion(event.target.value);
              if (fieldErrors.question) {
                setFieldErrors((prev) => ({ ...prev, question: undefined }));
              }
            }}
            placeholder="e.g. How do I reset a customer password?"
            className={`h-9 w-full rounded-[5px] border bg-surface px-3 text-[13px] text-ink placeholder:text-ink-muted ${
              fieldErrors.question ? 'border-danger' : 'border-border-strong'
            }`}
          />
          {fieldErrors.question && (
            <p id={questionErrorId} role="alert" className="mt-1 text-[12px] text-danger">
              {fieldErrors.question}
            </p>
          )}
        </div>

        <div>
          <div className="mb-1 flex items-center justify-between gap-2">
            <label htmlFor={answerId} className="text-[13px] font-medium text-ink">
              Answer
            </label>
            <span className="tabular-nums text-[12px] text-ink-muted">
              {answer.length}/{ANSWER_MAX_LENGTH}
            </span>
          </div>
          <textarea
            id={answerId}
            name="answer"
            rows={5}
            value={answer}
            maxLength={ANSWER_MAX_LENGTH}
            aria-invalid={Boolean(fieldErrors.answer)}
            aria-describedby={fieldErrors.answer ? answerErrorId : undefined}
            onChange={(event) => {
              setAnswer(event.target.value);
              if (fieldErrors.answer) {
                setFieldErrors((prev) => ({ ...prev, answer: undefined }));
              }
            }}
            placeholder="Write a clear, concise answer agents can reference."
            className={`w-full resize-y rounded-[5px] border bg-surface px-3 py-2 text-[13px] leading-relaxed text-ink placeholder:text-ink-muted ${
              fieldErrors.answer ? 'border-danger' : 'border-border-strong'
            }`}
          />
          {fieldErrors.answer && (
            <p id={answerErrorId} role="alert" className="mt-1 text-[12px] text-danger">
              {fieldErrors.answer}
            </p>
          )}
        </div>

        <div className="flex flex-col-reverse gap-2 border-t border-border pt-4 sm:flex-row sm:justify-end">
          <Button variant="secondary" onClick={onClose} disabled={isSaving}>
            Cancel
          </Button>
          <Button type="submit" variant="primary" disabled={isSaving}>
            {isSaving
              ? mode === 'create'
                ? 'Adding...'
                : 'Saving...'
              : mode === 'create'
                ? 'Add FAQ'
                : 'Save changes'}
          </Button>
        </div>
      </form>
    </Modal>
  );
}
