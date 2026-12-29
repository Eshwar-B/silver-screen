import React from 'react';

/** Shown instead of an empty page when a part of the site breaks. React only offers this for classes. */
export default class CrashScreen extends React.Component {
  state = { broken: false };

  static getDerivedStateFromError() { return { broken: true }; }

  componentDidUpdate(previous) {
    // Another page may work, so try again after moving on
    if (this.state.broken && previous.page !== this.props.page) this.setState({ broken: false });
  }

  render() {
    if (!this.state.broken) return this.props.children;
    return (
      <div className="page empty" role="alert">
        <h1 className="headline">Something went wrong on this page</h1>
        <p>Your bookings are safe. Load the page again, and if it keeps happening, go back to the movies.</p>
        <div className="actions">
          <button type="button" className="btn btn-primary" onClick={() => window.location.reload()}>Load again</button>
          <a href="/movies" className="btn btn-outline">See all movies</a>
        </div>
      </div>
    );
  }
}
