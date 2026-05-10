import { useState } from 'react';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import {
  Dialog,
  DialogContent,
  DialogHeader,
  DialogTitle,
  DialogFooter,
  DialogDescription,
} from '@/components/ui/dialog';
import { Clock, Lightbulb, Pencil, Loader2 } from 'lucide-react';
import { cn } from '@/lib/utils';
import type { MailboxConfig as MailboxConfigType } from '@/types/mailbox';
import { updateMailboxConfig } from '@/services/mailbox-service';

interface MailboxConfigProps {
  mailboxId: string;
  config: MailboxConfigType;
}

export function MailboxConfig({ mailboxId, config }: MailboxConfigProps) {
  const [editingField, setEditingField] = useState<'interval' | 'led' | null>(null);
  const [editInterval, setEditInterval] = useState(config.interval);
  const [editLed, setEditLed] = useState(config.led);
  const [isSaving, setIsSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const handleOpenIntervalEdit = () => {
    setEditInterval(config.interval);
    setError(null);
    setEditingField('interval');
  };

  const handleOpenLedEdit = () => {
    setEditLed(config.led);
    setError(null);
    setEditingField('led');
  };

  const handleSaveInterval = async () => {
    if (editInterval < 60 || editInterval > 3600) {
      setError('Interval must be between 60 seconds and 3600 seconds');
      return;
    }

    setIsSaving(true);
    setError(null);

    try {
      await updateMailboxConfig(mailboxId, { interval: editInterval });
      setEditingField(null);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to save');
    } finally {
      setIsSaving(false);
    }
  };

  const handleSaveLed = async () => {
    setIsSaving(true);
    setError(null);

    try {
      await updateMailboxConfig(mailboxId, { led: editLed });
      setEditingField(null);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to save');
    } finally {
      setIsSaving(false);
    }
  };

  const handleClose = () => {
    setEditingField(null);
    setError(null);
  };

  return (
    <>
      <div className="grid gap-5 sm:grid-cols-2">
        <Card className="group relative">
          <button
            onClick={handleOpenIntervalEdit}
            className="absolute top-4 right-4 p-1.5 rounded-md text-muted-foreground opacity-0 group-hover:opacity-100 transition-opacity hover:bg-accent hover:text-foreground"
            aria-label="Edit check interval"
          >
            <Pencil className="h-4 w-4" />
          </button>
          <CardHeader className="pb-3">
            <CardTitle className="text-base font-medium flex items-center gap-2 text-muted-foreground">
              <Clock className="h-5 w-5" />
              Status Update Interval
            </CardTitle>
          </CardHeader>
          <CardContent>
            <div className="text-4xl font-heading font-bold">
              {config.interval}s
            </div>
          </CardContent>
        </Card>

        <Card className="group relative">
          <button
            onClick={handleOpenLedEdit}
            className="absolute top-4 right-4 p-1.5 rounded-md text-muted-foreground opacity-0 group-hover:opacity-100 transition-opacity hover:bg-accent hover:text-foreground"
            aria-label="Edit LED setting"
          >
            <Pencil className="h-4 w-4" />
          </button>
          <CardHeader className="pb-3">
            <CardTitle className="text-base font-medium flex items-center gap-2 text-muted-foreground">
              <Lightbulb className="h-5 w-5" />
              LED Indicator
            </CardTitle>
          </CardHeader>
          <CardContent>
            <div
              className={cn(
                'text-4xl font-heading font-bold',
                config.led ? 'text-success' : 'text-muted-foreground'
              )}
            >
              {config.led ? 'On' : 'Off'}
            </div>
          </CardContent>
        </Card>
      </div>

      {/* Interval Edit Dialog */}
      <Dialog open={editingField === 'interval'} onOpenChange={handleClose}>
        <DialogContent className="sm:max-w-md">
          <DialogHeader>
            <DialogTitle>Edit Status Update Interval</DialogTitle>
            <DialogDescription>
              Set how often the device updates its status.
            </DialogDescription>
          </DialogHeader>
          <div className="space-y-4 py-4">
            <div className="space-y-2">
              <Label htmlFor="interval">Interval (seconds)</Label>
              <Input
                id="interval"
                type="number"
                min={1}
                max={3600}
                value={editInterval}
                onChange={(e) => setEditInterval(Number(e.target.value))}
                className="font-mono"
                autoFocus
              />
              <p className="text-sm text-muted-foreground">
                {editInterval >= 60
                  ? `= ${(editInterval / 60).toFixed(1)} minutes`
                  : `= ${editInterval} seconds`}
              </p>
            </div>
            {error && <p className="text-sm text-destructive">{error}</p>}
          </div>
          <DialogFooter>
            <Button variant="outline" onClick={handleClose} disabled={isSaving}>
              Cancel
            </Button>
            <Button onClick={handleSaveInterval} disabled={isSaving}>
              {isSaving && <Loader2 className="h-4 w-4 mr-2 animate-spin" />}
              Save
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>

      {/* LED Edit Dialog */}
      <Dialog open={editingField === 'led'} onOpenChange={handleClose}>
        <DialogContent className="sm:max-w-md">
          <DialogHeader>
            <DialogTitle>Edit LED Indicator</DialogTitle>
            <DialogDescription>
              Toggle the LED status light on the device.
            </DialogDescription>
          </DialogHeader>
          <div className="space-y-4 py-4">
            <div className="space-y-3">
              <Label>LED Status</Label>
              <div className="flex gap-3">
                <button
                  type="button"
                  onClick={() => setEditLed(true)}
                  className={cn(
                    'flex-1 py-3 px-4 rounded-lg border-2 font-medium transition-colors',
                    editLed
                      ? 'border-primary bg-primary/10 text-primary'
                      : 'border-border hover:border-muted-foreground'
                  )}
                >
                  On
                </button>
                <button
                  type="button"
                  onClick={() => setEditLed(false)}
                  className={cn(
                    'flex-1 py-3 px-4 rounded-lg border-2 font-medium transition-colors',
                    !editLed
                      ? 'border-primary bg-primary/10 text-primary'
                      : 'border-border hover:border-muted-foreground'
                  )}
                >
                  Off
                </button>
              </div>
            </div>
            {error && <p className="text-sm text-destructive">{error}</p>}
          </div>
          <DialogFooter>
            <Button variant="outline" onClick={handleClose} disabled={isSaving}>
              Cancel
            </Button>
            <Button onClick={handleSaveLed} disabled={isSaving}>
              {isSaving && <Loader2 className="h-4 w-4 mr-2 animate-spin" />}
              Save
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </>
  );
}
