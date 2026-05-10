import { useEffect, useState } from 'react';
import { Plus, CheckCircle, ArrowRightLeft, AlertCircle, Loader2 } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
  DialogTrigger,
} from '@/components/ui/dialog';
import { usePairDevice } from '../hooks/use-pair-device';
import type { PairDeviceResult } from '@/services/mailbox-service';

const resultConfig: Record<
  PairDeviceResult,
  { icon: typeof CheckCircle; message: string; className: string }
> = {
  paired_new: {
    icon: CheckCircle,
    message: 'Device paired successfully!',
    className: 'text-green-500',
  },
  paired_transferred: {
    icon: ArrowRightLeft,
    message: 'Ownership transferred!',
    className: 'text-blue-500',
  },
  already_owned: {
    icon: AlertCircle,
    message: 'Already yours!',
    className: 'text-amber-500',
  },
};

export function PairDeviceDialog() {
  const [open, setOpen] = useState(false);
  const {
    macAddress,
    setMacAddress,
    isSubmitting,
    result,
    macError,
    generalError,
    handleSubmit,
    resetState,
  } = usePairDevice();

  useEffect(() => {
    if (!open) {
      resetState();
    }
  }, [open, resetState]);

  useEffect(() => {
    if (result && result !== 'already_owned') {
      const timer = setTimeout(() => {
        setOpen(false);
      }, 1500);
      return () => clearTimeout(timer);
    }
  }, [result]);

  const onSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    handleSubmit();
  };

  const config = result ? resultConfig[result] : null;
  const Icon = config?.icon;

  return (
    <Dialog open={open} onOpenChange={setOpen}>
      <DialogTrigger asChild>
        <Button size="lg" className="text-lg px-6 py-4 h-auto gap-2 [&_svg]:size-6">
          <Plus />
          Add Mailbox
        </Button>
      </DialogTrigger>
      <DialogContent className="sm:max-w-md">
        <DialogHeader>
          <DialogTitle>Pair New Device</DialogTitle>
          <DialogDescription>
            Enter the MAC address of your smart mailbox to pair it with your
            account.
          </DialogDescription>
        </DialogHeader>

        {result && config && Icon ? (
          <div className="flex flex-col items-center py-8">
            <Icon className={`h-16 w-16 ${config.className}`} />
            <p className="mt-4 text-lg font-medium">{config.message}</p>
          </div>
        ) : (
          <form onSubmit={onSubmit}>
            <div className="space-y-4">
              <div className="space-y-2">
                <Label htmlFor="mac-address">MAC Address</Label>
                <Input
                  id="mac-address"
                  placeholder="A842E34C5510"
                  value={macAddress}
                  onChange={(e) => setMacAddress(e.target.value.toUpperCase())}
                  className="font-mono uppercase"
                  disabled={isSubmitting}
                  autoComplete="off"
                />
                <p className="text-sm text-muted-foreground">
                  Find this on the sticker on your mailbox device
                </p>
                {macError && (
                  <p className="text-sm text-destructive">{macError}</p>
                )}
                {generalError && (
                  <p className="text-sm text-destructive">{generalError}</p>
                )}
              </div>
            </div>

            <DialogFooter className="mt-6">
              <Button type="submit" disabled={isSubmitting || !macAddress}>
                {isSubmitting && (
                  <Loader2 className="h-4 w-4 animate-spin" />
                )}
                Pair Device
              </Button>
            </DialogFooter>
          </form>
        )}
      </DialogContent>
    </Dialog>
  );
}
