/**
 * Express `Request` için declaration merging.
 *
 * `clientHash`: `attachClientIdentity` middleware'inin `HMAC-SHA256(SERVER_PEPPER, X-Client-Token)`
 * ile ürettiği anonim istemci özeti. Ham token asla Request üzerinde tutulmaz.
 * Token yoksa/geçersizse `undefined` (okuma uç noktalarında anonim misafir).
 */
declare global {
  namespace Express {
    interface Request {
      clientHash?: string;
    }
  }
}

export {};
