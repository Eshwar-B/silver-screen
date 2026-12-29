import React from 'react';
import { Link } from 'react-router-dom';

export default function NotFoundPage() {
  return (
    <div className="page empty">
      <h1 className="headline">This page does not exist</h1>
      <p>The link may be old, or the address has a typing mistake.</p>
      <Link to="/movies" className="btn btn-primary">See all movies</Link>
    </div>
  );
}
