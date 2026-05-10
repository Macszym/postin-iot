export type Result<T, E> =
  | { success: true; data: T }
  | { success: false; error: E };

export type CommonError =
  | 'request_timeout'
  | 'unauthorized'
  | 'conflict'
  | 'too_many_requests'
  | 'no_internet'
  | 'payload_too_large'
  | 'server_error'
  | 'serialization'
  | 'unknown';

export function success<T>(data: T): Result<T, never> {
  return { success: true, data };
}

export function error<E>(error: E): Result<never, E> {
  return { success: false, error };
}
