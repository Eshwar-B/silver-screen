import { useEffect, useRef } from 'react';
import { useLocation } from 'react-router-dom';
import { SITE_NAME } from '../../brand';

/**
 * After a click on a link: go to the top of the new page, and tell screen readers about it.
 * They would otherwise stay silent, because the browser does not load a new document.
 * The browser tab gets the page's heading as its name.
 */
export default function PageChange() {
  const { pathname } = useLocation();
  const first = useRef(true);

  useEffect(() => {
    const main = document.getElementById('main');
    if (!first.current) {
      window.scrollTo(0, 0);
      main.focus({ preventScroll: true });
    }
    first.current = false;

    const nameTab = () => {
      const heading = main.querySelector('h1')?.textContent;
      document.title = heading ? `${heading} | ${SITE_NAME} (demo)` : `${SITE_NAME} (demo)`;
    };
    nameTab();
    // Headings such as a movie's title only appear when the server has answered
    const observer = new MutationObserver(nameTab);
    observer.observe(main, { childList: true, subtree: true });
    return () => observer.disconnect();
  }, [pathname]);

  return null;
}
