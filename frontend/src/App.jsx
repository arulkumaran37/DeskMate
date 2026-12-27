import { useState } from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { IS_UI_PREVIEW } from './api/faqs';
import { setPreviewSimulation } from './api/faqsPreview';
import { AppLayout } from './components/AppLayout';
import { FaqsPage } from './pages/FaqsPage';
import { PlaceholderPage } from './pages/PlaceholderPage';

const PREVIEW_USER = {
  id: 1,
  companyId: 1,
  companyName: 'Northwind Support',
  widgetKey: 'dm_preview_not_live',
  name: 'Alex Rivera',
  email: 'alex@northwind.example',
  role: 'ADMIN',
};

const SIMULATION_OPTIONS = [
  { value: 'normal', label: 'Loaded' },
  { value: 'loading', label: 'Loading' },
  { value: 'empty', label: 'Empty' },
  { value: 'error', label: 'Error' },
];

export function App() {
  const [previewRole, setPreviewRole] = useState('ADMIN');
  const [simulation, setSimulation] = useState('normal');
  const [refreshToken, setRefreshToken] = useState(0);

  const user = {
    ...PREVIEW_USER,
    role: previewRole,
  };

  const handleSimulationChange = (next) => {
    setPreviewSimulation(next);
    setSimulation(next);
    setRefreshToken((n) => n + 1);
  };

  const previewControls = IS_UI_PREVIEW ? (
    <div
      role="region"
      aria-label="UI preview controls"
      className="flex flex-wrap items-center justify-between gap-2 border-b border-border bg-surface-subtle px-3 py-1.5 text-[12px] text-ink-secondary sm:px-4"
    >
      <span>UI preview mode (in-memory sample data, no backend connected)</span>
      <div className="flex flex-wrap items-center gap-3">
        <div className="flex items-center gap-1.5" role="group" aria-label="Preview role">
          <span className="text-ink-muted">Role:</span>
          {['ADMIN', 'AGENT'].map((role) => (
            <button
              key={role}
              type="button"
              aria-pressed={previewRole === role}
              onClick={() => setPreviewRole(role)}
              className={`rounded-[4px] border px-2 py-0.5 text-[12px] font-medium ${
                previewRole === role
                  ? 'border-accent bg-accent text-white'
                  : 'border-border-strong bg-surface text-ink-secondary hover:text-ink'
              }`}
            >
              {role === 'ADMIN' ? 'Admin' : 'Agent'}
            </button>
          ))}
        </div>

        <div className="flex items-center gap-1.5" role="group" aria-label="Preview state">
          <span className="text-ink-muted">State:</span>
          {SIMULATION_OPTIONS.map((option) => (
            <button
              key={option.value}
              type="button"
              aria-pressed={simulation === option.value}
              onClick={() => handleSimulationChange(option.value)}
              className={`rounded-[4px] border px-2 py-0.5 text-[12px] font-medium ${
                simulation === option.value
                  ? 'border-accent bg-accent text-white'
                  : 'border-border-strong bg-surface text-ink-secondary hover:text-ink'
              }`}
            >
              {option.label}
            </button>
          ))}
        </div>
      </div>
    </div>
  ) : undefined;

  return (
    <BrowserRouter>
      <Routes>
        <Route
          path="/login"
          element={
            <div className="min-h-screen bg-canvas">
              <PlaceholderPage
                title="Log in"
                description="Sign-in page will be built once the FAQs UI is approved."
              />
            </div>
          }
        />
        <Route
          path="/signup"
          element={
            <div className="min-h-screen bg-canvas">
              <PlaceholderPage
                title="Create company account"
                description="Company signup page will be built once the FAQs UI is approved."
              />
            </div>
          }
        />
        <Route
          path="/*"
          element={
            <AppLayout
              user={user}
              previewControls={previewControls}
              onLogout={() => {
                window.alert('Logout will be connected to the Spring Boot backend in the next step.');
              }}
            >
              <Routes>
                <Route path="/" element={<Navigate to="/faqs" replace />} />
                <Route
                  path="/faqs"
                  element={<FaqsPage role={user.role} refreshToken={refreshToken} />}
                />
                <Route
                  path="/team"
                  element={
                    <PlaceholderPage
                      title="Team"
                      description="Team list, widget key, and Add Agent form will be built next."
                    />
                  }
                />
                <Route path="*" element={<Navigate to="/faqs" replace />} />
              </Routes>
            </AppLayout>
          }
        />
      </Routes>
    </BrowserRouter>
  );
}

export default App;
