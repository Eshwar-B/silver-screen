import '@testing-library/jest-dom/vitest';
import { afterEach, beforeEach, vi } from 'vitest';
import { cleanup } from '@testing-library/react';
import { server } from './server';

// The browser parts that the test page does not have
window.scrollTo = () => {};
Element.prototype.scrollIntoView = () => {};
HTMLCanvasElement.prototype.getContext = () => null;

beforeEach(() => { server.start(); });
afterEach(() => {
  cleanup();
  localStorage.clear();
  vi.useRealTimers();
});
