import { useState, useCallback } from 'react';
import { pairDevice, type PairDeviceResult } from '@/services/mailbox-service';
import { useAuth } from '@/hooks/use-auth';

export function usePairDevice() {
  const { user } = useAuth();
  const [macAddress, setMacAddress] = useState('');
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [result, setResult] = useState<PairDeviceResult | null>(null);
  const [macError, setMacError] = useState<string | null>(null);
  const [generalError, setGeneralError] = useState<string | null>(null);

  const resetState = useCallback(() => {
    setMacAddress('');
    setIsSubmitting(false);
    setResult(null);
    setMacError(null);
    setGeneralError(null);
  }, []);

  const handleSubmit = useCallback(async () => {
    if (!user?.uid) {
      setGeneralError('You must be logged in to pair a device');
      return;
    }

    setMacError(null);
    setGeneralError(null);
    setResult(null);

    const normalized = macAddress.toUpperCase().replace(/[^A-F0-9]/g, '');

    if (normalized.length !== 12) {
      setMacError('MAC address must be 12 hexadecimal characters');
      return;
    }

    if (!/^[A-F0-9]{12}$/.test(normalized)) {
      setMacError('MAC address must contain only hexadecimal characters (0-9, A-F)');
      return;
    }

    setIsSubmitting(true);

    try {
      const pairResult = await pairDevice(normalized, user.uid);
      setResult(pairResult);
    } catch (error) {
      setGeneralError(
        error instanceof Error ? error.message : 'Failed to pair device'
      );
    } finally {
      setIsSubmitting(false);
    }
  }, [macAddress, user?.uid]);

  return {
    macAddress,
    setMacAddress,
    isSubmitting,
    result,
    macError,
    generalError,
    handleSubmit,
    resetState,
  };
}
