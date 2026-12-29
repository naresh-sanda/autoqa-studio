import { useEffect, useState } from 'react';
import { fetchCurrentUser } from './api/authApi';
import { getStoredToken, setStoredToken } from './api/client';
import { fetchSettingsStatus } from './api/settingsApi';
import { LoginPage } from './features/auth/LoginPage';
import { SetupWizardModal } from './features/onboarding/SetupWizardModal';
import { AppShell } from './layouts/AppShell';
import type { UserProfile } from './types/auth';
import type { SettingsStatusResponse } from './types/settings';

export function App() {
  const [user, setUser] = useState<UserProfile | null>(null);
  const [booting, setBooting] = useState(true);
  const [settingsStatus, setSettingsStatus] = useState<SettingsStatusResponse | null>(null);
  const [setupOpen, setSetupOpen] = useState(false);

  async function loadSettingsStatus() {
    try {
      const status = await fetchSettingsStatus();
      setSettingsStatus(status);
      if (!status.configured) {
        setSetupOpen(true);
      }
    } catch {
      // Backend may be offline or user lacks access
    }
  }

  useEffect(() => {
    const token = getStoredToken();
    if (!token) {
      setBooting(false);
      return;
    }

    fetchCurrentUser()
      .then((profile) => {
        setUser(profile);
        return loadSettingsStatus();
      })
      .catch(() => {
        setStoredToken(null);
      })
      .finally(() => {
        setBooting(false);
      });
  }, []);

  if (booting) {
    return (
      <div className="min-h-screen flex items-center justify-center bg-studio-bg text-slate-400 text-sm">
        Initializing AutoQA Studio...
      </div>
    );
  }

  if (!user) {
    return (
      <LoginPage
        onAuthenticated={(profile) => {
          setUser(profile);
          void loadSettingsStatus();
        }}
      />
    );
  }

  return (
    <>
      <AppShell
        user={user}
        settingsStatus={settingsStatus}
        onOpenSettings={() => setSetupOpen(true)}
        onLogout={() => {
          setStoredToken(null);
          setUser(null);
          setSettingsStatus(null);
          setSetupOpen(false);
        }}
      />
      <SetupWizardModal
        isOpen={setupOpen}
        canDismiss={Boolean(settingsStatus?.configured)}
        onClose={() => setSetupOpen(false)}
        onSaved={(saved) => {
          setSettingsStatus({
            configured: true,
            llmProvider: saved.llmProvider,
            llmModel: saved.llmModel,
            hasApiKey: saved.hasApiKey,
          });
          setSetupOpen(false);
        }}
      />
    </>
  );
}
