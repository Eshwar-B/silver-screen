import React from 'react';
import { useServerIsSlow } from '../../services/serverStatus';

/** Tells visitors why nothing loads yet while the free server starts up. */
export default function ServerNotice() {
  const slow = useServerIsSlow();
  return (
    <div role="status">
      {slow && (
        <p className="server-notice">
          The server is starting up. After a quiet time this can take a few minutes. Please keep this page open.
        </p>
      )}
    </div>
  );
}
