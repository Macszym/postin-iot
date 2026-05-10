import { useNavigate } from 'react-router-dom';
import { AppLayout } from '@/components/layout/app-layout';
import { Button } from '@/components/ui/button';
import { ArrowLeft } from 'lucide-react';
import { SettingsMenu } from '../components/settings-menu';

export function SettingsPage() {
  const navigate = useNavigate();

  const handleBack = () => {
    navigate('/dashboard');
  };

  return (
    <AppLayout>
      <Button variant="ghost" onClick={handleBack} className="mb-6 -ml-2 text-base">
        <ArrowLeft className="h-5 w-5 mr-2" />
        Back to Dashboard
      </Button>

      <div className="mb-8">
        <h1 className="font-heading text-3xl font-bold">Settings</h1>
        <p className="text-muted-foreground text-lg mt-1">
          Manage your account settings
        </p>
      </div>

      <div className="max-w-2xl">
        <SettingsMenu />
      </div>
    </AppLayout>
  );
}
