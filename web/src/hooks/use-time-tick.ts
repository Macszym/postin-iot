import { useState, useEffect } from 'react';

/**
 * Hook that triggers a re-render at a specified interval.
 * Useful for keeping relative time displays (e.g., "5 min ago") up to date.
 */
export function useTimeTick(intervalMs: number = 60000): number {
  const [tick, setTick] = useState(0);

  useEffect(() => {
    const timer = setInterval(() => {
      setTick((t) => t + 1);
    }, intervalMs);

    return () => clearInterval(timer);
  }, [intervalMs]);

  return tick;
}
