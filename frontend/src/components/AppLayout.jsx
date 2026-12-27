import { useEffect, useRef, useState } from 'react';
import { NavLink, useLocation } from 'react-router-dom';
import { BookOpen, LogOut, Menu, Users, X } from 'lucide-react';

const NAV_ITEMS = [
  { to: '/faqs', label: 'FAQs', icon: BookOpen },
  { to: '/team', label: 'Team', icon: Users },
];

export function AppLayout({ user, onLogout, previewControls, children }) {
  const [drawerOpen, setDrawerOpen] = useState(false);
  const location = useLocation();
  const closeButtonRef = useRef(null);
  const menuButtonRef = useRef(null);

  useEffect(() => {
    setDrawerOpen(false);
  }, [location.pathname]);

  useEffect(() => {
    if (!drawerOpen) return;

    const frame = window.requestAnimationFrame(() => {
      closeButtonRef.current?.focus();
    });

    const handleKeyDown = (event) => {
      if (event.key === 'Escape') {
        event.preventDefault();
        setDrawerOpen(false);
        menuButtonRef.current?.focus();
      }
    };

    const originalOverflow = document.body.style.overflow;
    document.body.style.overflow = 'hidden';
    document.addEventListener('keydown', handleKeyDown);

    return () => {
      window.cancelAnimationFrame(frame);
      document.body.style.overflow = originalOverflow;
      document.removeEventListener('keydown', handleKeyDown);
    };
  }, [drawerOpen]);

  const roleLabel = user.role === 'ADMIN' ? 'Admin' : 'Agent';

  const sidebarContent = (isMobile) => (
    <div className="flex h-full flex-col bg-surface">
      <div className="flex h-12 shrink-0 items-center justify-between border-b border-border px-4">
        <div className="min-w-0">
          <span className="text-[14px] font-semibold tracking-tight text-ink">DeskMate</span>
        </div>
        {isMobile && (
          <button
            ref={closeButtonRef}
            type="button"
            onClick={() => {
              setDrawerOpen(false);
              menuButtonRef.current?.focus();
            }}
            aria-label="Close navigation menu"
            className="inline-flex h-8 w-8 items-center justify-center rounded-[4px] text-ink-muted hover:bg-surface-subtle hover:text-ink"
          >
            <X className="h-4 w-4" aria-hidden="true" />
          </button>
        )}
      </div>

      <div className="border-b border-border px-4 py-2.5">
        <div className="text-[11px] font-medium uppercase tracking-wide text-ink-muted">
          Workspace
        </div>
        <div className="mt-0.5 truncate text-[13px] font-medium text-ink" title={user.companyName}>
          {user.companyName}
        </div>
      </div>

      <nav aria-label="Primary" className="flex-1 space-y-0.5 px-2 py-2">
        {NAV_ITEMS.map(({ to, label, icon: Icon }) => (
          <NavLink
            key={to}
            to={to}
            className={({ isActive }) =>
              `relative flex h-8 items-center gap-2.5 rounded-[4px] px-2.5 text-[13px] font-medium transition-colors ${
                isActive
                  ? 'bg-accent-subtle text-accent'
                  : 'text-ink-secondary hover:bg-surface-subtle hover:text-ink'
              }`
            }
          >
            {({ isActive }) => (
              <>
                {isActive && (
                  <span
                    aria-hidden="true"
                    className="absolute left-0 top-1.5 bottom-1.5 w-[2px] rounded-r bg-accent"
                  />
                )}
                <Icon className="h-4 w-4 shrink-0" aria-hidden="true" />
                <span>{label}</span>
              </>
            )}
          </NavLink>
        ))}
      </nav>

      <div className="shrink-0 border-t border-border px-3 py-3">
        <div className="flex items-start justify-between gap-2 px-1">
          <div className="min-w-0">
            <div className="truncate text-[13px] font-medium text-ink" title={user.name}>
              {user.name}
            </div>
            <div className="truncate text-[12px] text-ink-muted" title={user.email}>
              {user.email}
            </div>
          </div>
          <span className="shrink-0 rounded-[4px] border border-border bg-surface-subtle px-1.5 py-0.5 text-[11px] font-medium text-ink-secondary">
            {roleLabel}
          </span>
        </div>

        <button
          type="button"
          onClick={onLogout}
          className="mt-2.5 flex h-8 w-full items-center gap-2 rounded-[4px] px-2 text-[13px] font-medium text-ink-secondary transition-colors hover:bg-surface-subtle hover:text-ink"
        >
          <LogOut className="h-4 w-4 shrink-0" aria-hidden="true" />
          <span>Log out</span>
        </button>
      </div>
    </div>
  );

  return (
    <div className="flex min-h-screen flex-col bg-canvas">
      <a
        href="#main-content"
        className="sr-only focus:not-sr-only focus:fixed focus:left-3 focus:top-3 focus:z-[60] focus:rounded-[4px] focus:bg-accent focus:px-3 focus:py-1.5 focus:text-[13px] focus:font-medium focus:text-white"
      >
        Skip to main content
      </a>

      {previewControls}

      <div className="flex flex-1">
        {/* Desktop sidebar */}
        <aside className="hidden w-[224px] shrink-0 border-r border-border md:sticky md:top-0 md:flex md:h-screen md:flex-col">
          {sidebarContent(false)}
        </aside>

        {/* Mobile navigation drawer */}
        {drawerOpen && (
          <div className="fixed inset-0 z-40 flex md:hidden">
            <div
              className="fixed inset-0 bg-ink/40"
              aria-hidden="true"
              onClick={() => {
                setDrawerOpen(false);
                menuButtonRef.current?.focus();
              }}
            />
            <aside
              aria-label="Mobile navigation"
              className="relative z-50 flex w-[256px] max-w-[85vw] flex-col border-r border-border bg-surface"
            >
              {sidebarContent(true)}
            </aside>
          </div>
        )}

        {/* Main column */}
        <div className="flex min-w-0 flex-1 flex-col">
          {/* Mobile top bar */}
          <header className="sticky top-0 z-30 flex h-12 shrink-0 items-center justify-between border-b border-border bg-surface px-3 md:hidden">
            <div className="flex min-w-0 items-center gap-2">
              <button
                ref={menuButtonRef}
                type="button"
                onClick={() => setDrawerOpen(true)}
                aria-expanded={drawerOpen}
                aria-label="Open navigation menu"
                className="inline-flex h-8 w-8 shrink-0 items-center justify-center rounded-[4px] text-ink-secondary hover:bg-surface-subtle hover:text-ink"
              >
                <Menu className="h-4 w-4" aria-hidden="true" />
              </button>
              <span className="truncate text-[14px] font-semibold text-ink">DeskMate</span>
            </div>
            <span className="rounded-[4px] border border-border bg-surface-subtle px-1.5 py-0.5 text-[11px] font-medium text-ink-secondary">
              {roleLabel}
            </span>
          </header>

          <main id="main-content" tabIndex={-1} className="min-w-0 flex-1 outline-none">
            {children}
          </main>
        </div>
      </div>
    </div>
  );
}
