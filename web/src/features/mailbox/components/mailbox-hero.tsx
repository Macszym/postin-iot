import { useState } from 'react';
import { Package, MailOpen, Pencil, Loader2 } from 'lucide-react';
import { cn } from '@/lib/utils';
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
import type { Mailbox } from '@/types/mailbox';
import { updateMailboxName } from '@/services/mailbox-service';

interface MailboxHeroProps {
  mailbox: Mailbox;
}

export function MailboxHero({ mailbox }: MailboxHeroProps) {
  const { status } = mailbox;
  const hasMail = status.isBoxFull;

  const [isEditOpen, setIsEditOpen] = useState(false);
  const [editName, setEditName] = useState(mailbox.name);
  const [isSaving, setIsSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const handleOpenEdit = () => {
    setEditName(mailbox.name);
    setError(null);
    setIsEditOpen(true);
  };

  const handleSave = async () => {
    if (!editName.trim()) {
      setError('Name cannot be empty');
      return;
    }

    setIsSaving(true);
    setError(null);

    try {
      await updateMailboxName(mailbox.id, editName.trim());
      setIsEditOpen(false);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to save');
    } finally {
      setIsSaving(false);
    }
  };

  return (
    <>
      <div
        className={cn(
          'flex items-center gap-8 py-10 px-10 rounded-2xl border',
          hasMail
            ? 'bg-primary border-primary/50'
            : 'bg-card border-border/50'
        )}
      >
        <div className="flex-shrink-0">
          {hasMail ? (
            <Package
              className="h-28 w-28 text-primary-foreground animate-bounce-slow"
              strokeWidth={1.5}
            />
          ) : (
            <MailOpen
              className="h-28 w-28 text-muted-foreground"
              strokeWidth={1.5}
            />
          )}
        </div>

        <div className="flex-1 min-w-0">
          <div className="flex items-center gap-3">
            <h1
              className={cn(
                'font-heading text-5xl font-bold truncate',
                hasMail && 'text-primary-foreground'
              )}
            >
              {mailbox.name}
            </h1>
            <button
              onClick={handleOpenEdit}
              className={cn(
                'p-2 rounded-md transition-colors hover:bg-black/10',
                hasMail
                  ? 'text-primary-foreground/70 hover:text-primary-foreground'
                  : 'text-muted-foreground hover:text-foreground'
              )}
              aria-label="Edit mailbox name"
            >
              <Pencil className="h-5 w-5" />
            </button>
          </div>

          <p
            className={cn(
              'text-2xl font-medium mt-2',
              hasMail ? 'text-primary-foreground/90' : 'text-muted-foreground'
            )}
          >
            {hasMail ? 'You have a new delivery!' : 'Mailbox is empty'}
          </p>
        </div>
      </div>

      <Dialog open={isEditOpen} onOpenChange={setIsEditOpen}>
        <DialogContent className="sm:max-w-md">
          <DialogHeader>
            <DialogTitle>Rename Mailbox</DialogTitle>
            <DialogDescription>
              Enter a new name for your mailbox.
            </DialogDescription>
          </DialogHeader>
          <div className="space-y-4 py-4">
            <div className="space-y-2">
              <Label htmlFor="name">Name</Label>
              <Input
                id="name"
                value={editName}
                onChange={(e) => setEditName(e.target.value)}
                placeholder="e.g. Front Gate Box"
                autoFocus
              />
            </div>
            {error && <p className="text-sm text-destructive">{error}</p>}
          </div>
          <DialogFooter>
            <Button
              variant="outline"
              onClick={() => setIsEditOpen(false)}
              disabled={isSaving}
            >
              Cancel
            </Button>
            <Button onClick={handleSave} disabled={isSaving}>
              {isSaving && <Loader2 className="h-4 w-4 mr-2 animate-spin" />}
              Save
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </>
  );
}
