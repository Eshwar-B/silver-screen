import React from 'react';
import { useNavigate } from 'react-router-dom';
import { ArrowLeft } from 'lucide-react';

export default function BackButton() {
  const navigate = useNavigate();
  return (
    <button type="button" className="back" onClick={() => navigate(-1)}>
      <ArrowLeft size={18} aria-hidden="true" /> Back
    </button>
  );
}
