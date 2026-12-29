import React, { useState } from 'react';

/** A movie's poster. Without a working picture it shows the title instead. */
export default function Poster({ movie, alt = '', lazy = false, children }) {
  const [failed, setFailed] = useState(false);
  return (
    <span className="poster">
      {movie.posterUrl && !failed
        ? <img src={movie.posterUrl} alt={alt} loading={lazy ? 'lazy' : undefined} onError={() => setFailed(true)} />
        : <span className="poster-title">{movie.title}</span>}
      {children}
    </span>
  );
}
