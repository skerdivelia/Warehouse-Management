import { HttpErrorResponse } from '@angular/common/http';

/** Turns backend error payloads into short, user-friendly messages. */
export function parseApiError(err: unknown, fallback: string): string {
  if (!(err instanceof HttpErrorResponse)) {
    return fallback;
  }

  const body = err.error as { message?: string; errors?: Record<string, string> } | string | null;

  if (typeof body === 'string' && body.trim()) {
    return friendlyMessage(body);
  }

  if (body && typeof body === 'object') {
    if (body.message) {
      return friendlyMessage(body.message);
    }
    if (body.errors) {
      return Object.values(body.errors).join(' · ');
    }
  }

  if (err.status === 0) {
    return 'Cannot reach the server. Is the backend running on port 8082?';
  }

  return fallback;
}

function friendlyMessage(raw: string): string {
  const msg = raw.trim();

  if (/not enough stock/i.test(msg)) {
    return `Stock unavailable — ${msg}`;
  }
  if (/deadline date/i.test(msg)) {
    return `Invalid deadline — ${msg}`;
  }
  if (/combined volume|truck capacity|cannot carry/i.test(msg)) {
    return `Delivery capacity issue — ${msg}`;
  }
  if (/weekend/i.test(msg)) {
    return `Invalid delivery date — ${msg}`;
  }
  if (/HTTP method/i.test(msg)) {
    return msg;
  }
  if (/referenced by one or more orders/i.test(msg)) {
    return `Cannot remove this item — it is used in existing orders.`;
  }
  if (/assigned to one or more deliveries/i.test(msg)) {
    return `Cannot remove this truck — it is assigned to a scheduled delivery.`;
  }

  return msg;
}
