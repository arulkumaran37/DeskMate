export function PlaceholderPage({ title, description }) {
  return (
    <div className="mx-auto w-full max-w-[1160px] px-4 py-5 sm:px-6">
      <div className="border-b border-border pb-4">
        <h1 className="text-[18px] font-semibold tracking-tight text-ink">{title}</h1>
        <p className="mt-0.5 text-[13px] text-ink-muted">{description}</p>
      </div>
      <div className="mt-4 rounded-[6px] border border-border bg-surface px-4 py-8 text-center">
        <p className="text-[13px] text-ink-muted">
          Scheduled next after app shell and FAQs UI review.
        </p>
      </div>
    </div>
  );
}
