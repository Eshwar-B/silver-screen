/**
 * Extract initials from a movie title (up to 2 characters).
 */
export function getInitials(title) {
  if (!title) return '?';
  return title
    .split(' ')
    .filter(w => /[A-Za-z]/.test(w?.[0]))
    .slice(0, 2)
    .map(w => w[0].toUpperCase())
    .join('');
}

/**
 * Gradient backgrounds for poster fallbacks.
 */
export const POSTER_GRADIENTS = [
  'linear-gradient(135deg, #1a1a2e, #0f3460)',
  'linear-gradient(135deg, #2d1b69, #11998e)',
  'linear-gradient(135deg, #0f0c29, #302b63, #24243e)',
  'linear-gradient(135deg, #20002c, #cbb4d4)',
  'linear-gradient(135deg, #1a1a2e, #e94560)',
  'linear-gradient(135deg, #0b0b0b, #333)',
  'linear-gradient(135deg, #141e30, #243b55)',
  'linear-gradient(135deg, #1f1c2c, #928dab)',
];
