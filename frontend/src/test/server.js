import { AxiosError } from 'axios';
import api from '../services/api';

/**
 * Stands in for the backend: answers what the test told it to, and remembers every request.
 *
 *   server.on('POST /payments', () => [200, { paymentStatus: 'SUCCESS' }]);
 */
class TestServer {
  start() {
    this.answers = {
      'GET /actuator/health/liveness': () => [200, {}],
      'GET /auth/features': () => [200, { emails: true }],
    };
    this.requests = [];
    api.defaults.adapter = (config) => this.answer(config);
  }

  on(route, answer) { this.answers[route] = typeof answer === 'function' ? answer : () => [200, answer]; }

  sent(route) { return this.requests.filter(r => r.route === route); }

  async answer(config) {
    const route = `${config.method.toUpperCase()} ${config.url}`;
    const body = config.data ? JSON.parse(config.data) : undefined;
    this.requests.push({ route, body, token: config.headers.Authorization });
    const answer = this.answers[route];
    if (!answer) throw new Error(`The test has no answer for ${route}`);
    const [status, data] = await answer(body, config.params);
    const response = { status, data, config, headers: {} };
    if (status >= 400) throw new AxiosError(`Status ${status}`, 'ERR', config, null, response);
    return response;
  }
}

export const server = new TestServer();
