import React from 'react';
import { CircleAlert } from 'lucide-react';

export default function ErrorMessage({ children }) {
  return (
    <div className="error-msg" role="alert">
      <CircleAlert size={20} aria-hidden="true" /> <span>{children}</span>
    </div>
  );
}
