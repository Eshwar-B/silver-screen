import { useSyncExternalStore } from 'react';

const SLOW_AFTER = 4000;

let slowRequests = 0;
const listeners = new Set();

function change(by) {
  slowRequests += by;
  listeners.forEach(listener => listener());
}

/** Call when a request starts. Call the function it returns when the request ends. */
export function trackRequest() {
  let slow = false;
  const timer = setTimeout(() => { slow = true; change(1); }, SLOW_AFTER);
  return () => {
    clearTimeout(timer);
    if (slow) { slow = false; change(-1); }
  };
}

function subscribe(listener) {
  listeners.add(listener);
  return () => listeners.delete(listener);
}

/** True while any request has been waiting for more than 4 seconds. */
export const useServerIsSlow = () => useSyncExternalStore(subscribe, () => slowRequests > 0);
