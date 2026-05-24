export class KamiAuthError extends Error {
  constructor(public readonly code: number, message: string) {
    super(`[${code}] ${message}`);
    this.name = 'KamiAuthError';
  }
}

export class NetworkError    extends KamiAuthError { constructor(c: number, m: string) { super(c, m); this.name = 'NetworkError'; } }
export class ProtocolError   extends KamiAuthError { constructor(c: number, m: string) { super(c, m); this.name = 'ProtocolError'; } }
export class AuthError       extends KamiAuthError { constructor(c: number, m: string) { super(c, m); this.name = 'AuthError'; } }
export class CardError       extends KamiAuthError { constructor(c: number, m: string) { super(c, m); this.name = 'CardError'; } }
export class DeviceError     extends KamiAuthError { constructor(c: number, m: string) { super(c, m); this.name = 'DeviceError'; } }

export function fromServerCode(code: number, message: string): KamiAuthError {
  if (code >= 2000 && code < 3000) return new AuthError(code, message);
  if (code >= 3100 && code < 3200) return new CardError(code, message);
  if (code >= 3200 && code < 3300) return new DeviceError(code, message);
  if (code >= 4000 && code < 5000) return new ProtocolError(code, message);
  return new KamiAuthError(code, message);
}
