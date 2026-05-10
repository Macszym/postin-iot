import type { CommonError } from './common';

export interface User {
  uid: string;
  email: string | null;
}

export type AuthState =
  | { status: 'loading' }
  | { status: 'authenticated'; user: User }
  | { status: 'unauthenticated' };

export type LoginError =
  | { type: 'invalid_credentials' }
  | { type: 'common'; error: CommonError };

export type RegisterError =
  | { type: 'email_already_used' }
  | { type: 'weak_password' }
  | { type: 'common'; error: CommonError };
