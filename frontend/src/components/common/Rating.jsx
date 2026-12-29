import React from 'react';
import { Star } from 'lucide-react';

export default function Rating({ value }) {
  if (!value) return <span className="soft">Not rated yet</span>;
  return (
    <span className="rating">
      <Star size={18} aria-hidden="true" /> {value.toFixed(1)}<span className="soft">/10</span>
    </span>
  );
}
