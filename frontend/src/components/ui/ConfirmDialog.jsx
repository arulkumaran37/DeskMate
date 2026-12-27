import { useRef } from 'react';
import { Button } from './Button';
import { Modal } from './Modal';

export function ConfirmDialog({
  open,
  title,
  message,
  confirmLabel = 'Delete',
  cancelLabel = 'Cancel',
  isConfirming = false,
  error = null,
  onConfirm,
  onCancel,
}) {
  const cancelButtonRef = useRef(null);

  return (
    <Modal
      open={open}
      title={title}
      onClose={() => {
        if (!isConfirming) onCancel();
      }}
      initialFocusRef={cancelButtonRef}
      maxWidthClass="max-w-md"
    >
      <p className="text-[13px] leading-relaxed text-ink-secondary">{message}</p>

      {error && (
        <div
          role="alert"
          className="mt-3 rounded-[4px] border border-danger-border bg-danger-subtle px-3 py-2 text-[13px] text-danger"
        >
          {error}
        </div>
      )}

      <div className="mt-5 flex flex-col-reverse gap-2 sm:flex-row sm:justify-end">
        <Button
          ref={cancelButtonRef}
          variant="secondary"
          onClick={onCancel}
          disabled={isConfirming}
        >
          {cancelLabel}
        </Button>
        <Button variant="danger" onClick={onConfirm} disabled={isConfirming}>
          {isConfirming ? 'Deleting...' : confirmLabel}
        </Button>
      </div>
    </Modal>
  );
}
