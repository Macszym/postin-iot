import {
  signInWithEmailAndPassword,
  createUserWithEmailAndPassword,
  signOut as firebaseSignOut,
  AuthError,
} from 'firebase/auth';
import { auth } from '@/lib/firebase';
import type { Result, CommonError } from '@/types/common';
import type { LoginError, RegisterError } from '@/types/auth';
import { success, error } from '@/types/common';

function mapFirebaseErrorToCommon(err: AuthError): CommonError {
  const message = err.message.toLowerCase();
  if (message.includes('network')) return 'no_internet';
  if (message.includes('timeout')) return 'request_timeout';
  if (message.includes('too-many-requests')) return 'too_many_requests';
  return 'unknown';
}

export async function signIn(
  email: string,
  password: string
): Promise<Result<void, LoginError>> {
  try {
    await signInWithEmailAndPassword(auth, email, password);
    return success(undefined);
  } catch (err) {
    const authError = err as AuthError;
    if (
      authError.code === 'auth/invalid-credential' ||
      authError.code === 'auth/user-not-found' ||
      authError.code === 'auth/wrong-password' ||
      authError.code === 'auth/invalid-email'
    ) {
      return error({ type: 'invalid_credentials' });
    }
    return error({ type: 'common', error: mapFirebaseErrorToCommon(authError) });
  }
}

export async function signUp(
  email: string,
  password: string
): Promise<Result<void, RegisterError>> {
  try {
    await createUserWithEmailAndPassword(auth, email, password);
    return success(undefined);
  } catch (err) {
    const authError = err as AuthError;
    if (authError.code === 'auth/email-already-in-use') {
      return error({ type: 'email_already_used' });
    }
    if (authError.code === 'auth/weak-password') {
      return error({ type: 'weak_password' });
    }
    return error({ type: 'common', error: mapFirebaseErrorToCommon(authError) });
  }
}

export async function signOut(): Promise<void> {
  await firebaseSignOut(auth);
}
