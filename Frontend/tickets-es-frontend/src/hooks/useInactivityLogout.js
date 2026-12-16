import { useEffect, useRef } from "react";

export function useInactivityLogout(timeoutMs, onIdle) {
  const timerRef = useRef(null);
  const onIdleRef = useRef(onIdle);
  onIdleRef.current = onIdle;

  useEffect(() => {
    const resetTimer = () => {
      if (timerRef.current) clearTimeout(timerRef.current);
      timerRef.current = setTimeout(() => {
        onIdleRef.current();
      }, timeoutMs);
    };

    const events = ["pointerdown", "keydown", "scroll"];
    const handleVisibility = () => {
      if (!document.hidden) resetTimer();
    };

    events.forEach((ev) => window.addEventListener(ev, resetTimer, { passive: true }));
    document.addEventListener("visibilitychange", handleVisibility);
    resetTimer();

    return () => {
      if (timerRef.current) clearTimeout(timerRef.current);
      events.forEach((ev) => window.removeEventListener(ev, resetTimer));
      document.removeEventListener("visibilitychange", handleVisibility);
      clearTimeout(timerRef.current);
    };
  }, [timeoutMs]);
}